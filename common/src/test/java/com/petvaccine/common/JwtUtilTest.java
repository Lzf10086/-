package com.petvaccine.common;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class JwtUtilTest {

    private static final String SECRET = "unit-test-secret-0123456789";

    private JwtUtil jwtUtil(long ttlHours) {
        return new JwtUtil(SECRET, ttlHours);
    }

    @Test
    void generateThenParseReturnsSamePrincipal() {
        JwtUtil util = jwtUtil(12);
        UserPrincipal me = new UserPrincipal(7L, "owner_lin", UserPrincipal.ROLE_OWNER);
        UserPrincipal parsed = util.parse(util.generate(me));
        Assertions.assertEquals(me, parsed);
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtUtil util = jwtUtil(12);
        String token = util.generate(new UserPrincipal(7L, "owner_lin", UserPrincipal.ROLE_OWNER));
        String[] parts = token.split("\\.");
        String forged = parts[0] + "." + java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"uid\":1,\"username\":\"admin\",\"role\":\"ADMIN\",\"exp\":9999999999}"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8)) + "." + parts[2];
        Assertions.assertNull(util.parse(forged));
    }

    @Test
    void tokenSignedWithOtherSecretIsRejected() {
        String token = jwtUtil(12).generate(new UserPrincipal(1L, "admin", UserPrincipal.ROLE_ADMIN));
        Assertions.assertNull(new JwtUtil("another-secret-0123456789", 12).parse(token));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtUtil expired = jwtUtil(-1);
        Assertions.assertNull(expired.parse(expired.generate(
                new UserPrincipal(1L, "admin", UserPrincipal.ROLE_ADMIN))));
    }

    @Test
    void blankOrMalformedTokenIsRejected() {
        JwtUtil util = jwtUtil(12);
        Assertions.assertNull(util.parse(null));
        Assertions.assertNull(util.parse(""));
        Assertions.assertNull(util.parse("a.b"));
    }
}
