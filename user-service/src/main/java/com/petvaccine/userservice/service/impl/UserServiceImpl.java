package com.petvaccine.userservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.BizException;
import com.petvaccine.common.CryptoUtil;
import com.petvaccine.common.JwtUtil;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.userservice.dto.Dtos.InternalUserView;
import com.petvaccine.userservice.dto.Dtos.LoginResponse;
import com.petvaccine.userservice.dto.Dtos.RegisterRequest;
import com.petvaccine.userservice.dto.Dtos.UserUpdateRequest;
import com.petvaccine.userservice.dto.Dtos.UserView;
import com.petvaccine.userservice.entity.SysUser;
import com.petvaccine.userservice.mapper.SysUserMapper;
import com.petvaccine.userservice.service.AuditService;
import com.petvaccine.userservice.service.UserService;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final CryptoUtil cryptoUtil;
    private final JwtUtil jwtUtil;
    private final AuditService auditService;

    public UserServiceImpl(SysUserMapper userMapper, PasswordEncoder passwordEncoder,
                       CryptoUtil cryptoUtil, JwtUtil jwtUtil, AuditService auditService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.cryptoUtil = cryptoUtil;
        this.jwtUtil = jwtUtil;
        this.auditService = auditService;
    }

    @Override
    public LoginResponse login(String username, String password, String ip) {
        SysUser user = findByUsername(username);
        boolean ok = user != null && Integer.valueOf(1).equals(user.getStatus())
                && passwordEncoder.matches(password, user.getPasswordHash());
        if (!ok) {
            auditService.record(user == null ? null : user.getId(), ip, "LOGIN", "SYS_USER",
                    user == null ? null : user.getId(), "FAIL", "用户名或密码错误");
            throw new BizException("用户名或密码错误");
        }
        String token = jwtUtil.generate(new UserPrincipal(user.getId(), user.getUsername(), user.getRole()));
        auditService.record(user.getId(), ip, "LOGIN", "SYS_USER", user.getId(), "SUCCESS", null);
        return new LoginResponse(token, toView(user));
    }

    @Override
    public UserView register(RegisterRequest req, String ip) {
        if (findByUsername(req.username()) != null) {
            throw new BizException("用户名已存在");
        }
        String role = req.role() == null || req.role().isBlank() ? UserPrincipal.ROLE_OWNER : req.role();
        if (!List.of(UserPrincipal.ROLE_OWNER, UserPrincipal.ROLE_VET, UserPrincipal.ROLE_ADMIN).contains(role)) {
            throw new BizException("角色不合法");
        }
        SysUser user = new SysUser();
        user.setUsername(req.username());
        user.setRealName(req.realName());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhoneEncrypted(cryptoUtil.encrypt(req.phone().getBytes(StandardCharsets.UTF_8)));
        user.setRole(role);
        user.setStatus(1);
        userMapper.insert(user);
        auditService.record(user.getId(), ip, "REGISTER", "SYS_USER", user.getId(), "SUCCESS", null);
        return toView(user);
    }

    @Override
    public ApiResponse<Page<UserView>> page(String keyword, String role, long pageNo, long pageSize) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword));
        }
        if (role != null && !role.isBlank()) {
            qw.eq(SysUser::getRole, role);
        }
        qw.orderByAsc(SysUser::getId);
        Page<SysUser> page = userMapper.selectPage(new Page<>(pageNo, pageSize), qw);
        Page<UserView> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toView).toList());
        return ApiResponse.ok(result);
    }

    @Override
    public UserView update(Long id, UserUpdateRequest req, UserPrincipal operator, String ip) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        if (operator.isOwner() && !operator.id().equals(id)) {
            throw new BizException("只能修改本人信息");
        }
        if (req.realName() != null && !req.realName().isBlank()) {
            user.setRealName(req.realName());
        }
        if (req.phone() != null && !req.phone().isBlank()) {
            user.setPhoneEncrypted(cryptoUtil.encrypt(req.phone().getBytes(StandardCharsets.UTF_8)));
        }
        if (req.password() != null && !req.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(req.password()));
        }
        if (operator.isAdmin()) {
            if (req.status() != null) {
                user.setStatus(req.status());
            }
            if (req.role() != null && !req.role().isBlank()) {
                user.setRole(req.role());
            }
        }
        userMapper.updateById(user);
        auditService.record(operator.id(), ip, "UPDATE_USER", "SYS_USER", id, "SUCCESS", null);
        return toView(user);
    }

    @Override
    public SysUser getByIdEntity(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        return user;
    }

    @Override
    public InternalUserView internalGet(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        return new InternalUserView(user.getId(), user.getUsername(), user.getRealName(),
                user.getRole(), CryptoUtil.maskPhone(decryptPhone(user)));
    }

    @Override
    public List<InternalUserView> internalBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return userMapper.selectBatchIds(ids).stream()
                .map(u -> new InternalUserView(u.getId(), u.getUsername(), u.getRealName(),
                        u.getRole(), CryptoUtil.maskPhone(decryptPhone(u))))
                .toList();
    }

    @Override
    public SysUser findByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
    }

    @Override
    public String decryptPhone(SysUser user) {
        if (user.getPhoneEncrypted() == null || user.getPhoneEncrypted().length == 0) {
            return null;
        }
        return new String(cryptoUtil.decrypt(user.getPhoneEncrypted()), StandardCharsets.UTF_8);
    }

    @Override
    public UserView toView(SysUser user) {
        return new UserView(user.getId(), user.getUsername(), user.getRealName(),
                CryptoUtil.maskPhone(decryptPhone(user)), user.getRole(), user.getStatus(),
                user.getCreatedAt() == null ? null : user.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
    }
}
