package com.petvaccine.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM 认证加密工具：用于敏感字段（手机号、宠物档案）与疫苗证明文件的加密存储。
 * 密文格式为 12 字节随机 IV + GCM 密文（含 16 字节认证标签）。
 */
@Component
public class CryptoUtil {

    public static final String KEY_VERSION = "aes-gcm-v1";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public CryptoUtil(@Value("${petvaccine.crypto.secret:pet-vaccine-default-data-secret-please-change}") String secret) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            this.key = new SecretKeySpec(digest, "AES");
        } catch (Exception e) {
            throw new IllegalStateException("初始化数据加密密钥失败", e);
        }
    }

    public byte[] encrypt(byte[] plain) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] body = cipher.doFinal(plain);
            byte[] out = new byte[iv.length + body.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(body, 0, out, iv.length, body.length);
            return out;
        } catch (Exception e) {
            throw new BizException("数据加密失败");
        }
    }

    public byte[] decrypt(byte[] cipherBytes) {
        if (cipherBytes == null || cipherBytes.length <= IV_LENGTH) {
            throw new BizException("密文数据不完整");
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key,
                    new GCMParameterSpec(TAG_BITS, cipherBytes, 0, IV_LENGTH));
            return cipher.doFinal(cipherBytes, IV_LENGTH, cipherBytes.length - IV_LENGTH);
        } catch (Exception e) {
            throw new BizException("数据解密失败或数据已被篡改");
        }
    }

    public String encryptText(String plain) {
        return plain == null ? null : Base64.getEncoder().encodeToString(encrypt(plain.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    public String decryptText(String base64Cipher) {
        return base64Cipher == null || base64Cipher.isBlank() ? null
                : new String(decrypt(Base64.getDecoder().decode(base64Cipher)), java.nio.charset.StandardCharsets.UTF_8);
    }

    /**
     * 手机号脱敏展示（前3后4）。
     */
    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
