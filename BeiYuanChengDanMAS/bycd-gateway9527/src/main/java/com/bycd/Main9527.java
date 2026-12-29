package com.bycd;

import com.bycd.config.GatewayProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/5 16:55
 * @Description: TODO
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableConfigurationProperties(GatewayProperties.class)
public class Main9527 {
    public static void main(String[] args) {
        SpringApplication.run(Main9527.class, args);
    }
}
