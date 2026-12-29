package com.bycd.hospital.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Yuan
 * @desc 排班导入结果
 * @date 2026/11/17 16:01
 */
@Data
public class ScheduleImportResultVO {

    private int successCount;

    private int failCount;

    /** 失败行及原因，例如 "第 3 行：医生工号不存在" */
    private List<String> errors = new ArrayList<>();
}
