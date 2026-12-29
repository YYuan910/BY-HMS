package com.bycd;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/17 15:52
 * @Description: 文件服务启动类，统一对外提供图片、PDF 的上传与访问能力
 */
@SpringBootApplication
@EnableDiscoveryClient
public class Main8008 {
    public static void main(String[] args) {
        SpringApplication.run(Main8008.class, args);
    }
}
