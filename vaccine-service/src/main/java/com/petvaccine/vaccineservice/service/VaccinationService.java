package com.petvaccine.vaccineservice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.vaccineservice.dto.Dtos.FileView;
import com.petvaccine.vaccineservice.dto.Dtos.VaccinationRequest;
import com.petvaccine.vaccineservice.dto.Dtos.VaccinationView;
import java.util.List;
import java.util.Map;

/**
 * 接种记录登记与查询：记录含批次、厂家与流通环节对应的批次信息；
 * 下次接种日期缺省时按疫苗标准接种间隔自动推算。
 */
public interface VaccinationService {
    ApiResponse<Page<VaccinationView>> page(String keyword, UserPrincipal me, long pageNo, long pageSize);

    VaccinationView detail(Long id, UserPrincipal me);

    /** 宠物服务确认存在且主人有权时的接种记录（供权限判定）。 */
    Map<String, Object> requireVisible(Long id, UserPrincipal me);

    VaccinationView create(VaccinationRequest req, UserPrincipal me);

    /** 溯源场景的批量视图转换。 */
    List<VaccinationView> decoratePublic(List<Map<String, Object>> rows);

    FileView toFileView(com.petvaccine.vaccineservice.entity.FileMetadata f);
}
