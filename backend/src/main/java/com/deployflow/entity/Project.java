
package com.deployflow.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 30)
    private String applicationType;

    @Column(nullable = false, length = 500)
    private String repositoryUrl;

    @Column(nullable = false, length = 100)
    private String branchName;

    @Column(nullable = false, length = 30)
    private String status = "Not deployed";

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User owner;

    // EC2 server configuration
    @Column(length = 45)
    private String serverPublicIpAddress;

    @Column(length = 50)
    private String sshUsername;

    private Integer sshPort;

    @Column(columnDefinition = "TEXT")
    private String encryptedSshPrivateKey;

    // CI/CD configuration
    @Column(length = 128)
    private String webhookSecret;

    protected Project() {}

    public Project(
            String name,
            String applicationType,
            String repositoryUrl,
            String branchName,
            User owner
    ) {
        this.name = name;
        this.applicationType = applicationType;
        this.repositoryUrl = repositoryUrl;
        this.branchName = branchName;
        this.owner = owner;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getApplicationType() {
        return applicationType;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public String getBranchName() {
        return branchName;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public User getOwner() {
        return owner;
    }

    public String getServerPublicIpAddress() {
        return serverPublicIpAddress;
    }

    public String getSshUsername() {
        return sshUsername;
    }

    public Integer getSshPort() {
        return sshPort;
    }

    public String getEncryptedSshPrivateKey() {
        return encryptedSshPrivateKey;
    }

    public String getWebhookSecret() {
        return webhookSecret;
    }

    public void setWebhookSecret(String webhookSecret) {
        this.webhookSecret = webhookSecret;
    }

    public void update(
            String name,
            String type,
            String repo,
            String branch
    ) {
        this.name = name;
        this.applicationType = type;
        this.repositoryUrl = repo;
        this.branchName = branch;
    }

    public void updateServerConfiguration(
            String publicIpAddress,
            String sshUsername,
            Integer sshPort,
            String encryptedPrivateKey
    ) {
        this.serverPublicIpAddress = publicIpAddress;
        this.sshUsername = sshUsername;
        this.sshPort = sshPort;

        if (encryptedPrivateKey != null) {
            this.encryptedSshPrivateKey = encryptedPrivateKey;
        }
    }

    public boolean isServerConfigured() {
        return serverPublicIpAddress != null
                && !serverPublicIpAddress.isBlank()
                && sshUsername != null
                && !sshUsername.isBlank()
                && sshPort != null
                && encryptedSshPrivateKey != null
                && !encryptedSshPrivateKey.isBlank();
    }

    public void setDeploymentStatus(String status) {
        this.status = status;
    }
}
