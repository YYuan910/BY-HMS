package com.bycd.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_dict_item")
public class SysDictItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String dictType;
    private String itemValue;
    private String itemLabel;
    private Integer sortNo;
    private Integer status;
    private LocalDateTime createdAt;
}
