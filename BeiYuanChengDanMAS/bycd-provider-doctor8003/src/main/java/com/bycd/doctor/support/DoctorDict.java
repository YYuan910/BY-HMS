package com.bycd.doctor.support;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 14:10
 * @Description: 医生模块状态/字典翻译。
 *
 * <p>与 bycd_platform.sys_dict_item 中的 doctor_title 保持一致；
 * 查询接口是高频只读接口，这里用常量翻译，避免每次请求跨服务查字典。</p>
 */
public final class DoctorDict {

    private DoctorDict() {
    }

    /**
     * 职称：1主任医师 2副主任医师 3主治医师 4住院医师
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
     * 性别：0未知 1男 2女
     */
    public static String genderName(Integer gender) {
        if (gender == null) {
            return "";
        }
        return switch (gender) {
            case 1 -> "男";
            case 2 -> "女";
            default -> "未知";
        };
    }

    /**
     * 审核状态：0待审核 1审核通过 2审核驳回
     */
    public static String auditStatusName(Integer auditStatus) {
        if (auditStatus == null) {
            return "";
        }
        return switch (auditStatus) {
            case 0 -> "待审核";
            case 1 -> "审核通过";
            case 2 -> "审核驳回";
            default -> "";
        };
    }

    /**
     * 状态：1正常 0停诊或停用
     */
    public static String statusName(Integer status) {
        if (status == null) {
            return "";
        }
        return status == 1 ? "正常" : "停诊或停用";
    }
}
