package com.bycd.hospital.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:43
 * @Description: 科室树节点（号源查询-分类查询）
 */
@Data
public class DepartmentVO {

    private Long id;
    private Long hospitalId;
    private Long parentId;
    private String deptCode;
    private String deptName;
    private String location;
    private String phone;
    private Integer sortNo;

    /**
     * 子科室；没有子科室时为空数组
     */
    private List<DepartmentVO> children = new ArrayList<>();
}
