
package com.deployflow.dto;

import jakarta.validation.constraints.*;

public record BuildConfigRequest(

    // Frontend configuration
    @NotBlank
    String rootDirectory,

    @NotBlank
    String installCommand,

    @NotBlank
    String buildCommand,

    @NotBlank
    String outputDirectory,

    String startCommand,

    @NotNull
    @Min(1)
    @Max(65535)
    Integer applicationPort,

    // Backend configuration
    String backendRootDirectory,

    String backendBuildCommand,

    String backendArtifactPath,

    String backendStartCommand,

    @Min(1)
    @Max(65535)
    Integer backendApplicationPort

) {}
