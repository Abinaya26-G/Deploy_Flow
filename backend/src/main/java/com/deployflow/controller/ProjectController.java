
package com.deployflow.controller;

import com.deployflow.dto.*;
import com.deployflow.service.ProjectService;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService service;

    public ProjectController(ProjectService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProjectResponse> list(Authentication auth) {
        return service.list(auth.getName());
    }

    @PostMapping
    public ProjectResponse create(
            Authentication auth,
            @Valid @RequestBody ProjectRequest request
    ) {
        return service.create(auth.getName(), request);
    }

    @PutMapping("/{id}")
    public ProjectResponse update(
            Authentication auth,
            @PathVariable Long id,
            @Valid @RequestBody ProjectRequest request
    ) {
        return service.update(auth.getName(), id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(Authentication auth, @PathVariable Long id) {
        service.delete(auth.getName(), id);
    }

    @PatchMapping("/{id}/repository")
    public ProjectResponse saveRepositorySelection(
            Authentication auth,
            @PathVariable Long id,
            @Valid @RequestBody ProjectRepositorySelectionRequest request
    ) {
        return service.saveRepositorySelection(
                auth.getName(), id, request
        );
    }

    @GetMapping("/{id}/server-config")
    public ServerConfigurationResponse getServerConfiguration(
            Authentication auth,
            @PathVariable Long id
    ) {
        return service.getServerConfiguration(auth.getName(), id);
    }

    @PutMapping(
            value = "/{id}/server-config",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ServerConfigurationResponse saveServerConfiguration(
            Authentication auth,
            @PathVariable Long id,
            @RequestParam String publicIpAddress,
            @RequestParam String sshUsername,
            @RequestParam(required = false) MultipartFile privateKey
    ) {
        return service.saveServerConfiguration(
                auth.getName(),
                id,
                publicIpAddress,
                sshUsername,
                privateKey
        );
    }

    @PostMapping("/{id}/test-connection")
    public ResponseEntity<Map<String, String>> testConnection(
            Authentication auth,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                Map.of("message",
                        service.testServerConnection(auth.getName(), id))
        );
    }

    @GetMapping("/{id}/check-git")
    public ResponseEntity<Map<String, String>> checkGit(
            Authentication auth,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                Map.of("message",
                        service.checkGitInstallation(auth.getName(), id))
        );
    }

    @PostMapping("/{id}/install-git")
    public ResponseEntity<Map<String, String>> installGit(
            Authentication auth,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                Map.of("message",
                        service.installGit(auth.getName(), id))
        );
    }

    @GetMapping("/{id}/check-docker")
    public ResponseEntity<Map<String, String>> checkDocker(
            Authentication auth,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                Map.of("message",
                        service.checkDockerInstallation(auth.getName(), id))
        );
    }

    @PostMapping("/{id}/install-docker")
    public ResponseEntity<Map<String, String>> installDocker(
            Authentication auth,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                Map.of("message",
                        service.installDocker(auth.getName(), id))
        );
    }

    // GET GITHUB WEBHOOK CONFIGURATION
    @GetMapping("/{id}/webhook-config")
    public ResponseEntity<Map<String, String>> getWebhookConfig(
            Authentication auth,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                service.getWebhookConfiguration(auth.getName(), id)
        );
    }
}
