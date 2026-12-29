package com.bycd;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/5 17:08
 * @Description: TODO
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.bycd.apis")
public class Main8007 {
    public static void main(String[] args) {
        SpringApplication.run(Main8007.class, args);
    }
}
