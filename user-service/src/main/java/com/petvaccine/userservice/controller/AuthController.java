package com.petvaccine.userservice.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.userservice.dto.Dtos.LoginRequest;
import com.petvaccine.userservice.dto.Dtos.LoginResponse;
import com.petvaccine.userservice.dto.Dtos.RegisterRequest;
import com.petvaccine.userservice.dto.Dtos.UserView;
import com.petvaccine.userservice.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "认证接口", description = "登录、注册与当前用户")
@RestController
@RequestMapping("/api/user")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    @SentinelResource(value = "user:login", blockHandler = "loginBlocked")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        return ApiResponse.ok(userService.login(req.username(), req.password(), clientIp(http)));
    }

    public ApiResponse<LoginResponse> loginBlocked(LoginRequest req, HttpServletRequest http, BlockException ex) {
        return ApiResponse.fail("请求过于频繁，请稍后再试");
    }

    @Operation(summary = "用户注册（默认宠物主人角色）")
    @PostMapping("/register")
    public ApiResponse<UserView> register(@Valid @RequestBody RegisterRequest req, HttpServletRequest http) {
        return ApiResponse.ok(userService.register(req, clientIp(http)));
    }

    @Operation(summary = "查询当前登录用户")
    @GetMapping("/me")
    public ApiResponse<UserView> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(userService.toView(userService.getByIdEntity(principal.id())));
    }

    /** 服务间调用：仅返回脱敏信息。 */
    @GetMapping("/internal/{id}")
    public ApiResponse<Object> internalGet(@PathVariable Long id) {
        return ApiResponse.ok(userService.internalGet(id));
    }

    /** 服务间调用：批量获取脱敏用户信息。 */
    @GetMapping("/internal/batch")
    public ApiResponse<java.util.List<com.petvaccine.userservice.dto.Dtos.InternalUserView>> internalBatch(
            @RequestParam("ids") java.util.List<Long> ids) {
        return ApiResponse.ok(userService.internalBatch(ids));
    }

    static String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        return xff != null && !xff.isBlank() ? xff.split(",")[0].trim() : request.getRemoteAddr();
    }
}
