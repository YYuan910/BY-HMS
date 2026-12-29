package com.bycd;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/5 17:09
 * @Description: TODO
 */
@SpringBootApplication
@EnableDiscoveryClient
@MapperScan("com.bycd.user.mapper")
@EnableFeignClients(basePackages = "com.bycd.apis")
public class Main8001 {
    public static void main(String[] args) {
        SpringApplication.run(Main8001.class, args);
    }
}
