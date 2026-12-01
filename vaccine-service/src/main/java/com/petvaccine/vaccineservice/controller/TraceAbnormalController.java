package com.petvaccine.vaccineservice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.vaccineservice.dto.Dtos.AbnormalHandleRequest;
import com.petvaccine.vaccineservice.dto.Dtos.AbnormalRequest;
import com.petvaccine.vaccineservice.dto.Dtos.AbnormalView;
import com.petvaccine.vaccineservice.dto.Dtos.TraceResult;
import com.petvaccine.vaccineservice.service.AbnormalService;
import com.petvaccine.vaccineservice.service.TraceService;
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

@Tag(name = "溯源与异常", description = "疫苗批次溯源查询与异常接种记录处理")
@RestController
@RequestMapping("/api/vaccine")
public class TraceAbnormalController {

    private final TraceService traceService;
    private final AbnormalService abnormalService;

    public TraceAbnormalController(TraceService traceService, AbnormalService abnormalService) {
        this.traceService = traceService;
        this.abnormalService = abnormalService;
    }

    @Operation(summary = "按批次号溯源（批次→疫苗→厂家→流通→接种→异常）")
    @GetMapping("/trace/{batchNo}")
    @SentinelResource(value = "vaccine:trace", blockHandler = "traceBlocked")
    public ApiResponse<TraceResult> trace(@PathVariable String batchNo) {
        return ApiResponse.ok(traceService.trace(batchNo));
    }

    public ApiResponse<TraceResult> traceBlocked(String batchNo, BlockException ex) {
        return ApiResponse.fail("溯源请求过于频繁，请稍后再试");
    }

    @Operation(summary = "分页查询异常接种记录")
    @GetMapping("/abnormals")
    public ApiResponse<Page<AbnormalView>> list(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size,
                                                @AuthenticationPrincipal UserPrincipal me) {
        return abnormalService.page(keyword, status, me, page, size);
    }

    @Operation(summary = "报告异常接种（兽医/管理员/宠物主人）")
    @PostMapping("/abnormals")
    public ApiResponse<AbnormalView> create(@Valid @RequestBody AbnormalRequest req,
                                            @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(abnormalService.create(req, me));
    }

    @Operation(summary = "处理异常接种记录（兽医/管理员）")
    @PutMapping("/abnormals/{id}/handle")
    @PreAuthorize("hasAnyRole('VETERINARIAN','ADMIN')")
    public ApiResponse<AbnormalView> handle(@PathVariable Long id,
                                            @Valid @RequestBody AbnormalHandleRequest req,
                                            @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(abnormalService.handle(id, req, me));
    }
}
