
package com.deployflow.service;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class GitHubWebhookService {

    private static final String HMAC_SHA256 = "HmacSHA256";

    // Generate a unique secret for each project
    public String generateSecret() {

        byte[] secretBytes = new byte[32];

        new SecureRandom().nextBytes(secretBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(secretBytes);
    }

    // Verify GitHub webhook signature
    public boolean verifySignature(
            String payload,
            String signature,
            String secret
    ) {

        try {

            if (payload == null ||
                    signature == null ||
                    secret == null ||
                    !signature.startsWith("sha256=")) {

                return false;
            }

            String receivedSignature =
                    signature.substring(7);

            if (!receivedSignature.matches("[a-fA-F0-9]{64}")) {
                return false;
            }

            Mac mac = Mac.getInstance(HMAC_SHA256);

            SecretKeySpec secretKey = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    HMAC_SHA256
            );

            mac.init(secretKey);

            byte[] hash = mac.doFinal(
                    payload.getBytes(StandardCharsets.UTF_8)
            );

            String expectedSignature =
                    HexFormat.of().formatHex(hash);

            return MessageDigest.isEqual(
                    expectedSignature.getBytes(StandardCharsets.US_ASCII),
                    receivedSignature.toLowerCase()
                            .getBytes(StandardCharsets.US_ASCII)
            );

        } catch (Exception ex) {

            return false;
        }
    }
}
