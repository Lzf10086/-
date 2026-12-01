package com.petvaccine.reminderservice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.reminderservice.dto.Dtos.ReminderSummary;
import com.petvaccine.reminderservice.dto.Dtos.ReminderView;
import com.petvaccine.reminderservice.dto.Dtos.ScanResult;
import com.petvaccine.reminderservice.entity.ReminderTaskRun;
import com.petvaccine.reminderservice.service.ReminderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "到期接种提醒", description = "定时扫描生成提醒、提醒列表与已读")
@RestController
@RequestMapping("/api/reminder")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Operation(summary = "分页查询到期提醒（主人仅见本人提醒）")
    @GetMapping
    public ApiResponse<Page<ReminderView>> list(@RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) String status,
                                                       @RequestParam(required = false) Long ownerId,
                                                       @RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(reminderService.page(keyword, status, ownerId, me, page, size));
    }

    @Operation(summary = "未读提醒数量")
    @GetMapping("/unread-count")
    public ApiResponse<Long> unreadCount(@AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(reminderService.unreadCount(me));
    }

    @Operation(summary = "提醒统计概览")
    @GetMapping("/summary")
    public ApiResponse<ReminderSummary> summary(@AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(reminderService.summary(me));
    }

    @Operation(summary = "标记提醒已读")
    @PostMapping("/{id}/read")
    public ApiResponse<Void> read(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        reminderService.markRead(id, me);
        return ApiResponse.ok(null);
    }

    @Operation(summary = "手动触发扫描（管理员）")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/scan")
    public ApiResponse<ScanResult> scan(@AuthenticationPrincipal UserPrincipal me) {
        return ApiResponse.ok(reminderService.scan("MANUAL", me == null ? null : me.id()));
    }

    @Operation(summary = "最近任务执行记录（管理员）")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/task-runs")
    public ApiResponse<List<ReminderTaskRun>> taskRuns(@RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.ok(reminderService.recentRuns(limit));
    }
}
