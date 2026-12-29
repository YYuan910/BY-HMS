package com.bycd.appointment.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;


/**
 * @author Yuan
 * @desc 预约业务参数，对应 Nacos 的 bycd.appointment.
 * @date 2026/11/12 16:23
 */

@Data
@Component
@ConfigurationProperties(prefix = "bycd.appointment")
public class AppointmentProperties {

    /** 退号截止：就诊开始前多少小时 */
    private int cancelDeadlineHours = 12;

    /** 同一医院最多有效预约数 */
    private int sameHospitalLimit = 2;

    /** 幂等窗口，秒 */
    private int idempotentSeconds = 600;

    /** 分布式锁超时，秒 */
    private int lockTimeoutSeconds = 3;

    /** 违约多少次进黑名单 */
    private int noShowThreshold = 3;

    /** 统计违约的时间窗口，天 */
    private int violationWindowDays = 90;

    /** 黑名单时长，天 */
    private int blacklistDays = 30;
}
