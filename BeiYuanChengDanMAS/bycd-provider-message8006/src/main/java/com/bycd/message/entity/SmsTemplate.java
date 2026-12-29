package com.bycd.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sms_template")
public class SmsTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String templateCode;
    private String templateName;
    private String content;
    private String params;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
