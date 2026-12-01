package com.petvaccine.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 轻量 JWT（HS256）工具：无第三方依赖，网关（WebFlux）与各微服务（Servlet）共用。
 */
@Component
public class JwtUtil {

    private static final String HEADER = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] secret;
    private final long ttlMillis;
    private final ObjectMapper mapper = new ObjectMapper();

    public JwtUtil(@Value("${petvaccine.jwt.secret:pet-vaccine-default-jwt-secret-please-change-0123456789}") String secret,
                   @Value("${petvaccine.jwt.ttl-hours:12}") long ttlHours) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlMillis = ttlHours * 3600_000L;
    }

    public String generate(UserPrincipal principal) {
        try {
            ObjectNode claims = mapper.createObjectNode();
            claims.put("uid", principal.id());
            claims.put("username", principal.username());
            claims.put("role", principal.role());
            long now = System.currentTimeMillis();
            claims.put("iat", now / 1000);
            claims.put("exp", (now + ttlMillis) / 1000);
            String payload = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mapper.writeValueAsBytes(claims));
            String content = HEADER + "." + payload;
            return content + "." + sign(content);
        } catch (Exception e) {
            throw new BizException("生成登录令牌失败");
        }
    }

    /**
     * 校验签名与有效期，非法或过期返回 null。
     */
    public UserPrincipal parse(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        try {
            String expected = sign(parts[0] + "." + parts[1]);
            if (!constantTimeEquals(expected, parts[2])) {
                return null;
            }
            JsonNode claims = mapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            long exp = claims.path("exp").asLong(0);
            if (exp * 1000 < System.currentTimeMillis()) {
                return null;
            }
            return new UserPrincipal(claims.path("uid").asLong(),
                    claims.path("username").asText(),
                    claims.path("role").asText());
        } catch (Exception e) {
            return null;
        }
    }

    private String sign(String content) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
    }

    private static boolean constantTimeEquals(String a, String b) {
        return java.security.MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
