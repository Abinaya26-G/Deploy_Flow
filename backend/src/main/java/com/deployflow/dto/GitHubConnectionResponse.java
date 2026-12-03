package com.deployflow.dto;
import java.time.Instant;
public record GitHubConnectionResponse(boolean connected, String githubLogin, Instant connectedAt, Instant tokenExpiresAt) {}
