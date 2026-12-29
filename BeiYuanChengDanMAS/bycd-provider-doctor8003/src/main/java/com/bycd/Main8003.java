package com.bycd;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/5 17:06
 * @Description: 医生服务启动类（bycd-provider-doctor，端口 8003）
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.bycd.apis")
public class Main8003 {
    public static void main(String[] args) {
        SpringApplication.run(Main8003.class, args);
    }
}
