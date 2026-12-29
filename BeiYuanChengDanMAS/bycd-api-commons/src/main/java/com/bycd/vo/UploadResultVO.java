package com.bycd.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/17 15:45
 * @Description: 文件上传结果
 */
@Data
public class UploadResultVO {

    @Schema(description = "对象键，删除和签名时用这个值")
    private String objectKey;

    @Schema(description = "公开访问地址，private 上传时为 null")
    private String url;

    @Schema(description = "识别出的文件类型")
    private String contentType;

    @Schema(description = "文件大小，单位字节")
    private Long size;
}
