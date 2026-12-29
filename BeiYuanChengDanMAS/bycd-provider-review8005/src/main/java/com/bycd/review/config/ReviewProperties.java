package com.bycd.review.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:31
 * @Description: 评价模块配置：可评价天数、图片/标签上限、敏感词等。
 */
@Data
@Component
@ConfigurationProperties(prefix = "bycd.review")
public class ReviewProperties {

    /** 就诊后多少天内可评价 */
    private int allowDays = 7;

    /** 最多图片数 */
    private int maxImages = 9;

    /** 最多标签数 */
    private int maxTags = 5;

    /** 内容最大长度 */
    private int maxContentLength = 1000;

    /** 提交后是否自动发布，生产建议 false */
    private boolean autoPublish = true;

    /** 简单敏感词，命中直接拒绝 */
    private List<String> blockedWords = new ArrayList<>();
}
