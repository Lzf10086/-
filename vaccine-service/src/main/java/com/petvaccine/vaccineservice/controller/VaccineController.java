package com.petvaccine.vaccineservice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.vaccineservice.dto.Dtos.BatchRequest;
import com.petvaccine.vaccineservice.dto.Dtos.BatchView;
import com.petvaccine.vaccineservice.dto.Dtos.CirculationRequest;
import com.petvaccine.vaccineservice.dto.Dtos.CirculationView;
import com.petvaccine.vaccineservice.dto.Dtos.VaccineRequest;
import com.petvaccine.vaccineservice.dto.Dtos.VaccineView;
import com.petvaccine.vaccineservice.service.VaccineCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "疫苗与批次", description = "疫苗基础信息、批次与流通记录管理")
@RestController
@RequestMapping("/api/vaccine")
public class VaccineController {

    private final VaccineCatalogService catalogService;

    public VaccineController(VaccineCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @Operation(summary = "分页查询疫苗基础信息")
    @GetMapping
    public ApiResponse<Page<VaccineView>> list(@RequestParam(required = false) String keyword,
                                               @RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size) {
        return catalogService.pageVaccines(keyword, page, size);
    }

    @Operation(summary = "查询全部启用疫苗（下拉选项）")
    @GetMapping("/all")
    public ApiResponse<java.util.List<VaccineView>> all() {
        return ApiResponse.ok(catalogService.listAllVaccines());
    }

    @Operation(summary = "新增疫苗（兽医/管理员）")
    @PostMapping
    @PreAuthorize("hasAnyRole('VETERINARIAN','ADMIN')")
    public ApiResponse<VaccineView> create(@Valid @RequestBody VaccineRequest req,
                                           @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(catalogService.createVaccine(req, me.id()));
    }

    @Operation(summary = "更新疫苗（兽医/管理员）")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('VETERINARIAN','ADMIN')")
    public ApiResponse<VaccineView> update(@PathVariable Long id, @Valid @RequestBody VaccineRequest req,
                                           @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(catalogService.updateVaccine(id, req, me.id()));
    }

    @Operation(summary = "分页查询疫苗批次")
    @GetMapping("/batches")
    public ApiResponse<Page<BatchView>> batches(@RequestParam(required = false) String keyword,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        return catalogService.pageBatches(keyword, page, size);
    }

    @Operation(summary = "查询可用批次（下拉选项）")
    @GetMapping("/batches/available")
    public ApiResponse<java.util.List<BatchView>> availableBatches() {
        return ApiResponse.ok(catalogService.listActiveBatches());
    }

    @Operation(summary = "登记疫苗批次（兽医/管理员）")
    @PostMapping("/batches")
    @PreAuthorize("hasAnyRole('VETERINARIAN','ADMIN')")
    public ApiResponse<BatchView> createBatch(@Valid @RequestBody BatchRequest req,
                                              @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(catalogService.createBatch(req, me.id()));
    }

    @Operation(summary = "更新批次信息（兽医/管理员）")
    @PutMapping("/batches/{id}")
    @PreAuthorize("hasAnyRole('VETERINARIAN','ADMIN')")
    public ApiResponse<BatchView> updateBatch(@PathVariable Long id, @RequestBody BatchRequest req,
                                              @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(catalogService.updateBatch(id, req, me.id()));
    }

    @Operation(summary = "分页查询流通记录")
    @GetMapping("/circulation")
    public ApiResponse<Page<CirculationView>> circulation(@RequestParam(required = false) String keyword,
                                                          @RequestParam(defaultValue = "1") long page,
                                                          @RequestParam(defaultValue = "10") long size) {
        return catalogService.pageCirculation(keyword, page, size);
    }

    @Operation(summary = "登记流通环节（兽医/管理员）")
    @PostMapping("/circulation")
    @PreAuthorize("hasAnyRole('VETERINARIAN','ADMIN')")
    public ApiResponse<CirculationView> createCirculation(@Valid @RequestBody CirculationRequest req,
                                                          @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(catalogService.createCirculation(req, me.id()));
    }
}
