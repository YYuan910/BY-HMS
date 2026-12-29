package com.bycd.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:46
 * @Description: 评价标签关联实体，对应 bycd_review.review_tag_rel 表。
 */
@Data
@TableName("review_tag_rel")
public class ReviewTagRel {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reviewId;
    private Long tagId;
    private LocalDateTime createdAt;
}
