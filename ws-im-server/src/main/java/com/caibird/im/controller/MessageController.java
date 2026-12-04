package com.caibird.im.controller;

import com.caibird.im.common.Result;
import com.caibird.im.service.ConversationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/messages")
public class MessageController {

    private final ConversationService conversationService;

    /**
     * 撤回消息
     * @param id
     * @return
     */
    @PostMapping("/{id}/recall")
    public Result<Void> recall(@PathVariable Long id) {
        log.info("撤回消息: {}", id);
        conversationService.recall(id);
        return Result.success();
    }
}
