
package com.deployflow.dto;

import com.deployflow.entity.ProjectBuildConfig;

public record BuildConfigResponse(

    // Frontend configuration
    String rootDirectory,
    String installCommand,
    String buildCommand,
    String outputDirectory,
    String startCommand,
    Integer applicationPort,

    // Backend configuration
    String backendRootDirectory,
    String backendBuildCommand,
    String backendArtifactPath,
    String backendStartCommand,
    Integer backendApplicationPort

) {

    public static BuildConfigResponse from(ProjectBuildConfig config) {

        return new BuildConfigResponse(

            // Frontend
            config.getRootDirectory(),
            config.getInstallCommand(),
            config.getBuildCommand(),
            config.getOutputDirectory(),
            config.getStartCommand(),
            config.getApplicationPort(),

            // Backend
            config.getBackendRootDirectory(),
            config.getBackendBuildCommand(),
            config.getBackendArtifactPath(),
            config.getBackendStartCommand(),
            config.getBackendApplicationPort()
        );
    }
}
