package com.bycd.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:46
 * @Description: 评价标签实体，对应 bycd_review.review_tag 表。
 */
@Data
@TableName("review_tag")
public class ReviewTag {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tagName;
    private Integer tagType;
    private Integer sortNo;
    private Integer status;
    private LocalDateTime createdAt;
}
