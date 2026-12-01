package com.petvaccine.vaccineservice.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.BizException;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.vaccineservice.dto.Dtos.AbnormalHandleRequest;
import com.petvaccine.vaccineservice.dto.Dtos.AbnormalRequest;
import com.petvaccine.vaccineservice.dto.Dtos.AbnormalView;
import com.petvaccine.vaccineservice.entity.AbnormalRecord;
import com.petvaccine.vaccineservice.entity.VaccinationRecord;
import com.petvaccine.vaccineservice.mapper.AbnormalRecordMapper;
import com.petvaccine.vaccineservice.mapper.VaccinationRecordMapper;
import com.petvaccine.vaccineservice.service.AbnormalService;
import com.petvaccine.vaccineservice.service.AuditService;
import com.petvaccine.vaccineservice.service.Row;
import com.petvaccine.vaccineservice.service.VaccinationService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AbnormalServiceImpl implements AbnormalService {

    private static final Set<String> STATUSES = Set.of("PENDING", "PROCESSING", "RESOLVED", "IGNORED");

    private final AbnormalRecordMapper abnormalMapper;
    private final VaccinationRecordMapper recordMapper;
    private final VaccinationService vaccinationService;
    private final AuditService auditService;

    public AbnormalServiceImpl(AbnormalRecordMapper abnormalMapper, VaccinationRecordMapper recordMapper,
                           VaccinationService vaccinationService, AuditService auditService) {
        this.abnormalMapper = abnormalMapper;
        this.recordMapper = recordMapper;
        this.vaccinationService = vaccinationService;
        this.auditService = auditService;
    }

    @Override
    public ApiResponse<Page<AbnormalView>> page(String keyword, String status, UserPrincipal me,
                                                long pageNo, long pageSize) {
        Page<Map<String, Object>> page = new Page<>(pageNo, pageSize);
        abnormalMapper.selectAbnormalPage(page, keyword, statusCode(status), me.isOwner() ? me.id() : null);
        Page<AbnormalView> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toView).toList());
        return ApiResponse.ok(result);
    }

    @Override
    @Transactional
    public AbnormalView create(AbnormalRequest req, UserPrincipal me) {
        Map<String, Object> record = vaccinationService.requireVisible(req.vaccinationRecordId(), me);
        AbnormalRecord a = new AbnormalRecord();
        a.setVaccinationRecordId(req.vaccinationRecordId());
        a.setAbnormalType(req.abnormalType());
        a.setDescription(req.description());
        a.setHandlingStatus("PENDING");
        a.setCreatedAt(LocalDateTime.now());
        abnormalMapper.insert(a);
        VaccinationRecord update = new VaccinationRecord();
        update.setId(req.vaccinationRecordId());
        update.setStatus("ABNORMAL");
        recordMapper.updateById(update);
        auditService.record(me.id(), null, "CREATE_ABNORMAL", "ABNORMAL_RECORD", a.getId(),
                "SUCCESS", Row.str(record, "petName") + ":" + req.abnormalType());
        return reload(a.getId(), record);
    }

    @Override
    @Transactional
    public AbnormalView handle(Long id, AbnormalHandleRequest req, UserPrincipal me) {
        if (me.isOwner()) {
            throw new BizException("异常处理仅兽医或管理员可操作");
        }
        AbnormalRecord a = abnormalMapper.selectById(id);
        if (a == null) {
            throw new BizException("异常记录不存在");
        }
        String status = statusCode(req.handlingStatus());
        if (status == null || !STATUSES.contains(status)) {
            throw new BizException("处理状态不合法");
        }
        a.setHandlingStatus(status);
        a.setHandlerId(me.id());
        a.setHandledAt(LocalDateTime.now());
        a.setHandleRemark(req.handleRemark());
        abnormalMapper.updateById(a);
        if ("RESOLVED".equals(status) || "IGNORED".equals(status)) {
            boolean openRemains = abnormalMapper.selectCount(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AbnormalRecord>()
                            .eq(AbnormalRecord::getVaccinationRecordId, a.getVaccinationRecordId())
                            .in(AbnormalRecord::getHandlingStatus, "PENDING", "PROCESSING")) > 0;
            if (!openRemains) {
                VaccinationRecord update = new VaccinationRecord();
                update.setId(a.getVaccinationRecordId());
                update.setStatus("NORMAL");
                recordMapper.updateById(update);
            }
        }
        auditService.record(me.id(), null, "HANDLE_ABNORMAL", "ABNORMAL_RECORD", id, "SUCCESS", status);
        return reload(id, recordMapper.selectVaccinationDetail(a.getVaccinationRecordId()));
    }

    @Override
    public List<AbnormalView> listByBatch(Long batchId) {
        return abnormalMapper.selectByBatch(batchId).stream().map(this::toView).toList();
    }

    private AbnormalView reload(Long id, Map<String, Object> record) {
        AbnormalRecord a = abnormalMapper.selectById(id);
        return new AbnormalView(a.getId(), a.getVaccinationRecordId(),
                record == null ? null : Row.str(record, "petName"),
                record == null ? null : Row.str(record, "vaccineName"),
                record == null ? null : Row.str(record, "batchNo"),
                a.getAbnormalType(), a.getDescription(),
                a.getCreatedAt() == null ? null : a.getCreatedAt().toString().substring(0, 16),
                a.getHandlerId(), null,
                a.getHandledAt() == null ? null : a.getHandledAt().toString().substring(0, 16),
                a.getHandleRemark(), displayStatus(a.getHandlingStatus()));
    }

    private AbnormalView toView(Map<String, Object> row) {
        return new AbnormalView(Row.lng(row, "id"), Row.lng(row, "vaccinationRecordId"),
                Row.str(row, "petName"), Row.str(row, "vaccineName"), Row.str(row, "batchNo"),
                Row.str(row, "abnormalType"), Row.str(row, "description"), Row.str(row, "createdAt"),
                Row.lng(row, "handlerId"), Row.str(row, "handlerName"), Row.str(row, "handledAt"),
                Row.str(row, "handleRemark"), displayStatus(Row.str(row, "handlingStatus")));
    }

    static String statusCode(String display) {
        if (display == null || display.isBlank()) {
            return null;
        }
        return switch (display) {
            case "待处理" -> "PENDING";
            case "处理中" -> "PROCESSING";
            case "已处理", "已解决" -> "RESOLVED";
            case "已忽略" -> "IGNORED";
            default -> display.toUpperCase();
        };
    }

    static String displayStatus(String code) {
        if (code == null) {
            return "待处理";
        }
        return switch (code) {
            case "PENDING" -> "待处理";
            case "PROCESSING" -> "处理中";
            case "RESOLVED" -> "已处理";
            case "IGNORED" -> "已忽略";
            default -> code;
        };
    }
}
