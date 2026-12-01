package com.petvaccine.vaccineservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petvaccine.vaccineservice.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}
