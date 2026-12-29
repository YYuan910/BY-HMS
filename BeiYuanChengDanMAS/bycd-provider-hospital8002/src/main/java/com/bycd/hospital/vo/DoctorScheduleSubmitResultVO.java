package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量提交排班的结果，允许部分成功。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class DoctorScheduleSubmitResultVO {

    private int total;

    private int successCount;

    private int failCount;

    private List<ItemError> errors = new ArrayList<>();

    @Data
    public static class ItemError {

        /** 从 1 开始的序号 */
        private int index;

        private LocalDate workDate;

        private Integer period;

        private String message;
    }
}
