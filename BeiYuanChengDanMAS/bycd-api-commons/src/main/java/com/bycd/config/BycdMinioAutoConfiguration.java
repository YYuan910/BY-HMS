package com.bycd.config;

import com.bycd.support.FileStorage;
import com.bycd.support.MinioFileStorage;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.SetBucketPolicyArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/17 15:28
 * @Description: MinIO 通用配置，放 commons
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(MinioClient.class)
@ConditionalOnProperty(prefix = "bycd.minio", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(MinioProperties.class)
public class BycdMinioAutoConfiguration {

    /** 上传/删除/读；走服务端访问地址，不绕公网 */
    @Bean
    @Primary
    @ConditionalOnMissingBean(name = "minioClient")
    public MinioClient minioClient(MinioProperties props) {
        log.info("MinIO 客户端已创建：endpoint={}, bucket={}", props.getEndpoint(), props.getBucket());
        return MinioClient.builder()
                .endpoint(props.getEndpoint())
                .credentials(props.getAccessKey(), props.getSecretKey())
                .build();
    }

    /** 只用于 getPresignedObjectUrl，必须是客户端能访问的地址 */
    @Bean
    @ConditionalOnMissingBean(name = "minioPresignClient")
    public MinioClient minioPresignClient(MinioProperties props) {
        String endpoint = props.resolvePresignEndpoint();
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(props.getAccessKey(), props.getSecretKey())
                .build();
    }

    /**
     * 启动时确保 bucket 存在，并按需把 public/ 前缀设为匿名可读。
     * 失败只告警不阻断启动：MinIO 挂了不该让整个服务起不来。
     */
    @Bean
    @ConditionalOnMissingBean
    public MinioBucketInitializer minioBucketInitializer(MinioClient minioClient, MinioProperties props) {
        return new MinioBucketInitializer(minioClient, props);
    }

    /**
     * 文件存储实现。
     * 这里必须在配置类里注册，不能给实现类加 @Component：
     * 各服务启动类都扫 com.bycd 包，没有引入 minio 依赖的服务一旦扫到实现类，
     * 加载时会因为没有 MinioClient 类直接抛 NoClassDefFoundError。
     */
    @Bean
    @ConditionalOnMissingBean(FileStorage.class)
    public FileStorage fileStorage(MinioClient minioClient,
                                   @Qualifier("minioPresignClient") MinioClient minioPresignClient,
                                   MinioProperties props) {
        return new MinioFileStorage(minioClient, minioPresignClient, props);
    }

    @Slf4j
    public static class MinioBucketInitializer implements org.springframework.beans.factory.InitializingBean {

        private static final String POLICY = """
                {
                  "Version": "2012-10-17",
                  "Statement": [{
                    "Effect": "Allow",
                    "Principal": {"AWS": ["*"]},
                    "Action": ["s3:GetObject"],
                    "Resource": ["arn:aws:s3:::%s/public/*"]
                  }]
                }
                """;

        private final MinioClient client;
        private final MinioProperties props;

        MinioBucketInitializer(MinioClient client, MinioProperties props) {
            this.client = client;
            this.props = props;
        }

        @Override
        public void afterPropertiesSet() {
            String bucket = props.getBucket();
            try {
                if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                    client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                    log.info("MinIO bucket 已创建：{}", bucket);
                }
                if (props.isPublicRead()) {
                    client.setBucketPolicy(SetBucketPolicyArgs.builder()
                            .bucket(bucket).config(POLICY.formatted(bucket)).build());
                    log.info("MinIO bucket {} 的 public/* 已设为匿名可读", bucket);
                }
            } catch (Exception e) {
                log.error("MinIO 初始化失败（endpoint={}, bucket={}）：{}",
                        props.getEndpoint(), bucket, e.getMessage(), e);
            }
        }
    }
}
