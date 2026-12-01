package com.petvaccine.reminderservice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.reminderservice.dto.Dtos.ReminderSummary;
import com.petvaccine.reminderservice.dto.Dtos.ReminderView;
import com.petvaccine.reminderservice.dto.Dtos.ScanResult;
import com.petvaccine.reminderservice.entity.ReminderTaskRun;
import java.util.List;

/**
 * 到期提醒服务：每日全量扫描接种档案，按去重键生成不漏发、不重发的提醒，
 * 并提供提醒列表、已读标记与任务执行记录。
 */
public interface ReminderService {
    /**
     * 每日全量扫描：向过去与未来各覆盖 windowDays 天，按到期日逐日取出待提醒档案，
     * 按去重键防重复生成提醒，并把已逾期的提醒/接种记录状态推进。返回本次执行统计。
     */
    ScanResult scan(String triggerType, Long operatorId);

    Page<ReminderView> page(String keyword, String status, Long ownerIdFilter,
            UserPrincipal me, long page, long size);

    void markRead(Long reminderId, UserPrincipal me);

    long unreadCount(UserPrincipal me);

    List<ReminderTaskRun> recentRuns(int limit);

    ReminderSummary summary(UserPrincipal me);
}
