package com.bycd.platform.service;

import com.bycd.platform.vo.BlacklistAddParam;
import com.bycd.platform.vo.BlacklistRowVO;
import com.bycd.platform.vo.BlacklistStatsVO;
import com.bycd.platform.vo.ViolationRowVO;
import com.bycd.result.PageResult;

public interface BlacklistAdminService {

    PageResult<BlacklistRowVO> page(String keyword, Integer status, long pageNum, long pageSize);

    BlacklistStatsVO stats();

    Long add(BlacklistAddParam param, Long operatorId);

    void release(Long id, String reason, Long operatorId);

    PageResult<ViolationRowVO> violationPage(String keyword, Integer status, long pageNum, long pageSize);
}
