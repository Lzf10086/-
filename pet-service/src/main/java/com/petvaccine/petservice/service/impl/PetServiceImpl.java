package com.petvaccine.petservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.common.BizException;
import com.petvaccine.common.CryptoUtil;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.petservice.dto.Dtos.PetRequest;
import com.petvaccine.petservice.dto.Dtos.PetView;
import com.petvaccine.petservice.entity.Pet;
import com.petvaccine.petservice.feign.UserClient.OwnerInfo;
import com.petvaccine.petservice.feign.UserClient;
import com.petvaccine.petservice.mapper.PetMapper;
import com.petvaccine.petservice.service.PetService;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class PetServiceImpl implements PetService {

    private final PetMapper petMapper;
    private final CryptoUtil cryptoUtil;
    private final UserClient userClient;

    public PetServiceImpl(PetMapper petMapper, CryptoUtil cryptoUtil, UserClient userClient) {
        this.petMapper = petMapper;
        this.cryptoUtil = cryptoUtil;
        this.userClient = userClient;
    }

    @Override
    public ApiResponse<Page<PetView>> page(String keyword, Long ownerId, UserPrincipal me, long pageNo, long pageSize) {
        LambdaQueryWrapper<Pet> qw = new LambdaQueryWrapper<>();
        if (me.isOwner()) {
            qw.eq(Pet::getOwnerId, me.id());
        } else if (ownerId != null) {
            qw.eq(Pet::getOwnerId, ownerId);
        }
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(Pet::getName, keyword).or().like(Pet::getBreed, keyword).or().like(Pet::getSpecies, keyword));
        }
        qw.orderByAsc(Pet::getId);
        Page<Pet> page = petMapper.selectPage(new Page<>(pageNo, pageSize), qw);
        Map<Long, OwnerInfo> owners = loadOwners(page.getRecords().stream().map(Pet::getOwnerId).distinct().toList());
        Page<PetView> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(p -> toView(p, owners.get(p.getOwnerId()))).toList());
        return ApiResponse.ok(result);
    }

    @Override
    public PetView get(Long id, UserPrincipal me) {
        Pet pet = require(id, me);
        return toView(pet, loadOwners(List.of(pet.getOwnerId())).get(pet.getOwnerId()));
    }

    @Override
    public PetView create(PetRequest req, UserPrincipal me) {
        Long ownerId = me.isOwner() ? me.id() : req.ownerId();
        if (ownerId == null) {
            throw new BizException("必须指定宠物主人");
        }
        Pet pet = new Pet();
        apply(pet, req, ownerId);
        petMapper.insert(pet);
        return toView(pet, loadOwners(List.of(ownerId)).get(ownerId));
    }

    @Override
    public PetView update(Long id, PetRequest req, UserPrincipal me) {
        Pet pet = require(id, me);
        apply(pet, req, me.isOwner() ? pet.getOwnerId() : (req.ownerId() != null ? req.ownerId() : pet.getOwnerId()));
        petMapper.updateById(pet);
        return toView(pet, loadOwners(List.of(pet.getOwnerId())).get(pet.getOwnerId()));
    }

    @Override
    public void delete(Long id, UserPrincipal me) {
        Pet pet = require(id, me);
        petMapper.deleteById(pet.getId());
    }

    @Override
    public Pet require(Long id, UserPrincipal me) {
        Pet pet = petMapper.selectById(id);
        if (pet == null) {
            throw new BizException("宠物不存在");
        }
        if (me.isOwner() && !pet.getOwnerId().equals(me.id())) {
            throw new BizException("无权访问他人宠物档案");
        }
        return pet;
    }

    @Override
    public Pet getInternal(Long id) {
        Pet pet = petMapper.selectById(id);
        if (pet == null) {
            throw new BizException("宠物不存在");
        }
        return pet;
    }

    private void apply(Pet pet, PetRequest req, Long ownerId) {
        pet.setOwnerId(ownerId);
        pet.setName(req.name());
        pet.setSpecies(req.species());
        pet.setBreed(req.breed());
        pet.setSex(req.sex());
        if (req.birthday() != null && !req.birthday().isBlank()) {
            try {
                pet.setBirthday(LocalDate.parse(req.birthday()));
            } catch (DateTimeParseException e) {
                throw new BizException("出生日期格式应为 yyyy-MM-dd");
            }
        }
        pet.setHealthStatus(req.healthStatus() == null || req.healthStatus().isBlank() ? "健康" : req.healthStatus());
        if (req.profile() != null && !req.profile().isBlank()) {
            pet.setProfileDataEncrypted(cryptoUtil.encrypt(req.profile().getBytes(StandardCharsets.UTF_8)));
        } else {
            pet.setProfileDataEncrypted(null);
        }
    }

    private Map<Long, OwnerInfo> loadOwners(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            ApiResponse<List<OwnerInfo>> resp = userClient.batchOwners(ids);
            if (resp != null && resp.isSuccess() && resp.getData() != null) {
                return resp.getData().stream().collect(Collectors.toMap(OwnerInfo::id, Function.identity(), (a, b) -> a));
            }
        } catch (Exception ignored) {
            // 用户服务不可用时降级为空信息，不阻塞档案列表
        }
        return new HashMap<>();
    }

    private PetView toView(Pet pet, OwnerInfo owner) {
        String profile = pet.getProfileDataEncrypted() == null || pet.getProfileDataEncrypted().length == 0
                ? null : new String(cryptoUtil.decrypt(pet.getProfileDataEncrypted()), StandardCharsets.UTF_8);
        String age = pet.getBirthday() == null ? null : formatAge(pet.getBirthday());
        return new PetView(pet.getId(), pet.getOwnerId(),
                owner == null ? null : owner.realName(),
                owner == null ? null : owner.phoneMasked(),
                pet.getName(), pet.getSpecies(), pet.getBreed(), pet.getSex(),
                pet.getBirthday() == null ? null : pet.getBirthday().toString(),
                age, pet.getHealthStatus(), profile);
    }

    public static String formatAge(LocalDate birthday) {
        Period p = Period.between(birthday, LocalDate.now());
        if (p.getYears() > 0) {
            return p.getYears() + "岁";
        }
        return Math.max(p.getMonths(), 1) + "个月";
    }
}
