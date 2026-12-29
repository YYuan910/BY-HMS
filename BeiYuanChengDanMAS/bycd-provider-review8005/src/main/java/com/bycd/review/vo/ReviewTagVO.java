package com.bycd.review.vo;

import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:57
 * @Description: 评价标签展示对象。
 */
@Data
public class ReviewTagVO {
    private Long id;
    private String tagName;
    private Integer tagType;
    private String tagTypeName;
    private Integer sortNo;
    private Integer status;
    private String statusName;
}
