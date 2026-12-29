package com.bycd.hospital.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.apis.PlatformAuditApi;
import com.bycd.dto.AuditRecordDTO;
import com.bycd.hospital.entity.ApplyLog;
import com.bycd.hospital.mapper.ApplyLogMapper;
import com.bycd.hospital.vo.ApplyTimelineVO;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 审核进度时间线：apply_log（提交）+ audit_record（审核）合并。
 *
 * <p>审核服务不可用时降级为只展示本地提交记录，保证进度页始终可用。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApplyTimelineAssembler {

    private final ApplyLogMapper applyLogMapper;
    private final PlatformAuditApi platformAuditApi;

    public List<ApplyTimelineVO> build(int bizType, Long bizId, String applicantLabel) {
        List<ApplyTimelineVO> nodes = new ArrayList<>();

        List<ApplyLog> logs = applyLogMapper.selectList(Wrappers.<ApplyLog>lambdaQuery()
                .eq(ApplyLog::getBizType, bizType)
                .eq(ApplyLog::getBizId, bizId));
        for (ApplyLog log : logs) {
            int action = log.getAction() == null ? 0 : log.getAction();
            ApplyTimelineVO node = new ApplyTimelineVO();
            node.setType(switch (action) {
                case ApplyStatus.ACTION_RESUBMIT -> "RESUBMIT";
                case ApplyStatus.ACTION_MODIFY -> "MODIFY";
                default -> "SUBMIT";
            });
            node.setTitle(switch (action) {
                case ApplyStatus.ACTION_RESUBMIT -> "驳回后重新提交";
                case ApplyStatus.ACTION_MODIFY -> "修改后重新提交";
                default -> "提交申请";
            });
            node.setTime(log.getCreatedAt());
            node.setOperator(applicantLabel);
            nodes.add(node);
        }

        List<AuditRecordDTO> records;
        try {
            records = ResultDataUtils.getData(platformAuditApi.history(bizType, bizId));
        } catch (RuntimeException e) {
            log.warn("查询审核历史失败，仅展示提交记录：{}", e.getMessage());
            records = List.of();
        }
        if (records != null) {
            for (AuditRecordDTO record : records) {
                boolean approved = Objects.equals(record.getAuditStatus(), 1);
                ApplyTimelineVO node = new ApplyTimelineVO();
                node.setType(approved ? "APPROVE" : "REJECT");
                node.setTitle(approved ? "平台审核通过" : "平台审核驳回");
                node.setTime(record.getCreatedAt());
                node.setOperator(StringUtils.hasText(record.getAuditorName())
                        ? record.getAuditorName() : "平台审核员");
                node.setRemark(record.getAuditRemark());
                nodes.add(node);
            }
        }

        nodes.sort(Comparator.comparing(ApplyTimelineVO::getTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return nodes;
    }
}
