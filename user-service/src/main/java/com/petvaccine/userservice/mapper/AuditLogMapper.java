package com.petvaccine.userservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petvaccine.userservice.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}
