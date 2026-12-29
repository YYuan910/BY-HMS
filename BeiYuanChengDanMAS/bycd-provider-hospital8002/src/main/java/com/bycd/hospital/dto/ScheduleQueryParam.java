package com.bycd.hospital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:42
 * @Description: 号源查询条件。
 *
 * <p>日期都不传时默认查询“今天起 7 天”（bycd.schedule.appoint-days），
 * 只查 status=1（已放号）的排班。</p>
 */
@Data
public class ScheduleQueryParam {

    private Long hospitalId;
    private Long deptId;
    private Long doctorId;

    /**
     * 精确查询某一天；传了它时 startDate/endDate 失效
     */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate workDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    /**
     * 时段：1上午 2下午
     */
    @Min(value = 1, message = "时段只能是1（上午）或2（下午）")
    @Max(value = 2, message = "时段只能是1（上午）或2（下午）")
    private Integer period;

    /**
     * 只看还有剩余号源的排班，默认 true
     */
    private Boolean onlyAvailable = Boolean.TRUE;

    @Min(value = 1, message = "页码不能小于1")
    private Long pageNum = 1L;

    @Min(value = 1, message = "每页条数不能小于1")
    @Max(value = 100, message = "每页条数不能超过100")
    private Long pageSize = 10L;
}
