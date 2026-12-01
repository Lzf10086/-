package com.petvaccine.petservice.feign;

import com.petvaccine.common.ApiResponse;
import com.petvaccine.petservice.feign.UserClient.OwnerInfo;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        return ids -> ApiResponse.fail("用户服务暂不可用，已启用降级");
    }
}
