package com.deployflow.dto;
public record AuthResponse(String token, String tokenType, Long id, String fullName, String email) {}
