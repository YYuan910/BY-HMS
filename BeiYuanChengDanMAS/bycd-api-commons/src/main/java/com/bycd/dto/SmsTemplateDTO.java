package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class SmsTemplateDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private String templateCode;
    private String templateName;
    private String content;
    private String params;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
