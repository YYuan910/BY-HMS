package com.bycd.hospital.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.hospital.entity.Report;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author 贝利亚大王
 * @desc 检验检查报告 Mapper
 * @date 2026/11/15 22:52
 */
@Mapper
public interface ReportMapper extends BaseMapper<Report> {
}
