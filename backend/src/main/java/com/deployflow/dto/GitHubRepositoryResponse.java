package com.deployflow.dto;
public record GitHubRepositoryResponse(Long id, String name, String fullName, String htmlUrl, String description, boolean isPrivate, String defaultBranch, String updatedAt) {}
