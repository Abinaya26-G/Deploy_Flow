
package com.deployflow.service;

import com.jcraft.jsch.*;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Properties;

@Service
public class SshConnectionService {

    private Session createSession(
            String host,
            int port,
            String username,
            String privateKey
    ) throws Exception {

        JSch jsch = new JSch();

        String knownHosts = Path.of(
                System.getProperty("user.home"),
                ".ssh",
                "known_hosts"
        ).toString();

        jsch.setKnownHosts(knownHosts);

        jsch.addIdentity(
                "deployflow-key",
                privateKey.getBytes(StandardCharsets.UTF_8),
                null,
                null
        );

        Session session = jsch.getSession(username, host, port);

        Properties config = new Properties();
        config.put("StrictHostKeyChecking", "yes");

        session.setConfig(config);
        session.connect(10000);

        return session;
    }

    public boolean testConnection(
            String host,
            int port,
            String username,
            String privateKey
    ) {
        Session session = null;

        try {
            session = createSession(host, port, username, privateKey);
            return session.isConnected();

        } catch (Exception e) {
            throw new RuntimeException("SSH connection failed", e);

        } finally {
            if (session != null && session.isConnected()) {
                session.disconnect();
            }
        }
    }

    public String executeCommand(
            String host,
            int port,
            String username,
            String privateKey,
            String command
    ) {
        Session session = null;
        ChannelExec channel = null;

        try {
            session = createSession(host, port, username, privateKey);

            channel = (ChannelExec) session.openChannel("exec");

            ByteArrayOutputStream output = new ByteArrayOutputStream();

            channel.setCommand(command);
            channel.setInputStream(null);

            // Capture both stdout and stderr
            channel.setOutputStream(output);
            channel.setErrStream(output);

            channel.connect(10000);

            long start = System.currentTimeMillis();

            while (!channel.isClosed()) {

                if (System.currentTimeMillis() - start > 600000) {
                    channel.disconnect();
                    throw new RuntimeException(
                            "Remote command timed out after 10 minutes"
                    );
                }

                Thread.sleep(200);
            }

            String result = output.toString(StandardCharsets.UTF_8);

            int exitStatus = channel.getExitStatus();

            if (exitStatus != 0) {
                throw new RuntimeException(
                        "Remote command failed with exit code "
                                + exitStatus + ":\n" + result
                );
            }

            return result;

        } catch (Exception e) {
            throw new RuntimeException(
                    "EC2 command failed: " + e.getMessage(), e
            );

        } finally {
            if (channel != null && channel.isConnected()) {
                channel.disconnect();
            }

            if (session != null && session.isConnected()) {
                session.disconnect();
            }
        }
    }

    public void uploadFile(
            String host,
            int port,
            String username,
            String privateKey,
            byte[] fileBytes,
            String remotePath
    ) {
        Session session = null;
        ChannelSftp channel = null;

        try {
            session = createSession(host, port, username, privateKey);

            channel = (ChannelSftp) session.openChannel("sftp");
            channel.connect(10000);

            channel.put(
                    new ByteArrayInputStream(fileBytes),
                    remotePath
            );

        } catch (Exception e) {
            throw new RuntimeException(
                    "EC2 file upload failed: " + e.getMessage(), e
            );

        } finally {
            if (channel != null && channel.isConnected()) {
                channel.disconnect();
            }

            if (session != null && session.isConnected()) {
                session.disconnect();
            }
        }
    }
}
