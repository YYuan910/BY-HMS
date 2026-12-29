package com.bycd;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/5 16:53
 * @Description: TODO
 */
@SpringBootApplication
@EnableDiscoveryClient
@MapperScan("com.bycd.auth.mapper")
public class Main8010 {
    public static void main(String[] args) {
        SpringApplication.run(Main8010.class, args);
    }
}
