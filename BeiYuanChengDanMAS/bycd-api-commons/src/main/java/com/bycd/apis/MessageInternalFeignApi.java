package com.bycd.apis;

import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 消息服务内部接口：发送站内消息
 */
@FeignClient(
        name = "bycd-provider-message",
        contextId = "messageInternalFeignApi",
        path = "/internal/message"
)
public interface MessageInternalFeignApi {

    @PostMapping("/send")
    ResultData<Void> send(@RequestParam("receiverType") Integer receiverType,
                          @RequestParam("receiverId") Long receiverId,
                          @RequestParam("title") String title,
                          @RequestParam("content") String content,
                          @RequestParam(value = "bizType", required = false) String bizType,
                          @RequestParam(value = "bizId", required = false) Long bizId);
}
