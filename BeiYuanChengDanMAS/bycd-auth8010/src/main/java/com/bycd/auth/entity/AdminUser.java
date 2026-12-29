package com.bycd.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端用户（bycd_auth.admin_user）。
 *
 * <p>医院管理员通过 hospital_id 绑定医院，登录时写入 Token Session，
 * 网关再转成 X-Hospital-Id 供医院服务做数据隔离。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
@TableName("admin_user")
public class AdminUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long accountId;

    /** 1医院管理员 2平台管理员 */
    private Integer adminType;

    /** 所属医院ID，平台管理员为 0 */
    private Long hospitalId;

    private String realName;

    private String phone;

    private String email;

    private String remark;

    /** 1正常 0禁用 */
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
