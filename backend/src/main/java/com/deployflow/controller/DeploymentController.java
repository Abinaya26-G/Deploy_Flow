
package com.deployflow.controller;

import com.deployflow.service.DeploymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/deployments")
public class DeploymentController {

    private final DeploymentService deploymentService;

    public DeploymentController(DeploymentService deploymentService) {
        this.deploymentService = deploymentService;
    }

    @PostMapping("/projects/{projectId}/deploy")
    public ResponseEntity<Map<String, String>> deploy(
            Authentication auth,
            @PathVariable Long projectId
    ) {
        String result = deploymentService.deploy(
                auth.getName(),
                projectId
        );

        return ResponseEntity.ok(Map.of(
                "status", "SUCCESS",
                "message", "Deployment completed successfully",
                "url", result
        ));
    }
}
