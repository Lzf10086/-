package com.petvaccine.reminderservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.BizException;
import com.petvaccine.common.UserPrincipal;
import com.petvaccine.reminderservice.dto.Dtos.ReminderSummary;
import com.petvaccine.reminderservice.dto.Dtos.ReminderView;
import com.petvaccine.reminderservice.dto.Dtos.ScanResult;
import com.petvaccine.reminderservice.entity.Reminder;
import com.petvaccine.reminderservice.entity.ReminderRead;
import com.petvaccine.reminderservice.entity.ReminderTaskRun;
import com.petvaccine.reminderservice.mapper.ReminderMapper;
import com.petvaccine.reminderservice.mapper.ReminderReadMapper;
import com.petvaccine.reminderservice.mapper.ReminderTaskRunMapper;
import com.petvaccine.reminderservice.service.AuditService;
import com.petvaccine.reminderservice.service.ReminderService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderServiceImpl implements ReminderService {

    private static final DateTimeFormatter TIME_DISPLAY = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ReminderMapper reminderMapper;
    private final ReminderReadMapper reminderReadMapper;
    private final ReminderTaskRunMapper taskRunMapper;
    private final AuditService auditService;

    /** 提醒提前天数窗口：扫描未来 window 天内每天到期的档案 */
    @Value("${petvaccine.reminder.window-days:30}")
    private int windowDays;

    public ReminderServiceImpl(ReminderMapper reminderMapper,
                           ReminderReadMapper reminderReadMapper,
                           ReminderTaskRunMapper taskRunMapper,
                           AuditService auditService) {
        this.reminderMapper = reminderMapper;
        this.reminderReadMapper = reminderReadMapper;
        this.taskRunMapper = taskRunMapper;
        this.auditService = auditService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScanResult scan(String triggerType, Long operatorId) {
        long start = System.currentTimeMillis();
        int scanned = 0;
        int created = 0;
        int skipped = 0;
        try {
            for (int offset = -windowDays; offset <= windowDays; offset++) {
                List<Map<String, Object>> due = reminderMapper.findDueRecords(offset);
                scanned += due.size();
                for (Map<String, Object> row : due) {
                    Long recordId = asLong(row.get("record_id"));
                    LocalDate dueDate = asDate(row.get("next_due_date"));
                    String dedupKey = "rec:" + recordId + ":due:" + dueDate;
                    if (reminderMapper.countByDedupKey(dedupKey) > 0) {
                        skipped++;
                        continue;
                    }
                    Reminder r = new Reminder();
                    r.setPetId(asLong(row.get("pet_id")));
                    r.setVaccinationRecordId(recordId);
                    r.setOwnerId(asLong(row.get("owner_id")));
                    r.setDueDate(dueDate);
                    r.setRemindAt(LocalDateTime.now());
                    r.setStatus(dueDate.isBefore(LocalDate.now()) ? "OVERDUE" : "PENDING");
                    r.setDedupKey(dedupKey);
                    r.setCreatedAt(LocalDateTime.now());
                    reminderMapper.insert(r);
                    created++;
                }
            }
            int overdueReminders = reminderMapper.markOverdueReminders();
            int overdueRecords = reminderMapper.markOverdueRecords();

            saveTaskRun(triggerType, "SUCCESS", scanned, created, skipped, overdueReminders, null, start);
            if (operatorId != null) {
                auditService.record(operatorId, "REMINDER_SCAN", "reminder", null, "SUCCESS",
                        "扫描" + scanned + "条，新增" + created + "条，跳过" + skipped + "条");
            }
            return new ScanResult(scanned, created, skipped, overdueReminders, overdueRecords);
        } catch (Exception e) {
            saveTaskRun(triggerType, "FAILED", scanned, created, skipped, 0, e.getMessage(), start);
            throw e;
        }
    }

    @Override
    public Page<ReminderView> page(String keyword, String status, Long ownerIdFilter,
                                   UserPrincipal me, long page, long size) {
        Long ownerId = me.isOwner() ? me.id() : ownerIdFilter;
        Page<Map<String, Object>> query = new Page<>(page, size);
        List<Map<String, Object>> rows =
                reminderMapper.selectReminderPage(query, keyword, status, ownerId, me.id());
        Page<ReminderView> result = new Page<>(query.getCurrent(), query.getSize(), query.getTotal());
        result.setRecords(rows.stream().map(this::toView).toList());
        return result;
    }

    private ReminderView toView(Map<String, Object> row) {
        String code = str(row, "status");
        LocalDate due = asDate(row.get("dueDate"));
        Integer days = asInteger(row.get("daysRemaining"));
        return new ReminderView(asLong(row.get("id")), asLong(row.get("petId")),
                asLong(row.get("vaccinationRecordId")), asLong(row.get("ownerId")),
                str(row, "ownerName"), str(row, "petName"), str(row, "species"),
                str(row, "vaccineName"), fmtTime(row.get("vaccinationTime")),
                due == null ? null : due.toString(), days, code, statusText(code), dueText(days),
                fmtTime(row.get("remindAt")), fmtTime(row.get("createdAt")),
                asInteger(row.get("isRead")));
    }

    private static String statusText(String code) {
        return switch (code == null ? "" : code) {
            case "OVERDUE" -> "已逾期";
            case "SENT" -> "已提醒";
            default -> "待接种";
        };
    }

    private static String dueText(Integer days) {
        if (days == null) {
            return "";
        }
        return days < 0 ? "已逾期 " + Math.abs(days) + " 天" : days + " 天后到期";
    }

    private static String str(Map<String, Object> row, String key) {
        Object v = row.get(key);
        return v == null ? null : String.valueOf(v);
    }

    private static Integer asInteger(Object v) {
        return v == null ? null : (v instanceof Number n ? n.intValue() : Integer.valueOf(v.toString()));
    }

    private static String fmtTime(Object v) {
        if (v == null) {
            return null;
        }
        LocalDateTime time = v instanceof LocalDateTime t ? t
                : (v instanceof java.util.Date d ? new java.sql.Timestamp(d.getTime()).toLocalDateTime()
                : LocalDateTime.parse(v.toString().replace(' ', 'T')));
        return time.format(TIME_DISPLAY);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long reminderId, UserPrincipal me) {
        Reminder reminder = reminderMapper.selectById(reminderId);
        if (reminder == null) {
            throw new BizException("提醒不存在");
        }
        if (me.isOwner() && !reminder.getOwnerId().equals(me.id())) {
            throw new BizException("无权操作他人提醒");
        }
        LambdaQueryWrapper<ReminderRead> exists = new LambdaQueryWrapper<ReminderRead>()
                .eq(ReminderRead::getReminderId, reminderId)
                .eq(ReminderRead::getUserId, me.id());
        if (reminderReadMapper.selectCount(exists) == 0) {
            ReminderRead read = new ReminderRead();
            read.setReminderId(reminderId);
            read.setUserId(me.id());
            read.setReadAt(LocalDateTime.now());
            reminderReadMapper.insert(read);
        }
    }

    @Override
    public long unreadCount(UserPrincipal me) {
        Long ownerId = me.isOwner() ? me.id() : null;
        LambdaQueryWrapper<Reminder> base = new LambdaQueryWrapper<>();
        if (ownerId != null) {
            base.eq(Reminder::getOwnerId, ownerId);
        }
        List<Reminder> list = reminderMapper.selectList(base.in(Reminder::getStatus, "PENDING", "OVERDUE"));
        return list.stream()
                .filter(r -> reminderReadMapper.selectCount(new LambdaQueryWrapper<ReminderRead>()
                        .eq(ReminderRead::getReminderId, r.getId())
                        .eq(ReminderRead::getUserId, me.id())) == 0)
                .count();
    }

    @Override
    public List<ReminderTaskRun> recentRuns(int limit) {
        return taskRunMapper.selectList(new LambdaQueryWrapper<ReminderTaskRun>()
                .orderByDesc(ReminderTaskRun::getRunTime)
                .last("LIMIT " + limit));
    }

    @Override
    public ReminderSummary summary(UserPrincipal me) {
        LambdaQueryWrapper<Reminder> q = new LambdaQueryWrapper<>();
        if (me.isOwner()) {
            q.eq(Reminder::getOwnerId, me.id());
        }
        List<Reminder> all = reminderMapper.selectList(q);
        long pending = all.stream().filter(r -> "PENDING".equals(r.getStatus())).count();
        long overdue = all.stream().filter(r -> "OVERDUE".equals(r.getStatus())).count();
        return new ReminderSummary(all.size(), pending, overdue, windowDays);
    }

    private void saveTaskRun(String triggerType, String result, int scanned, int created,
                             int skipped, int overdue, String errorMsg, long start) {
        ReminderTaskRun run = new ReminderTaskRun();
        run.setRunTime(LocalDateTime.now());
        run.setScanned(scanned);
        run.setCreated(created);
        run.setSkipped(skipped);
        run.setOverdue(overdue);
        run.setTriggerType(triggerType);
        run.setResult(result);
        run.setErrorMsg(errorMsg != null && errorMsg.length() > 500 ? errorMsg.substring(0, 500) : errorMsg);
        run.setCostMs(System.currentTimeMillis() - start);
        taskRunMapper.insert(run);
    }

    private static Long asLong(Object v) {
        return v == null ? null : (v instanceof Number n ? n.longValue() : Long.valueOf(v.toString()));
    }

    private static LocalDate asDate(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof LocalDate d) {
            return d;
        }
        if (v instanceof java.sql.Date sd) {
            return sd.toLocalDate();
        }
        return LocalDate.parse(v.toString().substring(0, 10));
    }
}
