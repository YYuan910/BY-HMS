package com.bycd.hospital.support;

/**
 * 入驻 / 科室审核状态字典。
 *
 * <p>医院：0待审核 1通过 2驳回；科室在此基础上多一个 3草稿。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
public final class ApplyStatus {

    /** 待审核 */
    public static final int PENDING = 0;
    /** 审核通过 */
    public static final int APPROVED = 1;
    /** 审核驳回 */
    public static final int REJECTED = 2;
    /** 草稿（仅科室） */
    public static final int DRAFT = 3;

    /** 提交动作 */
    public static final int ACTION_SUBMIT = 1;
    public static final int ACTION_RESUBMIT = 2;
    public static final int ACTION_MODIFY = 3;

    /** 业务类型，对应 audit_record.biz_type / apply_log.biz_type */
    public static final int BIZ_HOSPITAL = 1;
    public static final int BIZ_DEPARTMENT = 2;

    private ApplyStatus() {
    }

    public static String hospitalLabel(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case PENDING -> "待审核";
            case APPROVED -> "审核通过";
            case REJECTED -> "审核驳回";
            default -> "";
        };
    }

    public static String departmentLabel(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case PENDING -> "待审核";
            case APPROVED -> "审核通过";
            case REJECTED -> "审核驳回";
            case DRAFT -> "草稿";
            default -> "";
        };
    }

    /**
     * 驳回后可修改重提
     */
    public static boolean canResubmit(Integer status) {
        return status != null && status == REJECTED;
    }
}
