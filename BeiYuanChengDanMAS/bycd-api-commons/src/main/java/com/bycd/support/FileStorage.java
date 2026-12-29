package com.bycd.support;

import com.bycd.vo.UploadResultVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/17 15:30
 * @Description: 文件存储门面。业务代码只依赖这个接口，不直接碰 MinioClient。
 * 以后要从 MinIO 换成 OSS，只改实现类。
 */
public interface FileStorage {

    /**
     * @param biz        avatar / review / license / report / common
     * @param ownerId    归属账号ID，写进 objectKey 用于越权校验
     * @param visibility public（匿名可读，返回 url）/ private（不返回 url，用预签名读）
     */
    UploadResultVO upload(MultipartFile file, String biz, Long ownerId, String visibility);

    /** 删除，只能删自己的 */
    void delete(String objectKey, Long ownerId);

    /** 私有对象：签发临时 GET 地址 */
    String presignedGetUrl(String objectKey, Integer expireSeconds);
}
