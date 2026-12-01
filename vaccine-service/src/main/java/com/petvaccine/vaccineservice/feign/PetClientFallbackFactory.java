package com.petvaccine.vaccineservice.feign;

import com.petvaccine.common.ApiResponse;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class PetClientFallbackFactory implements FallbackFactory<PetClient> {

    @Override
    public PetClient create(Throwable cause) {
        return id -> ApiResponse.fail("宠物服务暂不可用");
    }
}
