package com.bycd.user.service;

import com.bycd.user.dto.RealNameDto;
import com.bycd.user.vo.PatientVO;

/**
 * @author Yuan
 * @desc   实名认证服务
 * @date 2026/11/11 16:31
 */
public interface RealNameService {
    /**
     * 实名认证
     * @param dto
     * @return
     */
    PatientVO verify(RealNameDto dto);
    /**
     * 获取当前用户实名信息
     * @return
     */
    PatientVO getMine();
}
