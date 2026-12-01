package com.petvaccine.vaccineservice.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petvaccine.vaccineservice.entity.VaccinationRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface VaccinationRecordMapper extends BaseMapper<VaccinationRecord> {

    String BASE_SELECT = """
            SELECT r.id AS id, r.pet_id AS petId, p.name AS petName, p.species AS species,
                   p.owner_id AS ownerId, r.vaccine_id AS vaccineId, v.vaccine_name AS vaccineName,
                   r.batch_id AS batchId, b.batch_no AS batchNo, r.manufacturer AS manufacturer,
                   r.veterinarian_id AS veterinarianId, u.real_name AS veterinarianName,
                   DATE_FORMAT(r.vaccination_time, '%Y-%m-%d %H:%i') AS vaccinationTime,
                   DATE_FORMAT(r.next_due_date, '%Y-%m-%d') AS nextDueDate,
                   r.status AS status, r.remark AS remark
            FROM vaccination_record r
            JOIN pet p ON p.id = r.pet_id
            JOIN vaccine v ON v.id = r.vaccine_id
            JOIN vaccine_batch b ON b.id = r.batch_id
            LEFT JOIN sys_user u ON u.id = r.veterinarian_id
            """;

    @Select("<script>" + BASE_SELECT + """
            <where>
              <if test="ownerId != null"> AND p.owner_id = #{ownerId} </if>
              <if test="keyword != null and keyword != ''">
                AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR v.vaccine_name LIKE CONCAT('%', #{keyword}, '%')
                     OR b.batch_no LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY r.vaccination_time DESC
            </script>""")
    IPage<Map<String, Object>> selectVaccinationPage(IPage<Map<String, Object>> page,
                                                     @Param("keyword") String keyword,
                                                     @Param("ownerId") Long ownerId);

    @Select(BASE_SELECT + " WHERE r.id = #{id}")
    Map<String, Object> selectVaccinationDetail(@Param("id") Long id);

    /** 溯源：某批次下的全部接种记录。 */
    @Select(BASE_SELECT + " WHERE r.batch_id = #{batchId} ORDER BY r.vaccination_time")
    List<Map<String, Object>> selectByBatch(@Param("batchId") Long batchId);
}
