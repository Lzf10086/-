package com.petvaccine.petservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petvaccine.petservice.entity.Pet;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PetMapper extends BaseMapper<Pet> {

    /** 初始化预置数据时按用户名定位主人账号（共享库内的引导查询）。 */
    @Select("SELECT id FROM sys_user WHERE username = #{username} LIMIT 1")
    Long findUserIdByUsername(@Param("username") String username);
}
