package com.bycd;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/5 17:08
 * @Description: 评价服务启动类
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.bycd.review.client")
public class Main8005 {
    public static void main(String[] args) {
        SpringApplication.run(Main8005.class, args);
    }
}
