package com.petvaccine.vaccineservice.service.impl;

import com.petvaccine.vaccineservice.entity.AuditLog;
import com.petvaccine.vaccineservice.mapper.AuditLogMapper;
import com.petvaccine.vaccineservice.service.AuditService;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class AuditServiceImpl implements AuditService {

    private final AuditLogMapper auditLogMapper;

    public AuditServiceImpl(AuditLogMapper auditLogMapper) {
        this.auditLogMapper = auditLogMapper;
    }

    @Override
    public void record(Long operatorId, String ip, String operation,
                       String resourceType, Long resourceId, String result, String detail) {
        AuditLog log = new AuditLog();
        log.setOperatorId(operatorId);
        log.setIp(ip);
        log.setOperation(operation);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        log.setResult(result);
        log.setDetail(detail);
        log.setCreatedAt(LocalDateTime.now());
        auditLogMapper.insert(log);
    }
}
