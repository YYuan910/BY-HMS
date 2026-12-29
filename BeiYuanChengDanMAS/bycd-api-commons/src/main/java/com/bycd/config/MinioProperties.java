package com.bycd.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/17 15:26
 * @Description: MinIO 配置
 */
@Data
@ConfigurationProperties(prefix = "bycd.minio")
public class MinioProperties {

    /** 总开关：只有需要存文件的服务设为 true */
    private boolean enabled = false;

    /** 服务端访问地址 */
    private String endpoint = "http://127.0.0.1:9000";

    /**
     * 仅用于私有对象预签名。预签名 URL 的签名串包含 Host，
     * 用 127.0.0.1 签出来的地址在手机上打不开，且手动改 Host 会签名失败。
     * 留空则复用 endpoint。
     */
    private String presignEndpoint;

    private String accessKey;

    private String secretKey;

    private String bucket = "simpletest";

    /** 公开对象的访问前缀，不带结尾斜杠 */
    private String publicBase;

    /** 启动时把 {bucket}/public/* 设为匿名可读 */
    private boolean publicRead = true;

    /** 单机部署固定 us-east-1，不要乱填 */
    private String region = "us-east-1";

    /** 单文件上限（字节） */
    private long maxFileSize = 5 * 1024 * 1024;

    /** 允许的 content-type 白名单 */
    private List<String> allowedTypes = List.of(
            "image/jpeg", "image/png", "image/webp", "image/gif", "application/pdf");

    /** 私有对象预签名有效期（秒） */
    private int presignExpirySeconds = 900;

    public String resolvePresignEndpoint() {
        return (presignEndpoint == null || presignEndpoint.isBlank())
                ? endpoint : presignEndpoint;
    }
}
