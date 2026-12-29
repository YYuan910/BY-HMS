package com.bycd.result;

import lombok.Getter;

/**
 * 业务返回码。
 */
@Getter
public enum ReturnCodeEnum {

    /* ======================== 号源 / 就诊人 ======================== */
    BLACKLISTED("5210", "您已被列入预约黑名单，暂不可预约"),
    APPOINTMENT_LIMIT_EXCEEDED("5211", "该医院有效预约已达上限"),
    SLOT_NOT_FOUND("5207", "号源不存在"),
    SLOT_CLOSED("5208", "该号源已停诊，暂不可预约"),
    SLOT_EXPIRED("5209", "该号源已过期"),
    VISIT_PERSON_NOT_FOUND("1017", "就诊人不存在或不属于当前账号"),

    REALNAME_FAILED("1011", "实名认证失败，姓名与身份证号不匹配"),
    REALNAME_REQUIRED("1012", "请先完成实名认证"),
    ID_CARD_INVALID("1013", "身份证号码不合法"),
    PERSON_LIMIT_EXCEEDED("1014", "就诊人数量已达上限"),
    PERSON_NOT_FOUND("1015", "就诊人不存在"),
    PERSON_DUPLICATED("1016", "该就诊人已存在"),

    PHONE_ALREADY_REGISTERED("1006", "该手机号已注册，请直接登录"),
    SMS_CODE_ERROR("1007", "验证码错误"),
    SMS_CODE_EXPIRED("1008", "验证码已过期，请重新获取"),
    SMS_SEND_TOO_FREQUENT("1009", "操作过于频繁，请稍后再试"),
    ACCOUNT_LOCKED("1010", "账号已锁定，请 15 分钟后再试"),

    /* ======================== 通用 ======================== */
    RC200("200", "操作成功"),
    RC400("400", "请求参数不合法"),
    RC401("401", "登录状态已失效，请重新登录"),
    RC403("403", "无访问权限，请联系管理员授权"),
    RC404("404", "请求的资源不存在"),
    RC405("405", "不支持的请求方法"),
    RC429("429", "请求过于频繁，请稍后再试"),
    RC500("500", "系统异常，请稍后重试"),
    RC502("502", "下游服务异常"),
    RC503("503", "下游服务暂不可用，请稍后重试"),
    RC504("504", "下游服务响应超时"),
    RC413("413", "请求体过大"),
    RC999("999", "操作失败"),

    /* ======================== 认证 / 用户 ======================== */
    CLIENT_AUTHENTICATION_FAILED("1001", "客户端认证失败"),
    USERNAME_OR_PASSWORD_ERROR("1002", "用户名或密码错误"),
    UNSUPPORTED_GRANT_TYPE("1003", "不支持的认证模式"),
    USER_NOT_FOUND("1004", "用户不存在"),
    USER_DISABLED("1005", "账号已被禁用"),

    /* ======================== 令牌 / 权限 ======================== */
    INVALID_TOKEN("2001", "访问令牌不合法"),
    TOKEN_EXPIRED("2002", "访问令牌已过期"),
    ACCESS_DENIED("2003", "没有权限访问该资源"),

    /* ======================== 通用业务 ======================== */
    BUSINESS_ERROR("5000", "业务处理失败"),
    PARAM_ERROR("5001", "参数校验失败"),

