package com.petvaccine.vaccineservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public class Dtos {

    public record VaccineRequest(
            String vaccineCode,
            @NotBlank(message = "不能为空") String vaccineName,
            String vaccineType,
            String targetSpecies,
            Integer intervalDays,
            @NotBlank(message = "不能为空") String manufacturer,
            String description,
            Integer status) {
    }

    public record VaccineView(Long id, String vaccineCode, String vaccineName, String vaccineType,
                              String targetSpecies, Integer intervalDays, String manufacturer,
                              String description, Integer status, Long batchCount) {
    }

    public record BatchRequest(
            @NotNull(message = "必填") Long vaccineId,
            @NotBlank(message = "不能为空") @Size(max = 80) String batchNo,
            @NotBlank(message = "不能为空") String manufacturer,
            String productionDate,
            String expiryDate,
            String storageRequirement,
            @PositiveOrZero(message = "不能为负") Integer quantity) {
    }

    public record BatchView(Long id, Long vaccineId, String vaccineName, String batchNo, String manufacturer,
                            String productionDate, String expiryDate, String storageRequirement,
                            Integer quantity, String status) {
    }

    public record CirculationRequest(
            @NotNull(message = "必填") Long batchId,
            @NotBlank(message = "不能为空") String fromEntity,
            @NotBlank(message = "不能为空") String toEntity,
            String circulationTime,
            String location,
            String remark) {
    }

    public record CirculationView(Long id, Long batchId, String batchNo, String vaccineName,
                                  String fromEntity, String toEntity, String circulationTime,
                                  String location, String remark) {
    }

    public record VaccinationRequest(
            @NotNull(message = "必填") Long petId,
            @NotNull(message = "必填") Long batchId,
            @NotBlank(message = "不能为空") String vaccinationTime,
            String nextDueDate,
            Long veterinarianId,
            String remark) {
    }

    public record VaccinationView(Long id, Long petId, String petName, String species,
                                  Long vaccineId, String vaccineName, Long batchId, String batchNo,
                                  String manufacturer, Long veterinarianId, String veterinarianName,
                                  String vaccinationTime, String nextDueDate, String status, String remark,
                                  List<FileView> files) {
    }

    public record FileView(Long id, String originalName, String contentType, Long fileSize,
                           String businessType, Long businessId, String encryptionAlgorithm,
                           String createdAt, String viewUrl) {
    }

    public record AbnormalRequest(
            @NotNull(message = "必填") Long vaccinationRecordId,
            @NotBlank(message = "不能为空") String abnormalType,
            String description) {
    }

    public record AbnormalHandleRequest(
            @NotBlank(message = "不能为空") String handlingStatus,
            String handleRemark) {
    }

    public record AbnormalView(Long id, Long vaccinationRecordId, String petName, String vaccineName,
                               String batchNo, String abnormalType, String description,
                               String createdAt, Long handlerId, String handlerName,
                               String handledAt, String handleRemark, String handlingStatus) {
    }

    public record TraceResult(String batchNo, String vaccineName, String vaccineCode, String manufacturer,
                              String productionDate, String expiryDate, String storageRequirement,
                              List<CirculationView> circulationChain, List<VaccinationView> vaccinatedPets,
                              List<AbnormalView> abnormalEvents, boolean externalData) {
    }
}
