
package com.deployflow.dto;

public record GitHubBranchResponse(
    String name,
    boolean isProtected
) {}