    /* ======================== 医院 / 医生 ======================== */
    HOSPITAL_NOT_FOUND("5101", "医院不存在"),
    DOCTOR_NOT_FOUND("5102", "医生不存在"),
    DOCTOR_OFF_DUTY("5103", "医生当前不在出诊时间"),
    HOSPITAL_APPLY_NOT_FOUND("5104", "入驻申请不存在"),
    HOSPITAL_APPLY_STATUS_ERROR("5105", "当前入驻状态不允许该操作"),
    HOSPITAL_APPLY_AUDITING("5106", "入驻申请正在审核中，请勿重复提交"),
    HOSPITAL_APPLY_APPROVED("5107", "该机构已通过入驻审核"),
    HOSPITAL_APPLY_REMARK_REQUIRED("5108", "驳回时必须填写审核意见"),
    HOSPITAL_APPLY_REJECTED("5109", "入驻申请已被驳回，请修改资料后重新提交"),
    DEPARTMENT_NOT_FOUND("5110", "科室不存在"),
    DEPARTMENT_STATUS_ERROR("5111", "当前科室状态不允许该操作"),
    DEPARTMENT_CODE_DUPLICATED("5112", "院内科室编码已存在"),
    DEPARTMENT_LIMIT_EXCEEDED("5113", "科室数量已达上限"),
    HOSPITAL_SCOPE_REQUIRED("5114", "当前账号未绑定医院，请先完成医院入驻"),
    DOCTOR_PROFILE_NOT_FOUND("5115", "医生档案不存在或未通过审核"),
    SCHEDULE_STATUS_ERROR("5116", "当前排班状态不允许该操作"),
    SCHEDULE_DUPLICATED("5117", "该日期时段已有排班"),
    SCHEDULE_DATE_INVALID("5118", "出诊日期超出允许范围"),
    DOCTOR_SCHEDULE_LIMIT("5119", "当日排班号源超过医生上限"),
    STOP_APPLY_NOT_FOUND("5120", "停诊申请不存在"),
    STOP_APPLY_STATUS_ERROR("5121", "当前停诊申请状态不允许该操作"),
    STOP_APPLY_DUPLICATED("5122", "该排班已有待审批的停诊申请"),
    STOP_APPLY_TOO_LATE("5123", "距开诊时间不足 24 小时，无法申请停诊"),
    REPLACE_DOCTOR_INVALID("5124", "替诊医生不符合要求"),
    REPLACE_DOCTOR_CAPACITY("5125", "替诊医生剩余号源不足，无法完成替诊"),

    /* ======================== 预约 ======================== */
    SCHEDULE_NOT_FOUND("5201", "号源不存在"),
    APPOINTMENT_NOT_FOUND("5202", "预约记录不存在"),
    APPOINTMENT_SOLD_OUT("5203", "该号源已约满"),
    APPOINTMENT_DUPLICATED("5204", "请勿重复预约"),
    APPOINTMENT_STATUS_ERROR("5205", "当前预约状态不允许该操作"),
    APPOINTMENT_CANCEL_EXPIRED("5206", "已超过可取消时间"),
    APPOINTMENT_STATUS_INVALID("5212", "预约状态筛选值不合法"),
    APPOINTMENT_DATE_RANGE_INVALID("5213", "日期区间不合法，开始日期不能晚于结束日期"),
    APPOINTMENT_CHECKIN_EXPIRED("5214", "已超过最晚取号时间，无法取号"),
    APPOINTMENT_CHECKIN_NOT_STARTED("5215", "还未到取号时间，请于就诊当天再来"),
    APPOINTMENT_ALREADY_CHECKED_IN("5216", "该预约已取号，请勿重复取号"),

    /* ======================== 检验报告 ======================== */
    REPORT_NOT_FOUND("5401", "报告不存在"),
    REPORT_NOT_PUBLISHED("5402", "报告尚未发布"),
    REPORT_REVOKED("5403", "报告已作废"),
    REPORT_NO_DUPLICATED("5404", "报告编号已存在"),
    REPORT_STATUS_ERROR("5405", "当前报告状态不允许该操作"),
    REPORT_ITEM_REQUIRED("5406", "报告至少需要一个明细项"),

    /* ======================== 评价 / 消息 ======================== */
    REVIEW_NOT_FOUND("5301", "评价不存在"),
    REVIEW_DUPLICATED("5302", "该预约已评价"),
    REVIEW_EXPIRED("5303", "已超过可评价时间"),
    MESSAGE_SEND_FAILED("5304", "消息推送失败"),
    REVIEW_STATUS_ERROR("5305", "当前评价状态不允许该操作");

    /**
     * 业务状态码
     */
    private final String code;

    /**
     * 提示信息
     */
    private final String message;

    ReturnCodeEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 根据 code 反查枚举，找不到返回 null
     */
    public static ReturnCodeEnum getByCode(String code) {
        for (ReturnCodeEnum element : ReturnCodeEnum.values()) {
            if (element.getCode().equals(code)) {
                return element;
            }
        }
        return null;
    }
}
