package com.bycd.appointment.support;

import cn.hutool.core.util.IdUtil;
import org.springframework.stereotype.Component;

/**
 * @author Yuan
 * @desc 预约单号生成器。
 * AP + 雪花ID，长度 21，满足唯一约束。
 * @date 2026/11/12 16:26
 */

@Component
public class AppointmentNoGenerator {

    public String next() {
        return "AP" + IdUtil.getSnowflakeNextIdStr();
    }
}