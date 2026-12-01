package com.petvaccine.reminderservice.service;

/** 操作审计：记录提醒扫描、标记已读等关键操作。 */
public interface AuditService {
    void record(Long operatorId, String operation, String resourceType,
            Long resourceId, String result, String detail);
}
