package com.petvaccine.reminderservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("reminder_task_run")
public class ReminderTaskRun {

    @TableId(type = IdType.AUTO)
    private Long id;
    private LocalDateTime runTime;
    private Integer scanned;
    private Integer created;
    private Integer skipped;
    private Integer overdue;
    private String triggerType;
    private String result;
    private String errorMsg;
    private Long costMs;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getRunTime() { return runTime; }
    public void setRunTime(LocalDateTime runTime) { this.runTime = runTime; }
    public Integer getScanned() { return scanned; }
    public void setScanned(Integer scanned) { this.scanned = scanned; }
    public Integer getCreated() { return created; }
    public void setCreated(Integer created) { this.created = created; }
    public Integer getSkipped() { return skipped; }
    public void setSkipped(Integer skipped) { this.skipped = skipped; }
    public Integer getOverdue() { return overdue; }
    public void setOverdue(Integer overdue) { this.overdue = overdue; }
    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public Long getCostMs() { return costMs; }
    public void setCostMs(Long costMs) { this.costMs = costMs; }
}
