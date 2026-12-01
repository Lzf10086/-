package com.petvaccine.petservice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.petservice.dto.Dtos.PetRequest;
import com.petvaccine.petservice.dto.Dtos.PetView;
import com.petvaccine.petservice.entity.Pet;

/**
 * 宠物档案服务：档案增删改查、主人敏感档案加密，并按角色做数据隔离
 * （主人仅见本人宠物，兽医/管理员可见全量）。
 */
public interface PetService {
    ApiResponse<Page<PetView>> page(String keyword, Long ownerId, UserPrincipal me, long pageNo, long pageSize);

    PetView get(Long id, UserPrincipal me);

    PetView create(PetRequest req, UserPrincipal me);

    PetView update(Long id, PetRequest req, UserPrincipal me);

    void delete(Long id, UserPrincipal me);

    /** 供疫苗服务校验宠物归属/存在性。 */
    Pet require(Long id, UserPrincipal me);

    Pet getInternal(Long id);
}
