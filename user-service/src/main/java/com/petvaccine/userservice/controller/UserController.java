package com.petvaccine.userservice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.userservice.dto.Dtos.UserUpdateRequest;
import com.petvaccine.userservice.dto.Dtos.UserView;
import com.petvaccine.userservice.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理：列表与更新仅 ADMIN 角色可访问（安全规则控制）。
 */
@Tag(name = "用户管理", description = "管理员维护账号与角色")
@RestController
@RequestMapping("/api/user/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "分页查询用户")
    @GetMapping
    public ApiResponse<Page<UserView>> list(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String role,
                                            @RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size) {
        return userService.page(keyword, role, page, size);
    }

    @Operation(summary = "更新用户（管理员可改角色/状态，普通用户仅改本人资料）")
    @PutMapping("/{id}")
    public ApiResponse<UserView> update(@PathVariable Long id,
                                        @RequestBody UserUpdateRequest req,
                                        @AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletRequest http) {
        return ApiResponse.ok(userService.update(id, req, principal, AuthController.clientIp(http)));
    }
}
