package com.bycd.dto;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 9:51
 * @Description: 医生查询条件（Feign 用 POST 传对象，避免 GET 空参数问题）
 */


@Data
public class DoctorQueryParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 关键字：医生姓名或擅长疾病 */
    private String keyword;
    private Long hospitalId;
    private Long deptId;
    /** 职称编码：1主任医师 2副主任医师 3主治医师 4住院医师 */
    private String titleCode;
    /** 擅长疾病关键字：按疾病搜索专家时使用，只匹配 specialty 字段 */
    private String specialty;
    private Long pageNum = 1L;
    private Long pageSize = 10L;
}
