package com.deployflow.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class TokenEncryptionService {
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();
    public TokenEncryptionService(@Value("${github.token-encryption-secret}") String secret) {
        try { if(secret == null || secret.length() < 32) throw new IllegalArgumentException("GITHUB_TOKEN_ENCRYPTION_SECRET must contain at least 32 characters");
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8)); key=new SecretKeySpec(digest,"AES");
        } catch(Exception e){throw new IllegalStateException("Could not initialize GitHub token encryption",e);}
    }
    public String encrypt(String value) {
        if(value==null || value.isBlank()) return null;
        try { byte[] iv=new byte[12]; random.nextBytes(iv); Cipher c=Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE,key,new GCMParameterSpec(128,iv)); byte[] encrypted=c.doFinal(value.getBytes(StandardCharsets.UTF_8)); return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length+encrypted.length).put(iv).put(encrypted).array()); }
        catch(Exception e){throw new IllegalStateException("Could not encrypt GitHub token",e);}
    }
    public String decrypt(String value) {
        if(value==null || value.isBlank()) return null;
        try { byte[] all=Base64.getDecoder().decode(value); ByteBuffer b=ByteBuffer.wrap(all); byte[] iv=new byte[12]; b.get(iv); byte[] encrypted=new byte[b.remaining()]; b.get(encrypted); Cipher c=Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,iv)); return new String(c.doFinal(encrypted),StandardCharsets.UTF_8); }
        catch(Exception e){throw new IllegalStateException("Could not decrypt GitHub token. Check GITHUB_TOKEN_ENCRYPTION_SECRET.",e);}
    }
}
