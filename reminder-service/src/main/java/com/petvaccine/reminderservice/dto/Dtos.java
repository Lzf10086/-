package com.petvaccine.reminderservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 到期提醒对外契约：列表、统计与扫描结果均为强类型视图，日期在服务端格式化。
 */
public class Dtos {

    /** 提醒列表行：状态与倒计时同时给出编码值与中文文案，便于前端直接展示。 */
    public record ReminderView(Long id, Long petId, Long vaccinationRecordId, Long ownerId,
                               String ownerName, String petName, String species, String vaccineName,
                               String vaccinationTime, String dueDate, Integer daysRemaining,
                               String status, String statusText, String dueText,
                               String remindAt, String createdAt,
                               @JsonProperty("isRead") Integer isRead) {
    }

    /** 提醒概览统计。 */
    public record ReminderSummary(long total, long pending, long overdue, int windowDays) {
    }

    /** 单次扫描结果：扫描、新增、去重跳过与逾期推进数量。 */
    public record ScanResult(int scanned, int created, int skipped,
                             int overdueReminders, int overdueRecords) {
    }
}
