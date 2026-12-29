package com.bycd.hospital.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:43
 * @Description: 按疾病搜索到的专家及其最近可约号源
 */
@Data
public class ExpertVO {

    private Long doctorId;
    private String doctorName;
    private String doctorTitleCode;
    private String doctorTitleName;
    private String avatarUrl;
    private String specialty;

    private Long hospitalId;
    private String hospitalName;
    private Long deptId;
    private String deptName;

    private Integer regFeeCent;
    private BigDecimal regFeeYuan;

    /**
     * 最近一个有剩余号源的日期；没有可约号源时为 null
     */
    private LocalDate nextAvailableDate;
    /**
     * 未来可预约天数内的剩余号源总数
     */
    private Integer remainingCount;
    private Boolean available;
}
