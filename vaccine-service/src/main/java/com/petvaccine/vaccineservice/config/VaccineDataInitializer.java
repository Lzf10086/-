package com.petvaccine.vaccineservice.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.petvaccine.vaccineservice.entity.CirculationRecord;
import com.petvaccine.vaccineservice.entity.Vaccine;
import com.petvaccine.vaccineservice.entity.VaccineBatch;
import com.petvaccine.vaccineservice.mapper.CirculationRecordMapper;
import com.petvaccine.vaccineservice.mapper.VaccineBatchMapper;
import com.petvaccine.vaccineservice.mapper.VaccineMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 预置标准化疫苗、批次与流通记录（仅疫苗/批次/流通，接种记录由业务产生）。
 */
@Component
public class VaccineDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(VaccineDataInitializer.class);

    private final VaccineMapper vaccineMapper;
    private final VaccineBatchMapper batchMapper;
    private final CirculationRecordMapper circulationMapper;

    public VaccineDataInitializer(VaccineMapper vaccineMapper, VaccineBatchMapper batchMapper,
                                  CirculationRecordMapper circulationMapper) {
        this.vaccineMapper = vaccineMapper;
        this.batchMapper = batchMapper;
        this.circulationMapper = circulationMapper;
    }

    @Override
    public void run(String... args) {
        if (vaccineMapper.selectCount(new LambdaQueryWrapper<>()) > 0) {
            return;
        }
        vaccineMapper.insert(vaccine("V-DQ-001", "犬四联疫苗", "核心疫苗", "犬", 21, "中牧生物制药有限公司"));
        vaccineMapper.insert(vaccine("V-MS-002", "猫三联疫苗", "核心疫苗", "猫", 21, "硕腾动物保健有限公司"));
        vaccineMapper.insert(vaccine("V-KQ-003", "狂犬病疫苗", "必需疫苗", "犬/猫", 365, "中国兽药监察所生物制药厂"));
        vaccineMapper.insert(vaccine("V-GFL-004", "犬钩端螺旋体疫苗", "非核心疫苗", "犬", 180, "勃林格动物保健品公司"));

        Long dq = vaccineMapper.selectOne(new LambdaQueryWrapper<Vaccine>().eq(Vaccine::getVaccineCode, "V-DQ-001")).getId();
        Long ms = vaccineMapper.selectOne(new LambdaQueryWrapper<Vaccine>().eq(Vaccine::getVaccineCode, "V-MS-002")).getId();
        Long kq = vaccineMapper.selectOne(new LambdaQueryWrapper<Vaccine>().eq(Vaccine::getVaccineCode, "V-KQ-003")).getId();

        batchMapper.insert(batch(dq, "DQ20261008A", "中牧生物制药有限公司", "2026-10-08", "2027-10-07", "2-8℃冷藏", 120));
        batchMapper.insert(batch(ms, "MS20260916B", "硕腾动物保健有限公司", "2026-09-16", "2027-09-15", "2-8℃冷藏", 80));
        batchMapper.insert(batch(kq, "KQ20260820C", "中国兽药监察所生物制药厂", "2026-08-20", "2027-08-19", "2-8℃冷藏避光", 200));
        batchMapper.insert(batch(dq, "DQ20250710D", "中牧生物制药有限公司", "2025-07-10", "2026-07-09", "2-8℃冷藏", 0));

        Long b1 = batchId("DQ20261008A");
        Long b2 = batchId("MS20260916B");
        circulationMapper.insert(circulation(b1, "中牧生物制药有限公司（出厂）", "广西壮族自治区兽药批发中心", "2026-10-12", "广西南宁"));
        circulationMapper.insert(circulation(b1, "广西壮族自治区兽药批发中心", "桂林宠物医院", "2026-10-15", "广西桂林"));
        circulationMapper.insert(circulation(b2, "硕腾动物保健有限公司（出厂）", "区域冷链配送站", "2026-09-25", "广西南宁"));
        circulationMapper.insert(circulation(b2, "区域冷链配送站", "爱宠动物诊所", "2026-10-02", "广西桂林"));
        log.info("预置疫苗4种、批次4个、流通记录4条");
    }

    private Long batchId(String no) {
        return batchMapper.selectOne(new LambdaQueryWrapper<VaccineBatch>().eq(VaccineBatch::getBatchNo, no)).getId();
    }

    private static Vaccine vaccine(String code, String name, String type, String species, int interval, String maker) {
        Vaccine v = new Vaccine();
        v.setVaccineCode(code);
        v.setVaccineName(name);
        v.setVaccineType(type);
        v.setTargetSpecies(species);
        v.setIntervalDays(interval);
        v.setManufacturer(maker);
        v.setDescription("标准免疫程序参考 WSAVA 指南及 GB/T 43825-2024");
        v.setStatus(1);
        return v;
    }

    private static VaccineBatch batch(Long vaccineId, String no, String maker, String prod, String exp,
                                      String storage, int qty) {
        VaccineBatch b = new VaccineBatch();
        b.setVaccineId(vaccineId);
        b.setBatchNo(no);
        b.setManufacturer(maker);
        b.setProductionDate(LocalDate.parse(prod));
        b.setExpiryDate(LocalDate.parse(exp));
        b.setStorageRequirement(storage);
        b.setQuantity(qty);
        return b;
    }

    private static CirculationRecord circulation(Long batchId, String from, String to, String date, String location) {
        CirculationRecord c = new CirculationRecord();
        c.setBatchId(batchId);
        c.setFromEntity(from);
        c.setToEntity(to);
        c.setCirculationTime(LocalDate.parse(date).atTime(10, 0));
        c.setLocation(location);
        c.setRemark("全程冷链运输，温度记录合格");
        return c;
    }
}
