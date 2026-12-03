
package com.deployflow.controller;

import com.deployflow.entity.Project;
import com.deployflow.repository.ProjectRepository;
import com.deployflow.service.DeploymentService;
import com.deployflow.service.GitHubWebhookService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/webhooks/github")
public class GitHubWebhookController {

    private final ProjectRepository projectRepository;
    private final GitHubWebhookService webhookService;
    private final DeploymentService deploymentService;
    private final ObjectMapper objectMapper;

    private final Set<Long> deploying = ConcurrentHashMap.newKeySet();

    public GitHubWebhookController(
            ProjectRepository projectRepository,
            GitHubWebhookService webhookService,
            DeploymentService deploymentService,
            ObjectMapper objectMapper) {

        this.projectRepository = projectRepository;
        this.webhookService = webhookService;
        this.deploymentService = deploymentService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/{projectId}")
    public ResponseEntity<Map<String, String>> handleWebhook(
            @PathVariable Long projectId,
            @RequestHeader(
                    value = "X-Hub-Signature-256",
                    required = false) String signature,
            @RequestHeader(
                    value = "X-GitHub-Event",
                    required = false) String event,
            @RequestBody String payload) {

        // Process only GitHub push events
        if (!"push".equalsIgnoreCase(event)) {
            return ResponseEntity.ok(
                    Map.of("message", "Event ignored"));
        }

       Project project = projectRepository.findWithOwnerById(projectId)
        .orElse(null);

        if (project == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Project not found"));
        }

        // Verify GitHub webhook signature
        if (!webhookService.verifySignature(
                payload,
                signature,
                project.getWebhookSecret())) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid webhook signature"));
        }

        // Parse GitHub JSON payload
        try {
            JsonNode root = objectMapper.readTree(payload);

            String repositoryUrl = root
                    .path("repository")
                    .path("html_url")
                    .asText(null);

            String branchRef = root
                    .path("ref")
                    .asText(null);

            if (repositoryUrl == null || branchRef == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Invalid GitHub payload"));
            }

            String configuredRepository =
                    normalizeRepositoryUrl(project.getRepositoryUrl());

            String receivedRepository =
                    normalizeRepositoryUrl(repositoryUrl);

            String expectedBranch =
                    "refs/heads/" + project.getBranchName();

            // Check repository and branch
            if (!configuredRepository.equalsIgnoreCase(receivedRepository)
                    || !expectedBranch.equals(branchRef)) {

                return ResponseEntity.ok(
                        Map.of("message",
                                "Push ignored: repository or branch mismatch"));
            }

            // Prevent simultaneous deployments for the same project
            if (!deploying.add(projectId)) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("message",
                                "Deployment already in progress"));
            }

            String ownerEmail = project.getOwner().getEmail();

            // Trigger deployment in a virtual thread
            Thread.startVirtualThread(() -> {
                try {
                    deploymentService.deploy(ownerEmail, projectId);
                } catch (Exception ex) {
                    System.err.println(
                            "Webhook deployment failed for project "
                                    + projectId + ": " + ex.getMessage());
                } finally {
                    deploying.remove(projectId);
                }
            });

            return ResponseEntity.accepted()
                    .body(Map.of("message",
                            "Push received. Deployment started"));

                            } catch (Exception ex) {
    ex.printStackTrace();

    return ResponseEntity.badRequest()
            .body(Map.of(
                    "message", "Unable to process webhook payload",
                    "error", ex.getClass().getSimpleName()
            ));
}
        
    }

    private String normalizeRepositoryUrl(String url) {
        if (url == null) {
            return "";
        }

        String normalized = url.trim();

        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }

        if (normalized.endsWith(".git")) {
            normalized = normalized.substring(
                    0, normalized.length() - 4);
        }

        return normalized;
    }
}
