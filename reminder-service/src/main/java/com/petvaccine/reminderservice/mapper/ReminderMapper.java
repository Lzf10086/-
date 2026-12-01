package com.petvaccine.reminderservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petvaccine.reminderservice.entity.Reminder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface ReminderMapper extends BaseMapper<Reminder> {

    /**
     * 按到期日扫描待提醒档案：due_date = CURDATE() + offsetDay。
     * 定时任务逐日扫描窗口内的每个到期日，配合 dedup_key 保证不漏发、不重发。
     */
    @Select("""
            SELECT vr.id AS record_id, vr.pet_id, p.owner_id, vr.next_due_date, vr.vaccine_id,
                   p.name AS pet_name, v.vaccine_name
              FROM vaccination_record vr
              JOIN pet p ON p.id = vr.pet_id
              JOIN vaccine v ON v.id = vr.vaccine_id
             WHERE vr.next_due_date IS NOT NULL
               AND vr.next_due_date = DATE_ADD(CURDATE(), INTERVAL #{offsetDay} DAY)
               AND vr.status IN ('NORMAL', 'OVERDUE')
            """)
    List<Map<String, Object>> findDueRecords(@Param("offsetDay") int offsetDay);

    @Select("SELECT COUNT(1) FROM reminder WHERE dedup_key = #{dedupKey}")
    int countByDedupKey(@Param("dedupKey") String dedupKey);

    @Select("""
            <script>
            SELECT r.id, r.pet_id AS petId, r.vaccination_record_id AS vaccinationRecordId,
                   r.owner_id AS ownerId, r.due_date AS dueDate, r.remind_at AS remindAt,
                   r.status, r.created_at AS createdAt,
                   p.name AS petName, p.species, v.vaccine_name AS vaccineName,
                   vu.real_name AS ownerName, vr.vaccination_time AS vaccinationTime,
                   DATEDIFF(r.due_date, CURDATE()) AS daysRemaining,
                   CASE WHEN rr.id IS NULL THEN 0 ELSE 1 END AS isRead
              FROM reminder r
              JOIN pet p ON p.id = r.pet_id
              JOIN vaccination_record vr ON vr.id = r.vaccination_record_id
              JOIN vaccine v ON v.id = vr.vaccine_id
              LEFT JOIN sys_user vu ON vu.id = r.owner_id
              LEFT JOIN reminder_read rr ON rr.reminder_id = r.id AND rr.user_id = #{userId}
             <where>
               <if test="ownerId != null">AND r.owner_id = #{ownerId}</if>
               <if test="status != null and status != ''">AND r.status = #{status}</if>
               <if test="keyword != null and keyword != ''">
                 AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR v.vaccine_name LIKE CONCAT('%', #{keyword}, '%'))
               </if>
             </where>
             ORDER BY (r.status = 'OVERDUE') DESC, r.due_date ASC, r.id DESC
            </script>
            """)
    List<Map<String, Object>> selectReminderPage(IPage<Map<String, Object>> page,
                                                 @Param("keyword") String keyword,
                                                 @Param("status") String status,
                                                 @Param("ownerId") Long ownerId,
                                                 @Param("userId") Long userId);

    @Update("""
            UPDATE reminder
               SET status = 'OVERDUE'
             WHERE status = 'PENDING'
               AND due_date < CURDATE()
            """)
    int markOverdueReminders();

    @Update("""
            UPDATE vaccination_record
               SET status = 'OVERDUE'
             WHERE status = 'NORMAL'
               AND next_due_date IS NOT NULL
               AND next_due_date < CURDATE()
            """)
    int markOverdueRecords();
}
