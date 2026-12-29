package com.bycd.hospital.vo;

import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:43
 * @Description: 医院列表项（号源查询-分类查询）
 */
@Data
public class HospitalVO {

    private Long id;
    private String hospitalCode;
    private String name;
    private String shortName;
    private String levelCode;
    private String levelName;
    private String categoryCode;
    private String categoryName;
    private String address;
    private String contactPhone;
    private String intro;
    private Integer status;
}
