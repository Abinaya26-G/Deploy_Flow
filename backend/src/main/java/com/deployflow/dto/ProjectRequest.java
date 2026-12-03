package com.deployflow.dto;
import jakarta.validation.constraints.*;
public record ProjectRequest(@NotBlank @Size(max=100) String name,
 @NotBlank String applicationType,@NotBlank @Size(max=500) String repositoryUrl,
 @NotBlank @Size(max=100) String branchName) {}
