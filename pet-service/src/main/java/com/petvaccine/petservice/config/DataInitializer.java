package com.petvaccine.petservice.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.petvaccine.common.CryptoUtil;
import com.petvaccine.petservice.entity.Pet;
import com.petvaccine.petservice.mapper.PetMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/**
 * 预置演示宠物档案，宠物敏感档案以 AES-256-GCM 密文入库。
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final PetMapper petMapper;
    private final CryptoUtil cryptoUtil;

    public DataInitializer(PetMapper petMapper, CryptoUtil cryptoUtil) {
        this.petMapper = petMapper;
        this.cryptoUtil = cryptoUtil;
    }

    @Override
    public void run(String... args) {
        if (petMapper.selectCount(new LambdaQueryWrapper<>()) > 0) {
            return;
        }
        List<Object[]> samples = List.of(
                new Object[]{"owner_lin", "奶糖", "犬", "柯基", "雌", "2024-05-01", "健康", "对青霉素过敏，性格温顺，定期驱虫。"},
                new Object[]{"owner_chen", "团子", "猫", "英短", "雄", "2025-03-15", "健康", "室内饲养，轻微挑食。"},
                new Object[]{"owner_wang", "布丁", "犬", "比熊", "雄", "2023-08-20", "待复查", "曾患皮肤病，需复查。"},
                new Object[]{"owner_zhao", "雪球", "猫", "布偶", "雌", "2026-04-10", "健康", "幼猫，免疫程序进行中。"}
        );
        for (Object[] s : samples) {
            Long ownerId = petMapper.findUserIdByUsername((String) s[0]);
            if (ownerId == null) {
                log.warn("用户服务尚未初始化账号 {}，跳过宠物预置", s[0]);
                return;
            }
            Pet pet = new Pet();
            pet.setOwnerId(ownerId);
            pet.setName((String) s[1]);
            pet.setSpecies((String) s[2]);
            pet.setBreed((String) s[3]);
            pet.setSex((String) s[4]);
            pet.setBirthday(LocalDate.parse((String) s[5]));
            pet.setHealthStatus((String) s[6]);
            pet.setProfileDataEncrypted(cryptoUtil.encrypt(((String) s[7]).getBytes(StandardCharsets.UTF_8)));
            petMapper.insert(pet);
        }
        log.info("预置宠物档案 {} 条", samples.size());
    }
}
