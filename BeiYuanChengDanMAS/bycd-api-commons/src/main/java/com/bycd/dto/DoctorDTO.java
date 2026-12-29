package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class DoctorDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long accountId;
    private Long hospitalId;
    /** 医院名称（跨服务补全） */
    private String hospitalName;
    private Long deptId;
    /** 科室名称（跨服务补全） */
    private String deptName;
    private String doctorCode;
    private String doctorName;
    private String titleCode;
    /** 职称中文名：主任医师/副主任医师/主治医师/住院医师 */
    private String titleName;
    private Integer gender;
    /** 性别中文名：未知/男/女 */
    private String genderName;
    private String avatarUrl;
    private String specialty;
    private String intro;
    /** 执业证编号 */
    private String licenseNo;
    /** 执业证扫描件地址 */
    private String licenseUrl;
    /** 其他资质材料，JSON 数组字符串 */
    private String certImages;
    private Integer regFeeCent;
    private Integer maxDailyLimit;
    private Integer auditStatus;
    /** 审核状态中文名：待审核/审核通过/审核驳回 */
    private String auditStatusName;
    /** 审核意见（驳回原因） */
    private String auditRemark;
    private Integer status;
    /** 状态中文名：正常/停诊或停用 */
    private String statusName;
    private Integer sortNo;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}