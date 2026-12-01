package com.petvaccine.vaccineservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("circulation_record")
public class CirculationRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long batchId;
    private String fromEntity;
    private String toEntity;
    private LocalDateTime circulationTime;
    private String location;
    private String remark;

    public Long getBatchId() { return batchId; }
    public void setBatchId(Long batchId) { this.batchId = batchId; }
    public String getFromEntity() { return fromEntity; }
    public void setFromEntity(String fromEntity) { this.fromEntity = fromEntity; }
    public String getToEntity() { return toEntity; }
    public void setToEntity(String toEntity) { this.toEntity = toEntity; }
    public LocalDateTime getCirculationTime() { return circulationTime; }
    public void setCirculationTime(LocalDateTime circulationTime) { this.circulationTime = circulationTime; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
}
