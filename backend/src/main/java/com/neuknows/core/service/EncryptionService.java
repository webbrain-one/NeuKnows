package com.neuknows.core.service;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class EncryptionService {

    @Value("${app.security.encryption.secret-key}")
    private String secretKeyString;

    private static final String ENCRYPTION_ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12; // 96 bits
    private static final int GCM_TAG_LENGTH = 16; // 128 bits

    private SecretKey getSecretKey() {
        byte[] decodedKey = Base64.getDecoder().decode(secretKeyString);
        return new SecretKeySpec(decodedKey, 0, decodedKey.length, "AES");
    }

    public String encrypt(String plaintext) {
        if (plaintext == null) return null;
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            new java.security.SecureRandom().nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM);
            GCMParameterSpec gcmParameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH * 8, iv);
            cipher.init(Cipher.ENCRYPT_MODE, getSecretKey(), gcmParameterSpec);

            byte[] cipherText = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            
            // 将 IV 和密文合并存储
            ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + cipherText.length);
            byteBuffer.put(iv);
            byteBuffer.put(cipherText);

            return Base64.getEncoder().encodeToString(byteBuffer.array());
        } catch (GeneralSecurityException e) { 
            // 这表明发生了严重的配置错误或内部错误
            throw new RuntimeException("加密操作失败，请检查加密配置", e);
        }
    }

    public String decrypt(String base64EncryptedData) {
        if (base64EncryptedData == null) return null;
        try {
            byte[] encryptedData = Base64.getDecoder().decode(base64EncryptedData);
            
            Cipher cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM);
            // 从加密数据中提取 IV
            GCMParameterSpec gcmParameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH * 8, encryptedData, 0, GCM_IV_LENGTH);
            cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), gcmParameterSpec);

            // 提取真正的密文进行解密
            byte[] original = cipher.doFinal(encryptedData, GCM_IV_LENGTH, encryptedData.length - GCM_IV_LENGTH);

            return new String(original, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) { 
            // 解密失败通常意味着数据被篡改或密钥不匹配
            throw new RuntimeException("解密操作失败，可能是数据损坏或密钥不匹配", e);
        }
    }
}