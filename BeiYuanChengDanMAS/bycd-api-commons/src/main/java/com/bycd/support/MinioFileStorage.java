package com.bycd.support;

import com.bycd.config.MinioProperties;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.vo.UploadResultVO;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/17 15:47
 * @Description: MinIO 实现。上传走 minioClient，预签名走 minioPresignClient，
 * 因为预签名地址的签名串包含 Host，两者混用会导致私有文件在手机上打不开。
 */
@Slf4j
public class MinioFileStorage implements FileStorage {

    /**
     * 文件类型到扩展名的映射。
     * 扩展名只能由这里产生，绝不信任客户端传来的文件名，避免 xx.php.jpg 这类绕过。
     */
    private static final Map<String, String> EXT = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif",
            "application/pdf", "pdf");

    private final MinioClient minioClient;
    private final MinioClient minioPresignClient;
    private final MinioProperties properties;

    public MinioFileStorage(MinioClient minioClient,
                            @Qualifier("minioPresignClient") MinioClient minioPresignClient,
                            MinioProperties properties) {
        this.minioClient = minioClient;
        this.minioPresignClient = minioPresignClient;
        this.properties = properties;
    }

    @Override
    public UploadResultVO upload(MultipartFile file, String biz, Long ownerId, String visibility) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "文件不能为空");
        }
        if (file.getSize() > properties.getMaxFileSize()) {
            throw new BusinessException(ReturnCodeEnum.RC413,
                    "文件不能超过 " + (properties.getMaxFileSize() / 1024 / 1024) + "MB");
        }

        // 按文件头识别真实类型，不信任 Content-Type 也不信任扩展名
        String contentType = sniff(readHead(file));
        if (contentType == null || !properties.getAllowedTypes().contains(contentType)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "只支持 jpg/png/webp/gif/pdf，且文件内容必须与类型匹配");
        }

        String objectKey = buildKey(visibility, biz, ownerId, EXT.get(contentType));
        try (InputStream in = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(properties.getBucket())
                    .object(objectKey)
                    .stream(in, file.getSize(), -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            log.error("上传 MinIO 失败：objectKey={}", objectKey, e);
            throw new BusinessException(ReturnCodeEnum.BUSINESS_ERROR, "文件上传失败，请稍后重试");
        }

        UploadResultVO vo = new UploadResultVO();
        vo.setObjectKey(objectKey);
        // 私有对象不返回公开地址，读取时再签临时地址，避免有人绕过权限直接访问
        vo.setUrl("public".equals(visibility) ? publicUrl(objectKey) : null);
        vo.setContentType(contentType);
        vo.setSize(file.getSize());
        return vo;
    }

    @Override
    public void delete(String objectKey, Long ownerId) {
        requireOwnership(objectKey, ownerId);
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(properties.getBucket())
                    .object(objectKey)
                    .build());
        } catch (Exception e) {
            log.error("删除 MinIO 对象失败：objectKey={}", objectKey, e);
            throw new BusinessException(ReturnCodeEnum.BUSINESS_ERROR, "删除失败");
        }
    }

    @Override
    public String presignedGetUrl(String objectKey, Integer expireSeconds) {
        int expire = expireSeconds == null ? properties.getPresignExpirySeconds() : expireSeconds;
        // 限制在 1 分钟到 7 天之间，防止把有效期签成永久地址
        expire = Math.min(Math.max(expire, 60), 7 * 24 * 3600);
        try {
            return minioPresignClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(properties.getBucket())
                    .object(objectKey)
                    // 显式传 region，否则 SDK 会先发一次 GetBucketLocation 探测，多一次往返
                    .region(properties.getRegion())
                    .expiry(expire, TimeUnit.SECONDS)
                    .build());
        } catch (Exception e) {
            log.error("生成预签名地址失败：objectKey={}", objectKey, e);
            throw new BusinessException(ReturnCodeEnum.BUSINESS_ERROR, "获取文件地址失败");
        }
    }

    /**
     * 对象键格式：{visibility}/{biz}/{ownerId}/{yyyy}/{MM}/{dd}/{uuid}.{ext}
     * 按日期分目录，单目录文件数不会无限膨胀。
     */
    private String buildKey(String visibility, String biz, Long ownerId, String ext) {
        LocalDate today = LocalDate.now();
        return "%s/%s/%d/%d/%02d/%02d/%s.%s".formatted(
                visibility, biz, ownerId,
                today.getYear(), today.getMonthValue(), today.getDayOfMonth(),
                UUID.randomUUID().toString().replace("-", ""), ext);
    }

    private String publicUrl(String objectKey) {
        String base = properties.getPublicBase();
        if (!StringUtils.hasText(base)) {
            throw new BusinessException(ReturnCodeEnum.BUSINESS_ERROR,
                    "未配置 bycd.minio.public-base");
        }
        return base.endsWith("/") ? base + objectKey : base + "/" + objectKey;
    }

    /**
     * 对象键第三段必须是 ownerId，防止 A 删掉 B 的头像。
     */
    private void requireOwnership(String objectKey, Long ownerId) {
        if (!StringUtils.hasText(objectKey) || objectKey.contains("..")) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "objectKey 不合法");
        }
        String[] parts = objectKey.split("/");
        if (parts.length < 3 || !String.valueOf(ownerId).equals(parts[2])) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
    }

    private byte[] readHead(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(16);
        } catch (Exception e) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "文件读取失败");
        }
    }

    /**
     * 按魔数识别文件类型，识别不出返回 null
     */
    private String sniff(byte[] head) {
        if (head.length >= 3
                && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (head.length >= 4
                && (head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G') {
            return "image/png";
        }
        if (head.length >= 4
                && head[0] == 'G' && head[1] == 'I' && head[2] == 'F' && head[3] == '8') {
            return "image/gif";
        }
        if (head.length >= 12
                && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P') {
            return "image/webp";
        }
        if (head.length >= 4
                && head[0] == '%' && head[1] == 'P' && head[2] == 'D' && head[3] == 'F') {
            return "application/pdf";
        }
        return null;
    }
}
