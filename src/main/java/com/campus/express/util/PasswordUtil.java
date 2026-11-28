package com.campus.express.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** 密码工具：数据库只存 SHA-256(盐 + 明文)，不存明文密码。 */
public final class PasswordUtil {
    private static final String SALT = "campus-express$";

    private PasswordUtil() {
    }

    public static String hash(String rawPassword) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((SALT + rawPassword).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前 JDK 不支持 SHA-256", e);
        }
    }

    public static boolean matches(String rawPassword, String hash) {
        return hash != null && hash.equalsIgnoreCase(hash(rawPassword));
    }
}
