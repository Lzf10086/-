package com.petvaccine.petservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class Dtos {

    public record PetRequest(
            @NotNull(message = "必填") Long ownerId,
            @NotBlank(message = "不能为空") String name,
            @NotBlank(message = "不能为空") String species,
            String breed,
            String sex,
            String birthday,
            String healthStatus,
            String profile) {
    }

    public record PetView(Long id, Long ownerId, String ownerName, String ownerPhoneMasked,
                          String name, String species, String breed, String sex,
                          String birthday, String age, String healthStatus, String profile) {
    }
}
