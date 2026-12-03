
package com.deployflow.service;

import com.deployflow.dto.*;
import com.deployflow.entity.*;
import com.deployflow.repository.*;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projects;
    private final UserRepository users;
    private final SshKeyEncryptionService sshKeyEncryptionService;
    private final SshConnectionService sshConnectionService;
    private final GitHubWebhookService webhookService;

    public ProjectService(
            ProjectRepository projects,
            UserRepository users,
            SshKeyEncryptionService sshKeyEncryptionService,
            SshConnectionService sshConnectionService,
            GitHubWebhookService webhookService
    ) {
        this.projects = projects;
        this.users = users;
        this.sshKeyEncryptionService = sshKeyEncryptionService;
        this.sshConnectionService = sshConnectionService;
        this.webhookService = webhookService;
    }

    // LIST PROJECTS
    public List<ProjectResponse> list(String email) {
        User u = user(email);

        return projects.findAllByOwnerIdOrderByCreatedAtDesc(u.getId())
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    // CREATE PROJECT
    public ProjectResponse create(String email, ProjectRequest r) {

        User u = user(email);

        String type = r.applicationType().trim();

        if (!List.of("Frontend", "Backend", "Full-stack").contains(type)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid application type"
            );
        }

        Project project = new Project(
                r.name().trim(),
                type,
                r.repositoryUrl().trim(),
                r.branchName().trim(),
                u
        );

        // Generate unique GitHub webhook secret
        String webhookSecret = webhookService.generateSecret();

        project.setWebhookSecret(webhookSecret);

        return ProjectResponse.from(projects.save(project));
    }

    // UPDATE PROJECT
    public ProjectResponse update(
            String email,
            Long id,
            ProjectRequest r
    ) {
        Project p = owned(email, id);

        p.update(
                r.name().trim(),
                r.applicationType().trim(),
                r.repositoryUrl().trim(),
                r.branchName().trim()
        );

        return ProjectResponse.from(projects.save(p));
    }

    // SAVE GITHUB REPOSITORY
    public ProjectResponse saveRepositorySelection(
            String email,
            Long id,
            ProjectRepositorySelectionRequest request
    ) {
        Project project = owned(email, id);

        project.update(
                project.getName(),
                project.getApplicationType(),
                request.repositoryUrl().trim(),
                request.branchName().trim()
        );

        return ProjectResponse.from(projects.save(project));
    }

    // GET SERVER CONFIGURATION
    public ServerConfigurationResponse getServerConfiguration(
            String email,
            Long id
    ) {
        return ServerConfigurationResponse.from(owned(email, id));
    }

    // SAVE SERVER CONFIGURATION
    public ServerConfigurationResponse saveServerConfiguration(
            String email,
            Long id,
            String publicIpAddress,
            String sshUsername,
            MultipartFile privateKeyFile
    ) {
        Project project = owned(email, id);

        if (publicIpAddress == null || publicIpAddress.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "EC2 public IP address is required"
            );
        }

        if (sshUsername == null || sshUsername.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "SSH username is required"
            );
        }

        String encryptedKey = null;

        if (privateKeyFile != null && !privateKeyFile.isEmpty()) {

            if (privateKeyFile.getSize() > 64 * 1024) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "SSH private key must be smaller than 64 KB"
                );
            }

            try {
                String privateKey = new String(
                        privateKeyFile.getBytes(),
                        StandardCharsets.UTF_8
                ).trim();

                if (!privateKey.startsWith("-----BEGIN ")
                        || !privateKey.contains("PRIVATE KEY-----")
                        || !privateKey.contains("-----END ")) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid PEM private key file"
                    );
                }

                encryptedKey =
                        sshKeyEncryptionService.encrypt(privateKey);

            } catch (IOException ex) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unable to read SSH private key"
                );
            } catch (ResponseStatusException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Unable to encrypt SSH private key"
                );
            }
        }

        if (encryptedKey == null
                && (project.getEncryptedSshPrivateKey() == null
                || project.getEncryptedSshPrivateKey().isBlank())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please upload your SSH private key (.pem)"
            );
        }

        project.updateServerConfiguration(
                publicIpAddress.trim(),
                sshUsername.trim(),
                22,
                encryptedKey
        );

        return ServerConfigurationResponse.from(
                projects.save(project)
        );
    }

    // GET GITHUB WEBHOOK CONFIGURATION
