package com.petvaccine.vaccineservice.service;

/** 操作审计：登记文件上传/查看/下载、批次与接种变更等关键操作。 */
public interface AuditService {
    void record(Long operatorId, String ip, String operation,
            String resourceType, Long resourceId, String result, String detail);
}
