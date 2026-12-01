package com.petvaccine.common;

/**
 * 登录用户主体：由网关与各微服务的 JWT 过滤器解析后注入安全上下文。
 */
public record UserPrincipal(Long id, String username, String role) {

    public static final String ROLE_OWNER = "PET_OWNER";
    public static final String ROLE_VET = "VETERINARIAN";
    public static final String ROLE_ADMIN = "ADMIN";

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role);
    }

    public boolean isVet() {
        return ROLE_VET.equals(role);
    }

    public boolean isOwner() {
        return ROLE_OWNER.equals(role);
    }
}
