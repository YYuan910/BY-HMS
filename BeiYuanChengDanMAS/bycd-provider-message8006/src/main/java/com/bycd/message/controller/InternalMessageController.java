package com.bycd.message.controller;

import com.bycd.message.entity.Message;
import com.bycd.message.mapper.MessageMapper;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 消息服务内部接口
 */
@RestController
@RequestMapping("/internal/message")
@RequiredArgsConstructor
public class InternalMessageController {

    private final MessageMapper messageMapper;

    @PostMapping("/send")
    public ResultData<Void> send(@RequestParam Integer receiverType,
                                 @RequestParam Long receiverId,
                                 @RequestParam String title,
                                 @RequestParam String content,
                                 @RequestParam(required = false) String bizType,
                                 @RequestParam(required = false) Long bizId) {
        Message message = new Message();
        message.setReceiverType(receiverType);
        message.setReceiverId(receiverId);
        message.setTitle(title);
        message.setContent(content);
        message.setBizType(bizType);
        message.setBizId(bizId);
        message.setReadFlag(0);
        message.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(message);
        return ResultData.ok();
    }
}
