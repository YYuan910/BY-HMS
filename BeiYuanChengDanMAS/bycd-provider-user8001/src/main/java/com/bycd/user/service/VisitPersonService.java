package com.bycd.user.service;

import com.bycd.user.dto.VisitPersonDto;
import com.bycd.user.vo.VisitPersonVO;

import java.util.List;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/11 16:40
 */
public interface VisitPersonService {
    /**
     * 就诊人员列表
     */
    List<VisitPersonVO> list();

    /**
     * 就诊人员添加
     */
    VisitPersonVO add(VisitPersonDto dto);
    /**
     * 就诊人员修改
     */

    void update(Long id, VisitPersonDto dto);
    /**
     * 就诊人员删除
     */

    void delete(Long id);
    /**
     * 就诊人员设置默认
     */

    void setDefault(Long id);
}