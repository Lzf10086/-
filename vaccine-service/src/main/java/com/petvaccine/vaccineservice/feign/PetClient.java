package com.petvaccine.vaccineservice.feign;

import com.petvaccine.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 宠物服务 Feign 客户端：登记接种前校验宠物存在，服务不可用时走降级。
 */
@FeignClient(name = "pet-service", fallbackFactory = PetClientFallbackFactory.class)
public interface PetClient {

    @GetMapping("/api/pet/internal/{id}")
    ApiResponse<PetInfo> getInternal(@PathVariable("id") Long id);

    record PetInfo(Long id, Long ownerId, String name, String species) {
    }
}
