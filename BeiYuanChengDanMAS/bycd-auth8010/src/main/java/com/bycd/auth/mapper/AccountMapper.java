package com.bycd.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.auth.entity.Account;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/9 9:31
 */


@Mapper
public interface AccountMapper extends BaseMapper<Account> {
    /**
     * 根据手机号查询用户
     * @param phone
     * @return 用户信息
     */
    @Select("SELECT * FROM account WHERE phone = #{phone}")
    Account findByPhone(@Param("phone") String phone);
}