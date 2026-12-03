
package com.deployflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ServerConfigurationRequest(

    @NotBlank(message = "EC2 public IP address is required")
    @Pattern(
        regexp = "^(?:(?:25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1?\\d?\\d)$",
        message = "Enter a valid IPv4 address"
    )
    String publicIpAddress,

    @NotBlank(message = "SSH username is required")
    @Size(max = 50)
    @Pattern(
        regexp = "[A-Za-z_][A-Za-z0-9_.-]*",
        message = "Invalid SSH username"
    )
    String sshUsername

) {}
