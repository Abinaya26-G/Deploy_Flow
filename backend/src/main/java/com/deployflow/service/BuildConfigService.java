
package com.deployflow.service;

import com.deployflow.dto.BuildConfigRequest;
import com.deployflow.dto.BuildConfigResponse;
import com.deployflow.entity.Project;
import com.deployflow.entity.ProjectBuildConfig;
import com.deployflow.entity.User;
import com.deployflow.repository.ProjectBuildConfigRepository;
import com.deployflow.repository.ProjectRepository;
import com.deployflow.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BuildConfigService {

    private final ProjectBuildConfigRepository configs;
    private final ProjectRepository projects;
    private final UserRepository users;

    public BuildConfigService(
            ProjectBuildConfigRepository configs,
            ProjectRepository projects,
            UserRepository users
    ) {
        this.configs = configs;
        this.projects = projects;
        this.users = users;
    }

    // GET BUILD CONFIGURATION
    @Transactional(readOnly = true)
    public BuildConfigResponse getConfig(String email, Long projectId) {

        Project project = getOwnedProject(email, projectId);

        return configs.findByProjectId(projectId)
                .map(BuildConfigResponse::from)
                .orElseGet(() -> new BuildConfigResponse(
                        "./",
                        "npm install",
                        "npm run build",
                        "dist",
                        "",
                        3000,

                        "backend",
                        "mvn clean package -DskipTests",
                        "target/*.jar",
                        "java -jar target/app.jar",
                        8080
                ));
    }

    // SAVE BUILD CONFIGURATION
    @Transactional
    public BuildConfigResponse saveConfig(
            String email,
            Long projectId,
            BuildConfigRequest request
    ) {

        Project project = getOwnedProject(email, projectId);

        ProjectBuildConfig config = configs.findByProjectId(projectId)
                .orElseGet(() -> new ProjectBuildConfig(project));

        // Update frontend configuration
        config.update(
                request.rootDirectory().trim(),
                request.installCommand().trim(),
                request.buildCommand().trim(),
                request.outputDirectory().trim(),
                request.startCommand() == null
                        ? ""
                        : request.startCommand().trim(),
                request.applicationPort()
        );

        // Preserve existing backend values when omitted
        config.updateBackendConfig(
                valueOrDefault(
                        request.backendRootDirectory(),
                        config.getBackendRootDirectory()
                ),
                valueOrDefault(
                        request.backendBuildCommand(),
                        config.getBackendBuildCommand()
                ),
                valueOrDefault(
                        request.backendArtifactPath(),
                        config.getBackendArtifactPath()
                ),
                valueOrDefault(
                        request.backendStartCommand(),
                        config.getBackendStartCommand()
                ),
                request.backendApplicationPort() != null
                        ? request.backendApplicationPort()
                        : config.getBackendApplicationPort()
        );

        return BuildConfigResponse.from(configs.save(config));
    }

    private String valueOrDefault(String value, String existingValue) {
        return value == null || value.isBlank()
                ? existingValue
                : value.trim();
    }

    // VERIFY PROJECT OWNERSHIP
    private Project getOwnedProject(String email, Long projectId) {

        User user = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                ));

        return projects.findByIdAndOwnerId(projectId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));
    }
}
