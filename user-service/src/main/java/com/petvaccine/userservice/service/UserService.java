package com.petvaccine.userservice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.userservice.dto.Dtos.InternalUserView;
import com.petvaccine.userservice.dto.Dtos.LoginResponse;
import com.petvaccine.userservice.dto.Dtos.RegisterRequest;
import com.petvaccine.userservice.dto.Dtos.UserUpdateRequest;
import com.petvaccine.userservice.dto.Dtos.UserView;
import com.petvaccine.userservice.entity.SysUser;
import java.util.List;

/**
 * 用户与认证服务：登录签发 JWT、注册、账号资料维护（手机号 AES-256-GCM 加密存储、脱敏展示），
 * 以及供其他微服务通过 OpenFeign 调用的内部查询。
 */
public interface UserService {
    LoginResponse login(String username, String password, String ip);

    UserView register(RegisterRequest req, String ip);

    ApiResponse<Page<UserView>> page(String keyword, String role, long pageNo, long pageSize);

    UserView update(Long id, UserUpdateRequest req, UserPrincipal operator, String ip);

    SysUser getByIdEntity(Long id);

    InternalUserView internalGet(Long id);

    List<InternalUserView> internalBatch(List<Long> ids);

    SysUser findByUsername(String username);

    String decryptPhone(SysUser user);

    UserView toView(SysUser user);
}
