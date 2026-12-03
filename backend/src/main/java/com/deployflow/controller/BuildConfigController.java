
package com.deployflow.controller;

import com.deployflow.dto.BuildConfigRequest;
import com.deployflow.dto.BuildConfigResponse;
import com.deployflow.service.BuildConfigService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/build-config")
public class BuildConfigController {

    private final BuildConfigService service;

    public BuildConfigController(BuildConfigService service) {
        this.service = service;
    }

    @GetMapping
    public BuildConfigResponse getConfig(
            Authentication auth,
            @PathVariable Long projectId
    ) {
        return service.getConfig(auth.getName(), projectId);
    }

    @PutMapping
    public BuildConfigResponse saveConfig(
            Authentication auth,
            @PathVariable Long projectId,
            @Valid @RequestBody BuildConfigRequest request
    ) {
        return service.saveConfig(
                auth.getName(),
                projectId,
                request
        );
    }
}
