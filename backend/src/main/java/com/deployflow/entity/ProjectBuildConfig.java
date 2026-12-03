
package com.deployflow.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "project_build_configs")
public class ProjectBuildConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false, unique = true)
    private Project project;

    // Frontend configuration
    @Column(nullable = false)
    private String rootDirectory = "./";

    @Column(nullable = false)
    private String installCommand = "npm install";

    @Column(nullable = false)
    private String buildCommand = "npm run build";

    @Column(nullable = false)
    private String outputDirectory = "dist";

    // Backend configuration
    @Column
    private String backendRootDirectory = "backend";

    @Column
    private String backendBuildCommand =
            "mvn clean package -DskipTests";

    @Column
    private String backendArtifactPath = "target/*.jar";

    @Column
    private String backendStartCommand =
            "java -jar target/app.jar";

    @Column
    private Integer backendApplicationPort = 8080;

    // General application configuration
    @Column
    private String startCommand = "";

    @Column(nullable = false)
    private Integer applicationPort = 3000;

    protected ProjectBuildConfig() {}

    public ProjectBuildConfig(Project project) {
        this.project = project;
    }

    public void update(
            String rootDirectory,
            String installCommand,
            String buildCommand,
            String outputDirectory,
            String startCommand,
            Integer applicationPort
    ) {
        this.rootDirectory = rootDirectory;
        this.installCommand = installCommand;
        this.buildCommand = buildCommand;
        this.outputDirectory = outputDirectory;
        this.startCommand = startCommand;
        this.applicationPort = applicationPort;
    }

    public void updateBackendConfig(
            String backendRootDirectory,
            String backendBuildCommand,
            String backendArtifactPath,
            String backendStartCommand,
            Integer backendApplicationPort
    ) {
        this.backendRootDirectory = backendRootDirectory;
        this.backendBuildCommand = backendBuildCommand;
        this.backendArtifactPath = backendArtifactPath;
        this.backendStartCommand = backendStartCommand;
        this.backendApplicationPort = backendApplicationPort;
    }

    public Long getId() { return id; }
    public Project getProject() { return project; }

    public String getRootDirectory() { return rootDirectory; }
    public String getInstallCommand() { return installCommand; }
    public String getBuildCommand() { return buildCommand; }
    public String getOutputDirectory() { return outputDirectory; }

    public String getBackendRootDirectory() {
        return backendRootDirectory;
    }

    public String getBackendBuildCommand() {
        return backendBuildCommand;
    }

    public String getBackendArtifactPath() {
        return backendArtifactPath;
    }

    public String getBackendStartCommand() {
        return backendStartCommand;
    }

    public Integer getBackendApplicationPort() {
        return backendApplicationPort;
    }

    public String getStartCommand() { return startCommand; }
    public Integer getApplicationPort() { return applicationPort; }
}
