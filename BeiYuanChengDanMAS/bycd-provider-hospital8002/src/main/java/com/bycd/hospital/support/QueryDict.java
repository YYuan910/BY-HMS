package com.bycd.hospital.support;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:44
 * @Description: 号源查询用到的状态/字典翻译。
 *
 * <p>字典值来自 bycd_platform.sys_dict_item，但号源查询是高频只读接口，
 * 这里用常量翻译，避免每次请求都跨服务查字典。</p>
 */
public final class QueryDict {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] WEEKDAYS = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    private QueryDict() {
    }

    /**
     * 时段：1上午 2下午
     */
    public static String periodName(Integer period) {
        if (period == null) {
            return "";
        }
        return switch (period) {
            case 1 -> "上午";
            case 2 -> "下午";
            default -> "";
        };
    }

    /**
     * 排班状态：0待复核 1已放号 2已停诊 3已过期
     */
    public static String scheduleStatusName(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "待复核";
            case 1 -> "已放号";
            case 2 -> "已停诊";
            case 3 -> "已过期";
            default -> "";
        };
    }

    /**
     * 医生职称：1主任医师 2副主任医师 3主治医师 4住院医师
     */
    public static String titleName(String titleCode) {
        if (titleCode == null || titleCode.isBlank()) {
            return "";
        }
        return switch (titleCode) {
            case "1" -> "主任医师";
            case "2" -> "副主任医师";
            case "3" -> "主治医师";
            case "4" -> "住院医师";
            default -> titleCode;
        };
    }

    /**
     * 医院等级：1三级甲等 2三级乙等 3二级甲等 4二级乙等 5一级 9未定级
     */
    public static String hospitalLevelName(String levelCode) {
        if (levelCode == null || levelCode.isBlank()) {
            return "";
        }
        return switch (levelCode) {
            case "1" -> "三级甲等";
            case "2" -> "三级乙等";
            case "3" -> "二级甲等";
            case "4" -> "二级乙等";
            case "5" -> "一级";
            case "9" -> "未定级";
            default -> levelCode;
        };
    }

    /**
     * 医院类别：1综合 2中医 3专科 4妇幼 5社区
     */
    public static String hospitalCategoryName(String categoryCode) {
        if (categoryCode == null || categoryCode.isBlank()) {
            return "";
        }
        return switch (categoryCode) {
            case "1" -> "综合医院";
            case "2" -> "中医医院";
            case "3" -> "专科医院";
            case "4" -> "妇幼医院";
            case "5" -> "社区医院";
            default -> categoryCode;
        };
    }

    /**
     * 周一、周二……
     */
    public static String weekday(LocalDate date) {
        if (date == null) {
            return "";
        }
        return WEEKDAYS[date.getDayOfWeek().getValue() - 1];
    }

    /**
     * 09:00-09:30
     */
    public static String timeRange(LocalTime start, LocalTime end) {
        if (start == null || end == null) {
            return "";
        }
        return TIME_FORMATTER.format(start) + "-" + TIME_FORMATTER.format(end);
    }
}
