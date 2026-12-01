package com.petvaccine.vaccineservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petvaccine.vaccineservice.entity.AbnormalRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface AbnormalRecordMapper extends BaseMapper<AbnormalRecord> {

    String BASE_SELECT = """
            SELECT a.id AS id, a.vaccination_record_id AS vaccinationRecordId,
                   p.name AS petName, v.vaccine_name AS vaccineName, b.batch_no AS batchNo,
                   a.abnormal_type AS abnormalType, a.description AS description,
                   DATE_FORMAT(a.created_at, '%Y-%m-%d %H:%i') AS createdAt,
                   a.handler_id AS handlerId, h.real_name AS handlerName,
                   DATE_FORMAT(a.handled_at, '%Y-%m-%d %H:%i') AS handledAt,
                   a.handle_remark AS handleRemark, a.handling_status AS handlingStatus
            FROM abnormal_record a
            JOIN vaccination_record r ON r.id = a.vaccination_record_id
            JOIN pet p ON p.id = r.pet_id
            JOIN vaccine v ON v.id = r.vaccine_id
            JOIN vaccine_batch b ON b.id = r.batch_id
            LEFT JOIN sys_user h ON h.id = a.handler_id
            """;

    @Select("<script>" + BASE_SELECT + """
            <where>
              <if test="ownerId != null"> AND p.owner_id = #{ownerId} </if>
              <if test="status != null and status != ''"> AND a.handling_status = #{status} </if>
              <if test="keyword != null and keyword != ''">
                AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR a.abnormal_type LIKE CONCAT('%', #{keyword}, '%')
                     OR v.vaccine_name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY a.created_at DESC
            </script>""")
    IPage<Map<String, Object>> selectAbnormalPage(IPage<Map<String, Object>> page,
                                                  @Param("keyword") String keyword,
                                                  @Param("status") String status,
                                                  @Param("ownerId") Long ownerId);

    @Select(BASE_SELECT + " WHERE r.batch_id = #{batchId} ORDER BY a.created_at")
    List<Map<String, Object>> selectByBatch(@Param("batchId") Long batchId);
}
