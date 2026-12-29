package com.bycd.user.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author 贝利亚大王
 * @desc 个人中心聚合视图。
 *
 * <p><b>只包含用户服务自己的数据</b>（实名信息 + 就诊人），不在这里扇出调用
 * 预约/报告/评价服务。个人中心的数字角标由前端并行拉各服务的轻量接口：</p>
 * <ul>
 *     <li>预约数：{@code GET /appointment/stat}</li>
 *     <li>报告数：{@code GET /report/stat}</li>
 *     <li>评价数：{@code GET /review/my?page=1&size=1} 取 total</li>
 *     <li>黑名单：{@code GET /appointment/blacklist}</li>
 * </ul>
 *
 * <p>这样任何一个下游服务挂掉，都不会让个人中心整页打不开。</p>
 *
 * @date 2026/11/15 23:20
 */
@Data
public class ProfileVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 登录账号ID */
    private Long accountId;

    /** 居民实名ID，未实名时为空 */
    private Long patientId;

    /** 真实姓名 */
    private String realName;

    /** 证件号掩码 */
    private String idCardMask;

    /** 0未知 1男 2女 */
    private Integer gender;
    private String genderDesc;

    private LocalDate birthDate;

    /** 年龄，按出生日期算；无生日时为空 */
    private Integer age;

    /** 0未认证 1已认证 2认证失败 */
    private Integer verifyStatus;
    private String verifyStatusDesc;

    /** 认证时间 */
    private LocalDateTime verifyTime;

    /** 联系手机号，取默认就诊人的电话 */
    private String contactPhone;

    /** 就诊人数量 */
    private Integer visitPersonCount;

    /** 默认就诊人，没有就诊人时为空 */
    private VisitPersonVO defaultVisitPerson;

    /** 就诊人列表 */
    private List<VisitPersonVO> visitPersons;

    /** 注册（实名）时间 */
    private LocalDateTime registeredAt;
}
