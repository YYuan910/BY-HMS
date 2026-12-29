package com.bycd.hospital.vo;

import lombok.Data;

/**
 * 可选的替诊医生。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class ReplaceDoctorVO {

    private Long doctorId;

    private String doctorName;

    private String titleName;

    private Long deptId;

    private String deptName;

    /** 该时段是否可以替诊 */
    private Boolean available;

    /** 不可替诊的原因 */
    private String unavailableReason;
}
