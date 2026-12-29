package com.bycd.appointment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.appointment.entity.Blacklist;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author Yuan
 * @desc    黑名单Mapper
 * @date 2026/11/12 9:21
 */
@Mapper
public interface BlacklistMapper extends BaseMapper<Blacklist> {
}
