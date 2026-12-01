package com.petvaccine.reminderservice;

import com.petvaccine.reminderservice.dto.Dtos.ScanResult;
import com.petvaccine.reminderservice.entity.Reminder;
import com.petvaccine.reminderservice.mapper.ReminderMapper;
import com.petvaccine.reminderservice.mapper.ReminderReadMapper;
import com.petvaccine.reminderservice.mapper.ReminderTaskRunMapper;
import com.petvaccine.reminderservice.service.AuditService;
import com.petvaccine.reminderservice.service.ReminderService;
import com.petvaccine.reminderservice.service.impl.ReminderServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 提醒去重逻辑：同一接种记录在同一到期日只生成一条提醒，重复扫描不产生新记录。
 */
class ReminderScanDedupTest {

    private ReminderMapper reminderMapper;
    private ReminderService reminderService;
    private final List<Reminder> inserted = new ArrayList<>();
    private final Set<String> storedKeys = new HashSet<>();

    @BeforeEach
    void setUp() {
        reminderMapper = Mockito.mock(ReminderMapper.class);
        storedKeys.clear();
        inserted.clear();

        LocalDate due = LocalDate.now().plusDays(7);
        Mockito.when(reminderMapper.findDueRecords(ArgumentMatchers.anyInt()))
                .thenReturn(List.of());
        Mockito.when(reminderMapper.findDueRecords(7)).thenReturn(List.of(
                row(101L, due), row(102L, due)));
        Mockito.when(reminderMapper.countByDedupKey(ArgumentMatchers.anyString()))
                .thenAnswer(inv -> storedKeys.contains(inv.getArgument(0)) ? 1 : 0);
        Mockito.when(reminderMapper.insert(ArgumentMatchers.any(Reminder.class)))
                .thenAnswer(inv -> {
                    Reminder r = inv.getArgument(0);
                    storedKeys.add(r.getDedupKey());
                    inserted.add(r);
                    return 1;
                });
        Mockito.when(reminderMapper.markOverdueReminders()).thenReturn(0);
        Mockito.when(reminderMapper.markOverdueRecords()).thenReturn(0);

        reminderService = new ReminderServiceImpl(reminderMapper,
                Mockito.mock(ReminderReadMapper.class),
                Mockito.mock(ReminderTaskRunMapper.class),
                Mockito.mock(AuditService.class));
        ReflectionTestUtils.setField(reminderService, "windowDays", 7);
    }

    @Test
    void repeatedScansDoNotCreateDuplicateReminders() {
        reminderService.scan("TEST", null);
        Assertions.assertEquals(2, inserted.size());

        ScanResult second = reminderService.scan("TEST", null);
        Assertions.assertTrue(inserted.size() == 2);
        Assertions.assertEquals(2, second.skipped());
        Assertions.assertEquals(0, second.created());
        Assertions.assertEquals(2, inserted.stream().map(r -> r.getDedupKey()).distinct().count());
    }

    @Test
    void scanStatusReflectsDueDate() {
        reminderService.scan("TEST", null);
        Assertions.assertEquals("PENDING", inserted.get(0).getStatus());
        Assertions.assertEquals(101L, inserted.get(0).getVaccinationRecordId());
    }

    private static Map<String, Object> row(long recordId, LocalDate due) {
        Map<String, Object> m = new HashMap<>();
        m.put("record_id", recordId);
        m.put("pet_id", recordId * 10);
        m.put("owner_id", recordId * 100);
        m.put("next_due_date", due);
        return m;
    }
}
