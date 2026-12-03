
package com.deployflow.dto;

import com.deployflow.entity.Project;

public record ServerConfigurationResponse(
        Long projectId,
        String publicIpAddress,
        String sshUsername,
        Integer sshPort,
        boolean sshKeyUploaded,
        boolean configured
) {

    public static ServerConfigurationResponse from(Project project) {

        boolean keyUploaded =
                project.getEncryptedSshPrivateKey() != null
                && !project.getEncryptedSshPrivateKey().isBlank();

        return new ServerConfigurationResponse(
                project.getId(),
                project.getServerPublicIpAddress(),
                project.getSshUsername(),
                project.getSshPort(),
                keyUploaded,
                project.isServerConfigured()
        );
    }
}
