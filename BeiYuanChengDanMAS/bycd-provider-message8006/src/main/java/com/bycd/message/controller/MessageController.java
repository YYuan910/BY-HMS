package com.bycd.message.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.message.entity.Message;
import com.bycd.message.mapper.MessageMapper;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 我的消息（当前用于医生端通知）
 */
@RestController
@RequestMapping("/message")
@RequiredArgsConstructor
public class MessageController {

    private final MessageMapper messageMapper;

    @GetMapping("/my")
    public ResultData<PageResult<Message>> my(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestParam(value = "receiverType", defaultValue = "2") Integer receiverType,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        long current = pageNum < 1 ? 1 : pageNum;
        long size = pageSize < 1 ? 10 : Math.min(pageSize, 50);
        Page<Message> page = messageMapper.selectPage(new Page<>(current, size),
                Wrappers.<Message>lambdaQuery()
                        .eq(Message::getReceiverType, receiverType)
                        .eq(Message::getReceiverId, userId)
                        .orderByDesc(Message::getCreatedAt)
                        .orderByDesc(Message::getId));
        return ResultData.ok(PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize()));
    }

    @GetMapping("/unread-count")
    public ResultData<Long> unreadCount(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestParam(value = "receiverType", defaultValue = "2") Integer receiverType) {
        Long count = messageMapper.selectCount(Wrappers.<Message>lambdaQuery()
                .eq(Message::getReceiverType, receiverType)
                .eq(Message::getReceiverId, userId)
                .eq(Message::getReadFlag, 0));
        return ResultData.ok(count == null ? 0L : count);
    }

    @PutMapping("/{id}/read")
    public ResultData<Void> read(@RequestHeader(value = "X-User-Id", required = false) Long userId,
                                 @PathVariable Long id) {
        messageMapper.update(null, Wrappers.<Message>lambdaUpdate()
                .eq(Message::getId, id)
                .eq(Message::getReceiverId, userId)
                .set(Message::getReadFlag, 1)
                .set(Message::getReadAt, LocalDateTime.now()));
        return ResultData.ok();
    }
}
