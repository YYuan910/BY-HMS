package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 医院管理员账号开通请求。
 *
 * <p>医院入驻审核通过后，由医院服务调用 auth 服务把申请人账号升级为
 * 医院管理员，并绑定到新医院。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class AdminProvisionDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 申请人登录账号ID（hospital.created_by） */
    private Long accountId;

    /** 审核通过的医院ID */
    private Long hospitalId;

    /** 管理员姓名（一般取医院联系人） */
    private String realName;

    /** 医院名称，用于账号昵称兜底 */
    private String hospitalName;
}
