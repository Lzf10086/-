package com.petvaccine.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class Dtos {

    public record LoginRequest(
            @NotBlank(message = "不能为空") String username,
            @NotBlank(message = "不能为空") String password) {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 32, message = "长度需为3-32") String username,
            @NotBlank @Size(min = 6, max = 32, message = "长度需为6-32") String password,
            @NotBlank String realName,
            @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确") @NotBlank String phone,
            String role) {
    }

    public record UserUpdateRequest(String realName, String phone, String password, Integer status, String role) {
    }

    /** 对外展示视图：手机号脱敏，绝不返回密文与口令。 */
    public record UserView(Long id, String username, String realName, String phoneMasked,
                           String role, Integer status, String createdAt) {
    }

    /** 供其他微服务（Feign）调用的内部视图：仅暴露脱敏手机号。 */
    public record InternalUserView(Long id, String username, String realName,
                                   String role, String phoneMasked) {
    }

    public record LoginResponse(String token, UserView user) {
    }
}
