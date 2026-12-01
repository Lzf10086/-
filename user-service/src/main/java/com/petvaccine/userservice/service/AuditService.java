package com.petvaccine.userservice.service;

/** 操作审计：记录登录、注册及账号变更等关键操作。 */
public interface AuditService {
    void record(Long operatorId, String ip, String operation,
            String resourceType, Long resourceId, String result, String detail);
}
