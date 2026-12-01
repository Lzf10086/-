package com.petvaccine.vaccineservice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.vaccineservice.dto.Dtos.AbnormalHandleRequest;
import com.petvaccine.vaccineservice.dto.Dtos.AbnormalRequest;
import com.petvaccine.vaccineservice.dto.Dtos.AbnormalView;
import java.util.List;

/** 异常接种记录：主人可报告、兽医/管理员登记与处理，形成可追踪闭环。 */
public interface AbnormalService {
    ApiResponse<Page<AbnormalView>> page(String keyword, String status, UserPrincipal me,
            long pageNo, long pageSize);

    AbnormalView create(AbnormalRequest req, UserPrincipal me);

    AbnormalView handle(Long id, AbnormalHandleRequest req, UserPrincipal me);

    List<AbnormalView> listByBatch(Long batchId);
}
