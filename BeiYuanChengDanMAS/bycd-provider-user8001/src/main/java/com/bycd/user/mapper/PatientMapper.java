package com.bycd.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.user.entity.Patient;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/11 15:26
 */
@Mapper
public interface PatientMapper extends BaseMapper<Patient> {
}
