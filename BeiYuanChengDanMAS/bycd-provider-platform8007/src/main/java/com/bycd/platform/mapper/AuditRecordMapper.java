package com.bycd.platform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.platform.entity.AuditRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 审核记录 Mapper。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Mapper
public interface AuditRecordMapper extends BaseMapper<AuditRecord> {
}
