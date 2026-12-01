package com.petvaccine.petservice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.petservice.dto.Dtos.PetRequest;
import com.petvaccine.petservice.dto.Dtos.PetView;
import com.petvaccine.petservice.service.PetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "宠物档案", description = "宠物基础信息的登记与维护")
@RestController
@RequestMapping("/api/pet")
public class PetController {

    private final PetService petService;

    public PetController(PetService petService) {
        this.petService = petService;
    }

    @Operation(summary = "分页查询宠物档案（主人仅见本人宠物）")
    @GetMapping
    public ApiResponse<Page<PetView>> list(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Long ownerId,
                                           @RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size,
                                           @AuthenticationPrincipal UserPrincipal me) {
        return petService.page(keyword, ownerId, me, page, size);
    }

    @Operation(summary = "查询宠物详情")
    @GetMapping("/{id}")
    public ApiResponse<PetView> get(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(petService.get(id, me));
    }

    @Operation(summary = "登记宠物档案")
    @PostMapping
    public ApiResponse<PetView> create(@Valid @RequestBody PetRequest req, @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(petService.create(req, me));
    }

    @Operation(summary = "修改宠物档案")
    @PutMapping("/{id}")
    public ApiResponse<PetView> update(@PathVariable Long id, @Valid @RequestBody PetRequest req,
                                       @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(petService.update(id, req, me));
    }

    @Operation(summary = "删除宠物档案")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        petService.delete(id, me);
        return ApiResponse.ok(null);
    }

    /** 服务间调用（疫苗服务登记接种时校验宠物存在）。 */
    @GetMapping("/internal/{id}")
    public ApiResponse<java.util.Map<String, Object>> internalGet(@PathVariable Long id) {
        com.petvaccine.petservice.entity.Pet pet = petService.getInternal(id);
        return ApiResponse.ok(java.util.Map.of(
                "id", pet.getId(), "ownerId", pet.getOwnerId(),
                "name", pet.getName() == null ? "" : pet.getName(),
                "species", pet.getSpecies() == null ? "" : pet.getSpecies()));
    }
}
