package com.bycd.user.service;

import com.bycd.user.vo.ProfileVO;

/**
 * @author 贝利亚大王
 * @desc 个人中心服务：聚合实名信息与就诊人。
 * @date 2026/11/15 23:22
 */
public interface ProfileService {

    /**
     * 查询当前登录账号的个人中心信息。
     */
    ProfileVO getMine();
}
