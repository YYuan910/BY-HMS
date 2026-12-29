package com.bycd.doctor.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.doctor.entity.Doctor;
import org.apache.ibatis.annotations.Mapper;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 10:37
 * @Description: 医生档案 Mapper，通用 CRUD 由 MyBatis-Plus BaseMapper 提供
 */
@Mapper
public interface DoctorMapper extends BaseMapper<Doctor> {
}
