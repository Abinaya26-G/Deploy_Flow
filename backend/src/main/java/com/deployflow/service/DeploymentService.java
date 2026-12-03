
package com.deployflow.service;

import com.deployflow.entity.Project;
import com.deployflow.entity.ProjectBuildConfig;
import com.deployflow.entity.User;
import com.deployflow.repository.ProjectRepository;
import com.deployflow.repository.ProjectBuildConfigRepository;
import com.deployflow.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

@Service
public class DeploymentService {

    private final ProjectRepository projects;
    private final ProjectBuildConfigRepository configs;
    private final UserRepository users;
    private final GitHubOAuthService github;
    private final SshConnectionService ssh;
    private final SshKeyEncryptionService keyEncryption;

    private static final Pattern SAFE_PATH =
            Pattern.compile("[A-Za-z0-9._/-]+");

    public DeploymentService(
            ProjectRepository projects,
            ProjectBuildConfigRepository configs,
            UserRepository users,
            GitHubOAuthService github,
            SshConnectionService ssh,
            SshKeyEncryptionService keyEncryption
    ) {
        this.projects = projects;
        this.configs = configs;
        this.users = users;
        this.github = github;
        this.ssh = ssh;
        this.keyEncryption = keyEncryption;
    }

    public String deploy(String email, Long projectId) {

        // 1. Verify user
        User user = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                ));

        // 2. Verify project ownership
        Project project = projects.findByIdAndOwnerId(
                projectId, user.getId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Project not found"
        ));

        // 3. Validate application type
        String applicationType = project.getApplicationType();

        if (!"Frontend".equalsIgnoreCase(applicationType)
                && !"Full-stack".equalsIgnoreCase(applicationType)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only Frontend and Full-stack deployments are supported"
            );
        }

        boolean fullStack =
                "Full-stack".equalsIgnoreCase(applicationType);

        // 4. Validate GitHub repository
        String repository = project.getRepositoryUrl();

        if (repository == null ||
                !repository.matches(
                        "https://github\\.com/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+/?"
                )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid GitHub repository URL"
            );
        }

        String[] parts = repository
                .replace("https://github.com/", "")
                .replaceAll("/$", "")
                .split("/");

        String owner = parts[0];
        String repo = parts[1];

        // 5. Validate branch
        String branch = project.getBranchName();

        if (branch == null ||
                !branch.matches("[A-Za-z0-9._/-]+") ||
                branch.contains("..")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid repository branch"
            );
        }

        // 6. Load build configuration
        ProjectBuildConfig config = configs.findByProjectId(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Build configuration not found"
                ));

        String root = safePath(config.getRootDirectory());
        String output = safePath(config.getOutputDirectory());

        String installCommand = config.getInstallCommand();

        if (!"npm install".equals(installCommand)
                && !"npm ci".equals(installCommand)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only npm install and npm ci are supported"
            );
        }

        if (!"npm run build".equals(config.getBuildCommand())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported frontend build command"
            );
        }

        // 7. Validate backend configuration for Full-stack
        String backendRoot = null;
        int backendPort = 9090;

        if (fullStack) {

            backendRoot = safePath(
                    config.getBackendRootDirectory()
            );

            if (!"mvn clean package -DskipTests"
                    .equals(config.getBackendBuildCommand())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unsupported backend build command"
                );
            }

            if (!"target/*.jar".equals(
                    config.getBackendArtifactPath())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unsupported backend artifact path"
                );
            }

            if (!"java -jar target/app.jar".equals(
                    config.getBackendStartCommand())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unsupported backend start command"
                );
            }

            if (config.getBackendApplicationPort() == null
                    || config.getBackendApplicationPort() < 1
                    || config.getBackendApplicationPort() > 65535) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid backend application port"
                );
            }

            backendPort = config.getBackendApplicationPort();
        }

        // 8. Verify EC2 configuration
        if (!project.isServerConfigured()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Configure your EC2 server first"
            );
        }

        String host = project.getServerPublicIpAddress();
        String username = project.getSshUsername();

        int port = project.getSshPort() == null
                ? 22 : project.getSshPort();

        if (username == null ||
                !username.matches("[A-Za-z0-9_-]+")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid SSH username"
            );
        }

        // 9. Decrypt SSH private key
        String privateKey;

        try {

            privateKey = keyEncryption.decrypt(
                    project.getEncryptedSshPrivateKey()
            );

        } catch (Exception ex) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to decrypt EC2 private key"
            );
        }

        // 10. Deployment paths
        String work = "/tmp/deployflow-" + projectId;
        String zip = work + "/source.zip";
        String source = work + "/source";

        String webRoot =
                "/var/www/deployflow/" + projectId;

        String serviceName =
                "deployflow-" + projectId;

        String servicePath =
                "/etc/systemd/system/" + serviceName + ".service";

        project.setDeploymentStatus("Deploying");
        projects.save(project);

        try {

            // 11. Download GitHub repository
            byte[] archive = github.downloadRepositoryArchive(
                    email,
                    owner,
                    repo,
                    branch
            );

            if (archive == null || archive.length == 0
                    || archive.length > 100 * 1024 * 1024) {

                throw new RuntimeException(
                        "Repository archive is empty or exceeds 100 MB"
                );
            }

            // 12. Install required EC2 packages
            String installPackages =
                    "sudo -n apt-get update -y && " +
                    "sudo -n apt-get install -y nginx curl unzip";

            if (fullStack) {

                installPackages +=
                        " && sudo -n apt-get install -y " +
                        "openjdk-21-jdk maven";
            }

            ssh.executeCommand(
                    host, port, username, privateKey,
                    installPackages
            );

            // 13. Install Node.js if required
            ssh.executeCommand(
                    host, port, username, privateKey,

                    "if ! command -v node >/dev/null 2>&1 || " +
                    "node -e 'process.exit(Number(process.versions.node.split(\".\")[0]) >= 20 ? 0 : 1)'; " +
                    "then " +
                    "curl -fsSL https://deb.nodesource.com/setup_22.x | " +
                    "sudo -n -E bash - && " +
                    "sudo -n apt-get install -y nodejs; " +
                    "fi"
            );

            // 14. Prepare deployment directory
            ssh.executeCommand(
                    host, port, username, privateKey,

                    "mkdir -p " + work +
                    " && rm -rf " + source +
                    " && mkdir -p " + source
            );

            // 15. Upload repository ZIP
            ssh.uploadFile(
                    host, port, username, privateKey,
                    archive, zip
            );

            // 16. Extract repository
            ssh.executeCommand(
                    host, port, username, privateKey,

                    "unzip -q " + zip + " -d " + source
            );

            // 17. Find extracted repository directory
            String extractedFolder = ssh.executeCommand(
                    host, port, username, privateKey,

                    "find " + source +
                    " -mindepth 1 -maxdepth 1 " +
                    "-type d -print -quit"
            ).trim();

            if (extractedFolder.isEmpty()) {

                throw new RuntimeException(
                        "Unable to locate extracted repository folder"
                );
            }

            // 18. Resolve frontend directory
            String projectDirectory = extractedFolder;

            if (!".".equals(root) && !"./".equals(root)) {

                projectDirectory += "/" + root;
            }

            // 19. Verify frontend package.json
            ssh.executeCommand(
                    host, port, username, privateKey,

                    "test -f " + projectDirectory + "/package.json"
            );

            // 20. Install frontend dependencies and build
            ssh.executeCommand(
                    host, port, username, privateKey,

                    "cd " + projectDirectory +
                    " && " + installCommand +
                    " --no-audit --no-fund" +
                    " && npm run build"
            );

            // 21. Verify frontend production build
            String outputDirectory =
                    projectDirectory + "/" + output;

            ssh.executeCommand(
                    host, port, username, privateKey,

                    "test -f " + outputDirectory + "/index.html"
            );

            // 22. Publish frontend files
            ssh.executeCommand(
                    host, port, username, privateKey,

                    "sudo -n mkdir -p " + webRoot +
                    " && sudo -n cp -a " +
                    outputDirectory + "/. " + webRoot + "/"
            );

            // 23. Build Spring Boot backend for Full-stack
            if (fullStack) {

                String backendDirectory = extractedFolder;

                if (!".".equals(backendRoot)
                        && !"./".equals(backendRoot)) {

                    backendDirectory += "/" + backendRoot;
                }

                // Verify Maven project
                ssh.executeCommand(
                        host, port, username, privateKey,

                        "test -f " + backendDirectory + "/pom.xml"
                );

                // Build backend JAR
                ssh.executeCommand(
                        host, port, username, privateKey,

                        "cd " + backendDirectory +
                        " && mvn clean package -DskipTests"
                );

                // Locate executable JAR
                String backendJar = ssh.executeCommand(
                        host, port, username, privateKey,

                        "find " + backendDirectory +
                        "/target -maxdepth 1 -type f " +
                        "-name '*.jar' " +
                        "! -name '*-sources.jar' " +
                        "! -name '*-javadoc.jar' " +
                        "! -name '*.original' " +
                        "-print -quit"
                ).trim();

                if (backendJar.isEmpty()) {

                    throw new RuntimeException(
                            "Spring Boot executable JAR not found"
                    );
                }

                // Verify Java installation
                ssh.executeCommand(
                        host, port, username, privateKey,

                        "java -version && mvn -version"
                );

                // 24. Create systemd service
                String serviceConfig =
                        "[Unit]\n" +
                        "Description=DeployFlow Project " + projectId + "\n" +
                        "After=network.target\n\n" +

                        "[Service]\n" +
                        "Type=simple\n" +
                        "User=" + username + "\n" +
                        "WorkingDirectory=" + backendDirectory + "\n" +
                        "Environment=SERVER_PORT=" + backendPort + "\n" +
                        "ExecStart=/usr/bin/java -jar " + backendJar + "\n" +
                        "Restart=always\n" +
                        "RestartSec=5\n\n" +

                        "[Install]\n" +
                        "WantedBy=multi-user.target\n";

                byte[] serviceBytes =
                        serviceConfig.getBytes(StandardCharsets.UTF_8);

                String temporaryService =
                        "/tmp/" + serviceName + ".service";

                ssh.uploadFile(
                        host, port, username, privateKey,
                        serviceBytes, temporaryService
                );

                // 25. Install and start backend service
                ssh.executeCommand(
                        host, port, username, privateKey,

                        "sudo -n mv " + temporaryService +
                        " " + servicePath +
                        " && sudo -n systemctl daemon-reload" +
                        " && sudo -n systemctl enable " + serviceName +
                        " && sudo -n systemctl restart " + serviceName
                );

                // 26. Verify backend service
                ssh.executeCommand(
                        host, port, username, privateKey,

                        "sleep 3 && sudo -n systemctl is-active " +
                        serviceName
                );

                String backendStatus = ssh.executeCommand(
                        host, port, username, privateKey,

                        "curl -s -o /dev/null -w '%{http_code}' " +
                        "--max-time 5 http://127.0.0.1:" +
                        backendPort + "/"
                ).trim();

                if ("000".equals(backendStatus)
                        || backendStatus.isEmpty()) {

                    throw new RuntimeException(
                            "Backend is not responding on port " +
                            backendPort
                    );
                }
            }

            // 27. Create Nginx configuration
            String nginxConfig =
                    "server {\n" +
                    "    listen 80 default_server;\n" +
                    "    listen [::]:80 default_server;\n" +
                    "    server_name _;\n" +
                    "    root " + webRoot + ";\n" +
                    "    index index.html;\n\n";

            // Add backend reverse proxy for Full-stack
            if (fullStack) {

                nginxConfig +=
                        "    location /api/ {\n" +
                        "        proxy_pass http://127.0.0.1:" +
                        backendPort + ";\n" +
                        "        proxy_http_version 1.1;\n" +
                        "        proxy_set_header Host $host;\n" +
                        "        proxy_set_header X-Real-IP $remote_addr;\n" +
                        "        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;\n" +
                        "        proxy_set_header X-Forwarded-Proto $scheme;\n" +
                        "    }\n\n";
            }

            nginxConfig +=
                    "    location / {\n" +
                    "        try_files $uri $uri/ /index.html;\n" +
                    "    }\n" +
                    "}\n";

            byte[] configBytes =
                    nginxConfig.getBytes(StandardCharsets.UTF_8);

            String configPath =
                    "/tmp/deployflow-" + projectId + ".conf";

            ssh.uploadFile(
                    host, port, username, privateKey,
                    configBytes, configPath
            );

            // 28. Configure Nginx
            ssh.executeCommand(
                    host, port, username, privateKey,

                    "if [ -f /etc/nginx/sites-available/default ]; then " +
                    "sudo -n cp -a /etc/nginx/sites-available/default " +
                    "/etc/nginx/sites-available/default.deployflow-backup; " +
                    "fi && " +

                    "sudo -n mv " + configPath +
                    " /etc/nginx/sites-available/default && " +

                    "sudo -n nginx -t && " +
                    "sudo -n systemctl enable --now nginx && " +
                    "sudo -n systemctl reload nginx"
            );

            // 29. Verify frontend website
            String httpStatus = ssh.executeCommand(
                    host, port, username, privateKey,

                    "curl -s -o /dev/null -w '%{http_code}' " +
                    "http://127.0.0.1/"
            ).trim();

            if (!"200".equals(httpStatus)) {

                throw new RuntimeException(
                        "Website HTTP verification failed. Status: " +
                        httpStatus
                );
            }

            // 30. Mark deployment successful
            project.setDeploymentStatus("Deployed");
            projects.save(project);

            return "http://" + host;

        } catch (Exception ex) {

            project.setDeploymentStatus("Failed");
            projects.save(project);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Deployment failed: " + ex.getMessage(),
                    ex
            );
        }
    }

    // Validate user-provided project paths
    private String safePath(String value) {

        if (value == null ||
                !SAFE_PATH.matcher(value).matches() ||
                value.contains("..") ||
                value.startsWith("/") ||
                value.contains("//")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid build directory"
            );
        }

        return value;
    }
}
