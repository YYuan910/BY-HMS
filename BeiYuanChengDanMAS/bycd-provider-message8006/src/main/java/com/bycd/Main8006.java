package com.bycd;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.mybatis.spring.annotation.MapperScan;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/5 17:07
 * @Description: TODO
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.bycd.apis")
@MapperScan("com.bycd.message.mapper")
public class Main8006 {
    public static void main(String[] args) {
        SpringApplication.run(Main8006.class, args);
    }
}
