package com.petvaccine.userservice.config;

import com.petvaccine.common.UserPrincipal;
import com.petvaccine.userservice.dto.Dtos.RegisterRequest;
import com.petvaccine.userservice.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 首次启动时预置演示账号（口令均为 123456，BCrypt 加密入库）。
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserService userService;

    public DataInitializer(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void run(String... args) {
        List.of(
                new RegisterRequest("admin", "123456", "系统管理员", "13800000001", UserPrincipal.ROLE_ADMIN),
                new RegisterRequest("vet_li", "123456", "李医生", "13800000002", UserPrincipal.ROLE_VET),
                new RegisterRequest("vet_zhou", "123456", "周医生", "13800000007", UserPrincipal.ROLE_VET),
                new RegisterRequest("owner_lin", "123456", "林女士", "13812342186", UserPrincipal.ROLE_OWNER),
                new RegisterRequest("owner_chen", "123456", "陈先生", "13998766021", UserPrincipal.ROLE_OWNER),
                new RegisterRequest("owner_wang", "123456", "王女士", "18677663058", UserPrincipal.ROLE_OWNER),
                new RegisterRequest("owner_zhao", "123456", "赵先生", "13705614912", UserPrincipal.ROLE_OWNER)
        ).forEach(req -> {
            if (userService.findByUsername(req.username()) == null) {
                userService.register(req, "127.0.0.1");
                log.info("预置账号: {}", req.username());
            }
        });
    }
}
