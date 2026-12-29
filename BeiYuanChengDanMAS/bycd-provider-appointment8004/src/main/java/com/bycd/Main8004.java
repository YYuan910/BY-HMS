package com.bycd;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.bycd.apis")
@MapperScan("com.bycd.appointment.mapper")
@EnableScheduling
public class Main8004 {
    public static void main(String[] args) {
        SpringApplication.run(Main8004.class, args);
    }
}