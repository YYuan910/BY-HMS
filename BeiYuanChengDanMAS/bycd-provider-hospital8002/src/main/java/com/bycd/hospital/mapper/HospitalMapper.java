package com.bycd.hospital.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.hospital.entity.Hospital;
import org.apache.ibatis.annotations.Mapper;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:41
 * @Description: 医院表 Mapper
 */
@Mapper
public interface HospitalMapper extends BaseMapper<Hospital> {
}
