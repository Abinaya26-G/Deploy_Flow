
package com.deployflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjectRepositorySelectionRequest(
    @NotBlank
    @Size(max = 500)
    String repositoryUrl,

    @NotBlank
    @Size(max = 100)
    String branchName
) {}
