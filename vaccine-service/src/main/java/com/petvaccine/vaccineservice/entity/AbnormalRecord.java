package com.petvaccine.vaccineservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("abnormal_record")
public class AbnormalRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long vaccinationRecordId;
    private String abnormalType;
    private String description;
    private String handlingStatus;
    private Long handlerId;
    private LocalDateTime handledAt;
    private String handleRemark;
    private LocalDateTime createdAt;

    public Long getVaccinationRecordId() { return vaccinationRecordId; }
    public void setVaccinationRecordId(Long vaccinationRecordId) { this.vaccinationRecordId = vaccinationRecordId; }
    public String getAbnormalType() { return abnormalType; }
    public void setAbnormalType(String abnormalType) { this.abnormalType = abnormalType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getHandlingStatus() { return handlingStatus; }
    public void setHandlingStatus(String handlingStatus) { this.handlingStatus = handlingStatus; }
    public Long getHandlerId() { return handlerId; }
    public void setHandlerId(Long handlerId) { this.handlerId = handlerId; }
    public LocalDateTime getHandledAt() { return handledAt; }
    public void setHandledAt(LocalDateTime handledAt) { this.handledAt = handledAt; }
    public String getHandleRemark() { return handleRemark; }
    public void setHandleRemark(String handleRemark) { this.handleRemark = handleRemark; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
}
