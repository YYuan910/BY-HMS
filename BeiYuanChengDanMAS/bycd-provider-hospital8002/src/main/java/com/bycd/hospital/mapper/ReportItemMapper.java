package com.bycd.hospital.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.hospital.entity.ReportItem;
import com.bycd.hospital.mapper.row.ReportAbnormalRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author 贝利亚大王
 * @desc 报告明细 Mapper
 * @date 2026/11/15 22:52
 */
@Mapper
public interface ReportItemMapper extends BaseMapper<ReportItem> {

    /**
     * 批量统计每份报告的异常项数量。
     *
     * <p>列表页如果逐条 count 会变成 N+1，这里一次 GROUP BY 全部拿回。</p>
     *
     * @param reportIds 报告ID集合，调用方保证非空
     * @return 只包含"有异常项"的报告，没查到的即 0 项异常
     */
    @Select("""
            <script>
            SELECT report_id AS reportId, COUNT(*) AS abnormalCount
            FROM report_item
            WHERE abnormal_flag &lt;&gt; 0
              AND report_id IN
              <foreach collection="reportIds" item="id" open="(" separator="," close=")">
                #{id}
              </foreach>
            GROUP BY report_id
            </script>
            """)
    List<ReportAbnormalRow> countAbnormalByReportIds(@Param("reportIds") List<Long> reportIds);
}
