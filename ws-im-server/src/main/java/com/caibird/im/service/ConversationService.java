package com.caibird.im.service;

import com.caibird.im.pojo.dto.CreateConversationDTO;
import com.caibird.im.pojo.dto.SendMessageDTO;
import com.caibird.im.pojo.vo.ConversationItemVO;
import com.caibird.im.pojo.vo.ConversationVO;
import com.caibird.im.pojo.vo.MessagePageVO;
import com.caibird.im.pojo.vo.MessageVO;

import java.util.List;

public interface ConversationService {
    /**
     * 建立会话（幂等）
     * @param dto
     * @return
     */
    ConversationVO create(CreateConversationDTO dto);

    /**
     * 会话列表
     * @return
     */
    List<ConversationItemVO> list();

    /**
     * 历史消息（游标）
     *
     * @param id
     * @param beforeId
     * @param size
     * @return
     */
    MessagePageVO page(Long id, Long beforeId, Integer size);

    /**
     * 发送消息
     * @param convId
     * @param dto
     * @return
     */
    MessageVO send(Long convId, SendMessageDTO dto);

    /**
     * 未读总数
     * @return
     */
    Long unreadTotal();

    /**
     * 标记已读，返回清掉的未读数
     * @param convId
     * @return
     */
    Long markRead(Long convId);

    /**
     * 撤回消息
     * @param msgId
     */
    void recall(Long msgId);
}
