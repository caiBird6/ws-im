package com.caibird.im.controller;

import com.caibird.im.common.Result;
import com.caibird.im.pojo.dto.CreateConversationDTO;
import com.caibird.im.pojo.dto.SendMessageDTO;
import com.caibird.im.pojo.vo.ConversationItemVO;
import com.caibird.im.pojo.vo.ConversationVO;
import com.caibird.im.pojo.vo.MessagePageVO;
import com.caibird.im.pojo.vo.MessageVO;
import com.caibird.im.service.ConversationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/conversations")
public class ConversationController {

    private final ConversationService service;
    /**
     * 建立会话（幂等）
     * @param dto
     * @return
     */
    @PostMapping
    public Result<ConversationVO> createConversation(@RequestBody CreateConversationDTO dto){
        ConversationVO vo = service.create(dto);
        return Result.success(vo);
    }

    /**
     * 会话列表
     * @return
     */
    @GetMapping
    public Result<List<ConversationItemVO>> list(){
        List<ConversationItemVO> list = service.list();
        return Result.success(list);
    }

    /**
     * 历史消息（游标）
     * @param id
     * @return
     */
    @GetMapping("/{id}/messages")
    public Result<MessagePageVO> messages(
            @PathVariable Long id,
            @RequestParam(required = false) Long beforeId,
            @RequestParam(defaultValue = "30") Integer size) {
        return Result.success(service.page(id, beforeId, size));
    }

    /**
     * 发消息
     * @param id
     * @param dto
     * @return
     */
    @PostMapping("/{id}/messages")
    public Result<MessageVO> send(@PathVariable Long id, @RequestBody SendMessageDTO dto) {
        log.info("id:{} 发消息 dto: {}",id,dto);
        MessageVO messageVO = service.send(id, dto);
        return Result.success(messageVO);
    }

    /**
     * 未读总数
     * @return
     */
    @GetMapping("/unread")
    public Result<Map<String, Long>> unread() {
        Long total = service.unreadTotal();
        return Result.success(Map.of("total", total));
    }

    /**
     * 标记已读
     * @param id
     * @return
     */
    @PostMapping("/{id}/read")
    public Result<Map<String, Long>> read(@PathVariable Long id) {
        Long cleared = service.markRead(id);
        return Result.success(Map.of("cleared", cleared));
    }

}
