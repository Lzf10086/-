package com.petvaccine.vaccineservice.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.BizException;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.vaccineservice.dto.Dtos.FileView;
import com.petvaccine.vaccineservice.dto.Dtos.VaccinationRequest;
import com.petvaccine.vaccineservice.dto.Dtos.VaccinationView;
import com.petvaccine.vaccineservice.entity.Vaccine;
import com.petvaccine.vaccineservice.entity.VaccineBatch;
import com.petvaccine.vaccineservice.feign.PetClient;
import com.petvaccine.vaccineservice.mapper.VaccinationRecordMapper;
import com.petvaccine.vaccineservice.mapper.VaccineBatchMapper;
import com.petvaccine.vaccineservice.mapper.VaccineMapper;
import com.petvaccine.vaccineservice.service.AuditService;
import com.petvaccine.vaccineservice.service.CertFileService;
import com.petvaccine.vaccineservice.service.Row;
import com.petvaccine.vaccineservice.service.VaccinationService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VaccinationServiceImpl implements VaccinationService {

    private final VaccinationRecordMapper recordMapper;
    private final VaccineBatchMapper batchMapper;
    private final VaccineMapper vaccineMapper;
    private final CertFileService certFileService;
    private final PetClient petClient;
    private final AuditService auditService;

    public VaccinationServiceImpl(VaccinationRecordMapper recordMapper, VaccineBatchMapper batchMapper,
                              VaccineMapper vaccineMapper, CertFileService certFileService,
                              PetClient petClient, AuditService auditService) {
        this.recordMapper = recordMapper;
        this.batchMapper = batchMapper;
        this.vaccineMapper = vaccineMapper;
        this.certFileService = certFileService;
        this.petClient = petClient;
        this.auditService = auditService;
    }

    @Override
    public ApiResponse<Page<VaccinationView>> page(String keyword, UserPrincipal me, long pageNo, long pageSize) {
        Page<Map<String, Object>> page = new Page<>(pageNo, pageSize);
        recordMapper.selectVaccinationPage(page, keyword, me.isOwner() ? me.id() : null);
        List<VaccinationView> rows = decorate(page.getRecords());
        Page<VaccinationView> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(rows);
        return ApiResponse.ok(result);
    }

    @Override
    public VaccinationView detail(Long id, UserPrincipal me) {
        Map<String, Object> row = requireVisible(id, me);
        return decorate(List.of(row)).get(0);
    }

    @Override
    public Map<String, Object> requireVisible(Long id, UserPrincipal me) {
        Map<String, Object> row = recordMapper.selectVaccinationDetail(id);
        if (row == null) {
            throw new BizException("接种记录不存在");
        }
        Long ownerId = Row.lng(row, "ownerId");
        if (me.isOwner() && !me.id().equals(ownerId)) {
            throw new BizException("无权查看他人宠物的接种记录");
        }
        return row;
    }

    @Override
    @Transactional
    public VaccinationView create(VaccinationRequest req, UserPrincipal me) {
        if (me.isOwner()) {
            throw new BizException("接种记录须由兽医或管理员登记");
        }
        var petResp = petClient.getInternal(req.petId());
        if (petResp == null || !petResp.isSuccess() || petResp.getData() == null) {
            throw new BizException("宠物不存在或宠物服务暂不可用");
        }
        VaccineBatch batch = batchMapper.selectById(req.batchId());
        if (batch == null) {
            throw new BizException("疫苗批次不存在");
        }
        if (batch.getExpiryDate() != null && batch.getExpiryDate().isBefore(LocalDate.now())) {
            throw new BizException("该批次已过期，不能用于接种");
        }
        if (batch.getQuantity() == null || batch.getQuantity() <= 0) {
            throw new BizException("该批次库存不足");
        }
        Vaccine vaccine = vaccineMapper.selectById(batch.getVaccineId());
        LocalDateTime time = VaccineCatalogServiceImpl.parseDateTime(req.vaccinationTime(), "接种时间");
        if (time == null) {
            throw new BizException("接种时间不能为空");
        }
        LocalDate due = VaccineCatalogServiceImpl.parseDate(req.nextDueDate(), "下次接种日期");
        if (due == null && vaccine != null && vaccine.getIntervalDays() != null && vaccine.getIntervalDays() > 0) {
            due = time.toLocalDate().plusDays(vaccine.getIntervalDays());
        }
        var record = new com.petvaccine.vaccineservice.entity.VaccinationRecord();
        record.setPetId(req.petId());
        record.setVaccineId(batch.getVaccineId());
        record.setBatchId(batch.getId());
        record.setVeterinarianId(req.veterinarianId() != null && me.isAdmin() ? req.veterinarianId() : me.id());
        record.setVaccinationTime(time);
        record.setNextDueDate(due);
        record.setManufacturer(batch.getManufacturer());
        record.setStatus("NORMAL");
        record.setRemark(req.remark());
        recordMapper.insert(record);

        batch.setQuantity(batch.getQuantity() - 1);
        batchMapper.updateById(batch);
        auditService.record(me.id(), null, "CREATE_VACCINATION", "VACCINATION_RECORD",
                record.getId(), "SUCCESS", "batch=" + batch.getBatchNo());
        Map<String, Object> row = recordMapper.selectVaccinationDetail(record.getId());
        return decorate(List.of(row)).get(0);
    }

    @Override
    public List<VaccinationView> decoratePublic(List<Map<String, Object>> rows) {
        return decorate(rows);
    }

    private List<VaccinationView> decorate(List<Map<String, Object>> rows) {
        List<Long> ids = rows.stream().map(r -> Row.lng(r, "id")).toList();
        Map<String, List<com.petvaccine.vaccineservice.entity.FileMetadata>> fileMap =
                certFileService.groupByBusiness(certFileService.listByBusiness("VACCINATION", ids));
        return rows.stream().map(r -> {
            List<FileView> files = fileMap
                    .getOrDefault("VACCINATION:" + Row.lng(r, "id"), List.of())
                    .stream().map(this::toFileView).toList();
            return new VaccinationView(Row.lng(r, "id"), Row.lng(r, "petId"), Row.str(r, "petName"),
                    Row.str(r, "species"), Row.lng(r, "vaccineId"), Row.str(r, "vaccineName"),
                    Row.lng(r, "batchId"), Row.str(r, "batchNo"), Row.str(r, "manufacturer"),
                    Row.lng(r, "veterinarianId"), Row.str(r, "veterinarianName"),
                    Row.str(r, "vaccinationTime"), Row.str(r, "nextDueDate"),
                    normalizeStatus(Row.str(r, "status")), Row.str(r, "remark"), files);
        }).toList();
    }

    public static String normalizeStatus(String status) {
        if (status == null) {
            return "正常";
        }
        return switch (status) {
            case "NORMAL" -> "正常";
            case "ABNORMAL" -> "异常";
            case "OVERDUE" -> "已逾期";
            default -> status;
        };
    }

    @Override
    public FileView toFileView(com.petvaccine.vaccineservice.entity.FileMetadata f) {
        return new FileView(f.getId(), f.getOriginalName(), f.getContentType(), f.getFileSize(),
                f.getBusinessType(), f.getBusinessId(), f.getEncryptionAlgorithm(),
                f.getCreatedAt() == null ? null : f.getCreatedAt().toLocalDate().toString(),
                "/api/vaccine/files/" + f.getId() + "/view");
    }
}