public Map<String, String> getWebhookConfiguration(
        String email,
        Long id
) {
    Project project = owned(email, id);

    // Generate secret for older projects if missing
    if (project.getWebhookSecret() == null
            || project.getWebhookSecret().isBlank()) {

        project.setWebhookSecret(webhookService.generateSecret());
        projects.save(project);
    }

    return Map.of(
            "webhookPath", "/api/webhooks/github/" + id,
            "webhookSecret", project.getWebhookSecret(),
            "contentType", "application/json"
    );
}

    // TEST SSH CONNECTION
    public String testServerConnection(String email, Long id) {

        Project project = owned(email, id);

        String privateKey = getPrivateKey(project);

        try {
            boolean connected = sshConnectionService.testConnection(
                    project.getServerPublicIpAddress(),
                    getSshPort(project),
                    project.getSshUsername(),
                    privateKey
            );

            if (connected) {
                return "SSH connection successful";
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "SSH connection failed"
            );

        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "SSH connection failed. Check EC2 IP, username and key."
            );
        }
    }

    // CHECK GIT INSTALLATION
    public String checkGitInstallation(String email, Long id) {

        Project project = owned(email, id);
        String privateKey = getPrivateKey(project);

        try {
            return sshConnectionService.executeCommand(
                    project.getServerPublicIpAddress(),
                    getSshPort(project),
                    project.getSshUsername(),
                    privateKey,
                    "git --version"
            );

        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Git is not installed or cannot be accessed: "
                            + ex.getMessage()
            );
        }
    }

    // INSTALL GIT ON CUSTOMER EC2
    public String installGit(String email, Long id) {

        Project project = owned(email, id);
        String privateKey = getPrivateKey(project);

        try {
            String command =
                    "sudo -n apt-get update -y && " +
                    "sudo -n apt-get install -y git && " +
                    "git --version";

            return sshConnectionService.executeCommand(
                    project.getServerPublicIpAddress(),
                    getSshPort(project),
                    project.getSshUsername(),
                    privateKey,
                    command
            );

        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Git installation failed: " + ex.getMessage()
            );
        }
    }

    // CHECK DOCKER INSTALLATION
    public String checkDockerInstallation(String email, Long id) {

        Project project = owned(email, id);

        String privateKey = getPrivateKey(project);

        try {
            return sshConnectionService.executeCommand(
                    project.getServerPublicIpAddress(),
                    getSshPort(project),
                    project.getSshUsername(),
                    privateKey,
                    "sudo -n docker --version"
            );

        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Docker is not installed or cannot be accessed: "
                            + ex.getMessage()
            );
        }
    }

    // INSTALL DOCKER ON EC2
    public String installDocker(String email, Long id) {

        Project project = owned(email, id);

        String privateKey = getPrivateKey(project);

        try {
            String command =
                    "sudo -n apt-get update -y && " +
                    "sudo -n apt-get install -y docker.io && " +
                    "sudo -n systemctl enable --now docker && " +
                    "sudo -n docker --version";

            return sshConnectionService.executeCommand(
                    project.getServerPublicIpAddress(),
                    getSshPort(project),
                    project.getSshUsername(),
                    privateKey,
                    command
            );

        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Docker installation failed: " + ex.getMessage()
            );
        }
    }

    // GET DECRYPTED PRIVATE KEY
    private String getPrivateKey(Project project) {

        if (project.getServerPublicIpAddress() == null
                || project.getServerPublicIpAddress().isBlank()
                || project.getSshUsername() == null
                || project.getSshUsername().isBlank()
                || project.getEncryptedSshPrivateKey() == null
                || project.getEncryptedSshPrivateKey().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please configure EC2 IP, username and private key first"
            );
        }

        try {
            return sshKeyEncryptionService.decrypt(
                    project.getEncryptedSshPrivateKey()
            );

        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to decrypt SSH private key"
            );
        }
    }

    private int getSshPort(Project project) {
        return project.getSshPort() == null
                ? 22
                : project.getSshPort();
    }

    // DELETE PROJECT
    public void delete(String email, Long id) {
        projects.delete(owned(email, id));
    }

    // FIND USER
    private User user(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                ));
    }

    // VERIFY PROJECT OWNER
    private Project owned(String email, Long id) {

        User u = user(email);

        return projects.findByIdAndOwnerId(id, u.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));
    }
}
