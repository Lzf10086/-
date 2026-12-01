package com.petvaccine.vaccineservice.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.petvaccine.vaccineservice.entity.AbnormalRecord;
import com.petvaccine.vaccineservice.entity.VaccinationRecord;
import com.petvaccine.vaccineservice.entity.VaccineBatch;
import com.petvaccine.vaccineservice.mapper.AbnormalRecordMapper;
import com.petvaccine.vaccineservice.mapper.VaccinationRecordMapper;
import com.petvaccine.vaccineservice.mapper.VaccineBatchMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 演示接种与异常记录：保证首次部署即可完整演示“登记→提醒→溯源→异常处理”业务闭环。
 * 到期日期相对当天生成，使每日扫描始终能命中待提醒与已逾期数据。
 */
@Component
public class DemoVaccinationInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoVaccinationInitializer.class);
    /** 预置兽医“李医生”的用户编号 */
    private static final Long VET_ID = 2L;

    private final VaccinationRecordMapper recordMapper;
    private final AbnormalRecordMapper abnormalMapper;
    private final VaccineBatchMapper batchMapper;

    public DemoVaccinationInitializer(VaccinationRecordMapper recordMapper,
                                      AbnormalRecordMapper abnormalMapper,
                                      VaccineBatchMapper batchMapper) {
        this.recordMapper = recordMapper;
        this.abnormalMapper = abnormalMapper;
        this.batchMapper = batchMapper;
    }

    @Override
    public void run(String... args) {
        if (recordMapper.selectCount(new LambdaQueryWrapper<>()) > 0) {
            return;
        }
        Long dq = batchId("DQ20261008A");
        Long ms = batchId("MS20260916B");
        Long kq = batchId("KQ20260820C");
        LocalDate today = LocalDate.now();

        record(1L, dq, dq, 21, today.minusDays(300).atTime(9, 30), today.plusDays(1));
        record(2L, kq, kq, 365, today.minusDays(50).atTime(15, 0), today.minusDays(5));
        record(3L, ms, ms, 21, today.minusDays(10).atTime(11, 20), today.plusDays(11));
        Long abnormalTarget = record(4L, dq, dq, 180, today.minusDays(90).atTime(10, 0), today.plusDays(90));

        if (abnormalTarget != null) {
            AbnormalRecord ab = new AbnormalRecord();
            ab.setVaccinationRecordId(abnormalTarget);
            ab.setAbnormalType("接种部位红肿");
            ab.setDescription("接种后局部出现轻微红肿，需登记随访处理情况。");
            ab.setHandlingStatus("PENDING");
            ab.setCreatedAt(LocalDateTime.now());
            abnormalMapper.insert(ab);
            recordMapper.updateById(status(abnormalTarget, "ABNORMAL"));
        }
        log.info("预置演示接种记录4条（含1条次日到期、1条已逾期）与异常记录1条");
    }

    private Long record(Long petId, Long vaccineId, Long batchId, int intervalDays,
                        LocalDateTime time, LocalDate nextDue) {
        VaccinationRecord r = new VaccinationRecord();
        r.setPetId(petId);
        r.setVaccineId(vaccineId);
        r.setBatchId(batchId);
        r.setVeterinarianId(VET_ID);
        r.setVaccinationTime(time);
        r.setNextDueDate(nextDue);
        r.setManufacturer(batchMapper.selectById(batchId).getManufacturer());
        r.setStatus("NORMAL");
        r.setRemark("系统预置演示接种记录");
        recordMapper.insert(r);
        return r.getId();
    }

    private VaccinationRecord status(Long id, String status) {
        VaccinationRecord r = new VaccinationRecord();
        r.setId(id);
        r.setStatus(status);
        return r;
    }

    private Long batchId(String no) {
        return batchMapper.selectOne(new LambdaQueryWrapper<VaccineBatch>()
                .eq(VaccineBatch::getBatchNo, no)).getId();
    }
}
