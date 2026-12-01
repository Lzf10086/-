package com.petvaccine.petservice.feign;

import com.petvaccine.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 用户服务 Feign 客户端：获取主人姓名与脱敏电话，Sentinel 熔断时走降级工厂。
 */
@FeignClient(name = "user-service", fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {

    @GetMapping("/api/user/internal/batch")
    ApiResponse<List<OwnerInfo>> batchOwners(@RequestParam("ids") List<Long> ids);

    record OwnerInfo(Long id, String username, String realName, String role, String phoneMasked) {
    }
}
