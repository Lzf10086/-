package com.petvaccine.vaccineservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.BizException;
import com.petvaccine.vaccineservice.dto.Dtos.BatchRequest;
import com.petvaccine.vaccineservice.dto.Dtos.BatchView;
import com.petvaccine.vaccineservice.dto.Dtos.CirculationRequest;
import com.petvaccine.vaccineservice.dto.Dtos.CirculationView;
import com.petvaccine.vaccineservice.dto.Dtos.VaccineRequest;
import com.petvaccine.vaccineservice.dto.Dtos.VaccineView;
import com.petvaccine.vaccineservice.entity.CirculationRecord;
import com.petvaccine.vaccineservice.entity.Vaccine;
import com.petvaccine.vaccineservice.entity.VaccineBatch;
import com.petvaccine.vaccineservice.mapper.CirculationRecordMapper;
import com.petvaccine.vaccineservice.mapper.VaccineBatchMapper;
import com.petvaccine.vaccineservice.mapper.VaccineMapper;
import com.petvaccine.vaccineservice.service.AuditService;
import com.petvaccine.vaccineservice.service.VaccineCatalogService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class VaccineCatalogServiceImpl implements VaccineCatalogService {

    private final VaccineMapper vaccineMapper;
    private final VaccineBatchMapper batchMapper;
    private final CirculationRecordMapper circulationMapper;
    private final AuditService auditService;

    public VaccineCatalogServiceImpl(VaccineMapper vaccineMapper, VaccineBatchMapper batchMapper,
                                 CirculationRecordMapper circulationMapper, AuditService auditService) {
        this.vaccineMapper = vaccineMapper;
        this.batchMapper = batchMapper;
        this.circulationMapper = circulationMapper;
        this.auditService = auditService;
    }

    // ---------- 疫苗基础信息 ----------

    @Override
    public ApiResponse<Page<VaccineView>> pageVaccines(String keyword, long pageNo, long pageSize) {
        LambdaQueryWrapper<Vaccine> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(Vaccine::getVaccineName, keyword).or().like(Vaccine::getManufacturer, keyword));
        }
        qw.orderByAsc(Vaccine::getId);
        Page<Vaccine> page = vaccineMapper.selectPage(new Page<>(pageNo, pageSize), qw);
        Map<Long, Long> batchCounts = batchCounts();
        Page<VaccineView> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream()
                .map(v -> toVaccineView(v, batchCounts.getOrDefault(v.getId(), 0L))).toList());
        return ApiResponse.ok(result);
    }

    @Override
    public List<VaccineView> listAllVaccines() {
        Map<Long, Long> batchCounts = batchCounts();
        return vaccineMapper.selectList(new LambdaQueryWrapper<Vaccine>().eq(Vaccine::getStatus, 1))
                .stream().map(v -> toVaccineView(v, batchCounts.getOrDefault(v.getId(), 0L))).toList();
    }

    @Override
    public VaccineView createVaccine(VaccineRequest req, Long operatorId) {
        if (req.vaccineCode() != null && !req.vaccineCode().isBlank()
                && vaccineMapper.selectCount(new LambdaQueryWrapper<Vaccine>()
                .eq(Vaccine::getVaccineCode, req.vaccineCode())) > 0) {
            throw new BizException("疫苗编码已存在");
        }
        Vaccine v = new Vaccine();
        apply(v, req);
        v.setStatus(req.status() == null ? 1 : req.status());
        vaccineMapper.insert(v);
        auditService.record(operatorId, null, "CREATE_VACCINE", "VACCINE", v.getId(), "SUCCESS", v.getVaccineName());
        return toVaccineView(v, 0L);
    }

    @Override
    public VaccineView updateVaccine(Long id, VaccineRequest req, Long operatorId) {
        Vaccine v = vaccineMapper.selectById(id);
        if (v == null) {
            throw new BizException("疫苗不存在");
        }
        apply(v, req);
        if (req.status() != null) {
            v.setStatus(req.status());
        }
        vaccineMapper.updateById(v);
        auditService.record(operatorId, null, "UPDATE_VACCINE", "VACCINE", id, "SUCCESS", v.getVaccineName());
        return toVaccineView(v, batchCounts().getOrDefault(id, 0L));
    }

    private void apply(Vaccine v, VaccineRequest req) {
        v.setVaccineCode(req.vaccineCode() == null || req.vaccineCode().isBlank() ? null : req.vaccineCode());
        v.setVaccineName(req.vaccineName());
        v.setVaccineType(req.vaccineType());
        v.setTargetSpecies(req.targetSpecies());
        v.setIntervalDays(req.intervalDays());
        v.setManufacturer(req.manufacturer());
        v.setDescription(req.description());
    }

    private VaccineView toVaccineView(Vaccine v, Long batchCount) {
        return new VaccineView(v.getId(), v.getVaccineCode(), v.getVaccineName(), v.getVaccineType(),
                v.getTargetSpecies(), v.getIntervalDays(), v.getManufacturer(), v.getDescription(),
                v.getStatus(), batchCount);
    }

    private Map<Long, Long> batchCounts() {
        return batchMapper.selectList(new LambdaQueryWrapper<>()).stream()
                .collect(Collectors.groupingBy(VaccineBatch::getVaccineId, Collectors.counting()));
    }

    // ---------- 批次 ----------

    @Override
    public ApiResponse<Page<BatchView>> pageBatches(String keyword, long pageNo, long pageSize) {
        LambdaQueryWrapper<VaccineBatch> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(VaccineBatch::getBatchNo, keyword).or().like(VaccineBatch::getManufacturer, keyword));
        }
        qw.orderByDesc(VaccineBatch::getId);
        Page<VaccineBatch> page = batchMapper.selectPage(new Page<>(pageNo, pageSize), qw);
        Map<Long, String> names = vaccineMapper.selectList(new LambdaQueryWrapper<>()).stream()
                .collect(Collectors.toMap(Vaccine::getId, Vaccine::getVaccineName, (a, b) -> a));
        Page<BatchView> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream()
                .map(b -> toBatchView(b, names.get(b.getVaccineId()))).toList());
        return ApiResponse.ok(result);
    }

    @Override
    public List<BatchView> listActiveBatches() {
        Map<Long, String> names = vaccineMapper.selectList(new LambdaQueryWrapper<>()).stream()
                .collect(Collectors.toMap(Vaccine::getId, Vaccine::getVaccineName, (a, b) -> a));
        return batchMapper.selectList(new LambdaQueryWrapper<VaccineBatch>().gt(VaccineBatch::getQuantity, 0))
                .stream().map(b -> toBatchView(b, names.get(b.getVaccineId()))).toList();
    }

    @Override
    public BatchView createBatch(BatchRequest req, Long operatorId) {
        Vaccine vaccine = vaccineMapper.selectById(req.vaccineId());
        if (vaccine == null) {
            throw new BizException("关联疫苗不存在");
        }
        if (batchMapper.selectCount(new LambdaQueryWrapper<VaccineBatch>()
                .eq(VaccineBatch::getBatchNo, req.batchNo())) > 0) {
            throw new BizException("批次编号已存在");
        }
        VaccineBatch b = new VaccineBatch();
        b.setVaccineId(req.vaccineId());
        b.setBatchNo(req.batchNo());
        b.setManufacturer(req.manufacturer());
        b.setProductionDate(parseDate(req.productionDate(), "生产日期"));
        b.setExpiryDate(parseDate(req.expiryDate(), "有效期"));
        b.setStorageRequirement(req.storageRequirement());
        b.setQuantity(req.quantity() == null ? 0 : req.quantity());
        batchMapper.insert(b);
        auditService.record(operatorId, null, "CREATE_BATCH", "VACCINE_BATCH", b.getId(), "SUCCESS", b.getBatchNo());
        return toBatchView(b, vaccine.getVaccineName());
    }

    @Override
    public BatchView updateBatch(Long id, BatchRequest req, Long operatorId) {
        VaccineBatch b = batchMapper.selectById(id);
        if (b == null) {
            throw new BizException("批次不存在");
        }
        if (req.vaccineId() != null) {
            b.setVaccineId(req.vaccineId());
        }
        if (req.manufacturer() != null && !req.manufacturer().isBlank()) {
            b.setManufacturer(req.manufacturer());
        }
        b.setProductionDate(req.productionDate() == null || req.productionDate().isBlank()
                ? b.getProductionDate() : parseDate(req.productionDate(), "生产日期"));
        b.setExpiryDate(req.expiryDate() == null || req.expiryDate().isBlank()
                ? b.getExpiryDate() : parseDate(req.expiryDate(), "有效期"));
        if (req.storageRequirement() != null) {
            b.setStorageRequirement(req.storageRequirement());
        }
        if (req.quantity() != null) {
            b.setQuantity(req.quantity());
        }
        batchMapper.updateById(b);
        auditService.record(operatorId, null, "UPDATE_BATCH", "VACCINE_BATCH", id, "SUCCESS", b.getBatchNo());
        Vaccine v = vaccineMapper.selectById(b.getVaccineId());
        return toBatchView(b, v == null ? null : v.getVaccineName());
    }

    private BatchView toBatchView(VaccineBatch b, String vaccineName) {
        String status = b.getExpiryDate() != null && b.getExpiryDate().isBefore(LocalDate.now())
                ? "已过期" : (b.getQuantity() != null && b.getQuantity() <= 0 ? "已用完" : "可用");
        return new BatchView(b.getId(), b.getVaccineId(), vaccineName, b.getBatchNo(), b.getManufacturer(),
                b.getProductionDate() == null ? null : b.getProductionDate().toString(),
                b.getExpiryDate() == null ? null : b.getExpiryDate().toString(),
                b.getStorageRequirement(), b.getQuantity(), status);
    }

    // ---------- 流通 ----------

    @Override
    public ApiResponse<Page<CirculationView>> pageCirculation(String keyword, long pageNo, long pageSize) {
        LambdaQueryWrapper<CirculationRecord> qw = new LambdaQueryWrapper<>();
        qw.orderByDesc(CirculationRecord::getCirculationTime);
        Page<CirculationRecord> page = circulationMapper.selectPage(new Page<>(pageNo, pageSize), qw);
        Map<Long, VaccineBatch> batches = batchMapper.selectList(new LambdaQueryWrapper<>()).stream()
                .collect(Collectors.toMap(VaccineBatch::getId, Function.identity(), (a, b) -> a));
        Map<Long, String> names = vaccineMapper.selectList(new LambdaQueryWrapper<>()).stream()
                .collect(Collectors.toMap(Vaccine::getId, Vaccine::getVaccineName, (a, b) -> a));
        List<CirculationView> rows = page.getRecords().stream().map(c -> {
            VaccineBatch b = batches.get(c.getBatchId());
            return new CirculationView(c.getId(), c.getBatchId(),
                    b == null ? null : b.getBatchNo(),
                    b == null ? null : names.get(b.getVaccineId()),
                    c.getFromEntity(), c.getToEntity(),
                    c.getCirculationTime() == null ? null : c.getCirculationTime().toLocalDate().toString(),
                    c.getLocation(), c.getRemark());
        }).filter(v -> keyword == null || keyword.isBlank()
                || String.valueOf(v.batchNo()).contains(keyword)
                || String.valueOf(v.vaccineName()).contains(keyword)
                || String.valueOf(v.fromEntity()).contains(keyword)
                || String.valueOf(v.toEntity()).contains(keyword)).toList();
        Page<CirculationView> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(rows);
        return ApiResponse.ok(result);
    }

    @Override
    public CirculationView createCirculation(CirculationRequest req, Long operatorId) {
        VaccineBatch batch = batchMapper.selectById(req.batchId());
        if (batch == null) {
            throw new BizException("批次不存在");
        }
        CirculationRecord c = new CirculationRecord();
        c.setBatchId(req.batchId());
        c.setFromEntity(req.fromEntity());
        c.setToEntity(req.toEntity());
        c.setCirculationTime(parseDateTime(req.circulationTime(), "流转时间"));
        c.setLocation(req.location());
        c.setRemark(req.remark());
        circulationMapper.insert(c);
        auditService.record(operatorId, null, "CREATE_CIRCULATION", "CIRCULATION", c.getId(), "SUCCESS", batch.getBatchNo());
        Vaccine v = vaccineMapper.selectById(batch.getVaccineId());
        return new CirculationView(c.getId(), c.getBatchId(), batch.getBatchNo(),
                v == null ? null : v.getVaccineName(), c.getFromEntity(), c.getToEntity(),
                c.getCirculationTime() == null ? null : c.getCirculationTime().toLocalDate().toString(),
                c.getLocation(), c.getRemark());
    }

    static LocalDate parseDate(String value, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.length() > 10 ? value.substring(0, 10) : value);
        } catch (DateTimeParseException e) {
            throw new BizException(label + "格式应为 yyyy-MM-dd");
        }
    }

    static LocalDateTime parseDateTime(String value, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            if (value.length() <= 10) {
                return LocalDate.parse(value).atStartOfDay();
            }
            String normalized = value.replace(' ', 'T');
            if (normalized.length() == 16) {
                normalized = normalized + ":00";
            }
            return LocalDateTime.parse(normalized);
        } catch (DateTimeParseException e) {
            throw new BizException(label + "格式应为 yyyy-MM-dd HH:mm");
        }
    }
}
