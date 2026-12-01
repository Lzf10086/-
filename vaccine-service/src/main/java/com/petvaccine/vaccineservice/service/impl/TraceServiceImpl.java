package com.petvaccine.vaccineservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.petvaccine.common.BizException;
import com.petvaccine.vaccineservice.dto.Dtos.CirculationView;
import com.petvaccine.vaccineservice.dto.Dtos.TraceResult;
import com.petvaccine.vaccineservice.dto.Dtos.VaccinationView;
import com.petvaccine.vaccineservice.entity.CirculationRecord;
import com.petvaccine.vaccineservice.entity.Vaccine;
import com.petvaccine.vaccineservice.entity.VaccineBatch;
import com.petvaccine.vaccineservice.mapper.CirculationRecordMapper;
import com.petvaccine.vaccineservice.mapper.VaccinationRecordMapper;
import com.petvaccine.vaccineservice.mapper.VaccineBatchMapper;
import com.petvaccine.vaccineservice.mapper.VaccineMapper;
import com.petvaccine.vaccineservice.service.AbnormalService;
import com.petvaccine.vaccineservice.service.TraceService;
import com.petvaccine.vaccineservice.service.VaccinationService;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class TraceServiceImpl implements TraceService {

    private final VaccineBatchMapper batchMapper;
    private final VaccineMapper vaccineMapper;
    private final CirculationRecordMapper circulationMapper;
    private final VaccinationRecordMapper recordMapper;
    private final AbnormalService abnormalService;
    private final VaccinationService vaccinationService;

    public TraceServiceImpl(VaccineBatchMapper batchMapper, VaccineMapper vaccineMapper,
                        CirculationRecordMapper circulationMapper, VaccinationRecordMapper recordMapper,
                        AbnormalService abnormalService, VaccinationService vaccinationService) {
        this.batchMapper = batchMapper;
        this.vaccineMapper = vaccineMapper;
        this.circulationMapper = circulationMapper;
        this.recordMapper = recordMapper;
        this.abnormalService = abnormalService;
        this.vaccinationService = vaccinationService;
    }

    @Override
    public TraceResult trace(String batchNo) {
        VaccineBatch batch = batchMapper.selectOne(
                new LambdaQueryWrapper<VaccineBatch>().eq(VaccineBatch::getBatchNo, batchNo));
        if (batch == null) {
            throw new BizException("未找到该疫苗批次");
        }
        Vaccine vaccine = vaccineMapper.selectById(batch.getVaccineId());
        List<CirculationRecord> circulations = circulationMapper.selectList(
                new LambdaQueryWrapper<CirculationRecord>()
                        .eq(CirculationRecord::getBatchId, batch.getId())
                        .orderByAsc(CirculationRecord::getCirculationTime));
        List<CirculationView> chain = circulations.stream()
                .map(c -> new CirculationView(c.getId(), c.getBatchId(), batch.getBatchNo(),
                        vaccine == null ? null : vaccine.getVaccineName(),
                        c.getFromEntity(), c.getToEntity(),
                        c.getCirculationTime() == null ? null : c.getCirculationTime().toLocalDate().toString(),
                        c.getLocation(), c.getRemark()))
                .toList();
        List<Map<String, Object>> rows = recordMapper.selectByBatch(batch.getId());
        List<VaccinationView> vaccinated = vaccinationService.decoratePublic(rows);
        return new TraceResult(batch.getBatchNo(),
                vaccine == null ? null : vaccine.getVaccineName(),
                vaccine == null ? null : vaccine.getVaccineCode(),
                batch.getManufacturer(),
                batch.getProductionDate() == null ? null : batch.getProductionDate().toString(),
                batch.getExpiryDate() == null ? null : batch.getExpiryDate().toString(),
                batch.getStorageRequirement(),
                chain, vaccinated, abnormalService.listByBatch(batch.getId()), false);
    }
}
