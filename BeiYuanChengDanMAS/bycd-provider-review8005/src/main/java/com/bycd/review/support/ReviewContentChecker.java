package com.bycd.review.support;

import com.bycd.review.config.ReviewProperties;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:41
 * @Description: 评价内容清洗与敏感词校验。
 */
@Component
@RequiredArgsConstructor
public class ReviewContentChecker {

    private static final Pattern HTML_TAG = Pattern.compile("<[^>]{0,500}>");

    private final ReviewProperties properties;

    public String clean(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String value = raw.replace("\u200B", "").trim();
        value = HTML_TAG.matcher(value).replaceAll("").trim();
        if (value.length() > properties.getMaxContentLength()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "评价内容不能超过" + properties.getMaxContentLength() + "字");
        }
        if (properties.getBlockedWords() != null) {
            for (String word : properties.getBlockedWords()) {
                if (StringUtils.hasText(word) && value.contains(word.trim())) {
                    throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                            "评价内容包含违规词，请修改后重试");
                }
            }
        }
        return value.isEmpty() ? null : value;
    }
}
