package com.caibird.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.caibird.im.common.context.BaseContext;
import com.caibird.im.common.enums.ErrorCode;
import com.caibird.im.common.exception.BizException;
import com.caibird.im.mapper.ConversationMapper;
import com.caibird.im.mapper.FriendShipMapper;
import com.caibird.im.mapper.MessageMapper;
import com.caibird.im.mapper.UserMapper;
import com.caibird.im.pojo.dto.CreateConversationDTO;
import com.caibird.im.pojo.dto.SendMessageDTO;
import com.caibird.im.pojo.entity.Conversation;
import com.caibird.im.pojo.entity.Friendship;
import com.caibird.im.pojo.entity.Message;
import com.caibird.im.pojo.entity.User;
import com.caibird.im.pojo.vo.*;
import com.caibird.im.service.ConversationService;
import com.caibird.im.util.WsPushUtil;
import com.caibird.im.ws.WsSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConversationServiceImpl implements ConversationService {

    private final ConversationMapper conversationMapper;
    private final FriendShipMapper friendShipMapper;
    private final UserMapper userMapper;
    private final MessageMapper messageMapper;
    private final WsPushUtil wsPushUtil;
    private final WsSessionManager wsSessionManager;


    /**
     * 建立会话（幂等）
     *
     * @param dto
     * @return
     */
    @Override
    public ConversationVO create(CreateConversationDTO dto) {
        //取人 + 校验
        Long me = BaseContext.getCurrentId();
        Long peer = dto.getPeerUserId();
        if (peer == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        if (me.equals(peer)) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        //创建会话必须为好友关系
        Long isFriend = friendShipMapper.selectCount(
                new LambdaQueryWrapper<Friendship>()
                        .eq(Friendship::getUserId, me)
                        .eq(Friendship::getFriendId, peer)
        );
        if (isFriend == 0) {
            throw new BizException(ErrorCode.NOT_FRIEND);
        }

        Long aId = Math.min(me, peer);
        Long bId = Math.max(me, peer);
        //查询有无旧对话
        Conversation existing = conversationMapper.selectOne(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getAId, aId)
                        .eq(Conversation::getBId, bId)
        );
        if (existing != null) {
            ConversationVO vo = new ConversationVO();
            vo.setId(existing.getId());
            return vo;
        }
        //创建新对话
        Conversation conv = Conversation.builder()
                .aId(aId)
                .bId(bId)
                .build();
        conversationMapper.insert(conv);
        ConversationVO vo = new ConversationVO();
        vo.setId(conv.getId());
        return vo;
    }

    /**
     * 会话列表
     *
     * @return
     */
    @Override
    public List<ConversationItemVO> list() {
        //查询我的会话列表
        Long me = BaseContext.getCurrentId();
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getAId, me)
                .or()
                .eq(Conversation::getBId, me)
                .orderByDesc(Conversation::getLastMsgAt);
        List<Conversation> conversations = conversationMapper.selectList(wrapper);

        //判断是否会话列表为空
        if (conversations.isEmpty()) {
            return new ArrayList<>();
        }
        //收集id
        List<Long> peerIds = new ArrayList<>();
        for (Conversation c : conversations) {
            boolean iAmA = me.equals(c.getAId());
            //判断我是谁
            Long peerId = iAmA ? c.getBId() : c.getAId();
            peerIds.add(peerId);
        }
        //根据id查询会话双方
        List<User> users = userMapper.selectByIds(peerIds);
        Map<Long, User> userMap = new HashMap<>();
        for (User user : users) {
            userMap.put(user.getId(), user);
        }
        //封装vo返回前端
        List<ConversationItemVO> vos = new ArrayList<>();
        for (Conversation c : conversations) {
            boolean iAmA = me.equals(c.getAId());
            Long peerId = iAmA ? c.getBId() : c.getAId();

            User peer = userMap.get(peerId);
            if (peer == null) {
                continue;
            }

            ConversationItemVO vo = new ConversationItemVO();
            vo.setId(c.getId());
            vo.setLastMsgPreview(c.getLastMsgPreview());
            vo.setLastMsgAt(c.getLastMsgAt());

            vo.setUnread(iAmA ? c.getAUnread() : c.getBUnread());
            vo.setPeerReadAt(iAmA ? c.getBReadAt() : c.getAReadAt());

            UserBriefVO brief = new UserBriefVO();
            BeanUtils.copyProperties(peer, brief);
            brief.setUserId(peer.getId());
            brief.setOnline(wsSessionManager.isOnline(peer.getId()));
            LocalDateTime lastActive = wsSessionManager.getLastActiveAt(peer.getId());
            brief.setLastActiveAt(lastActive != null ? lastActive.toString() : null);
            vo.setPeer(brief);

            vos.add(vo);
        }
        return vos;
    }

    /**
     * 历史消息（游标）
     *
     * @param beforeId
     * @param id
     * @param size
     * @return
     */
    @Override
    public MessagePageVO page(Long id, Long beforeId, Integer size) {
        //验身份
        Long me = BaseContext.getCurrentId();
        Conversation conversation = conversationMapper.selectById(id);
        //判断会话是否存在
        if (conversation == null) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_FOUND);
        }
        //判断是否是"我"的会话,只有会话双方能看消息：我既不是 a 也不是 b，就是越权
        if (!me.equals(conversation.getAId()) && !me.equals(conversation.getBId())) {
            throw new BizException(ErrorCode.NO_PERMISSION_TO_CONVERSATION);
        }
        //查 size+1 条
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getConversationId, id)
                .lt(beforeId != null, Message::getId, beforeId)
                //用主键自增查询更快
                .orderByDesc(Message::getId)
                //每次拉取size+1条消息,1用来判断是否还有历史消息
                .last("LIMIT " + (size + 1));
        List<Message> list = messageMapper.selectList(wrapper);
        //判断 hasMore,是否还有历史消息,有就截掉多余拉取的一条消息
        boolean hasMore = list.size() > size;
        if (hasMore) {
            list = list.subList(0, size);
        }
        List<MessageVO> vos = new ArrayList<>();
        for (Message m : list) {
            MessageVO vo = new MessageVO();
            BeanUtils.copyProperties(m, vo);
            vo.setRecalled(m.getRecalledAt() != null);
            vo.setIsMine(me.equals(m.getFromId()));
            vos.add(vo);
        }
        MessagePageVO pageVO = new MessagePageVO();
        pageVO.setList(vos);
        pageVO.setHasMore(hasMore);
        return pageVO;
    }

    /**
     * 发送消息
     *
     * @param convId
     * @param dto
     * @return
     */
    @Override
    @Transactional
    public MessageVO send(Long convId, SendMessageDTO dto) {
        Long me = BaseContext.getCurrentId();
        String content = dto.getContent();
        /**内容*/
        //内容校验,不能为空,不能过长
        if (content == null || content.trim().isEmpty()) {
            throw new BizException(ErrorCode.MESSAGE_EMPTY);
        } else if (content.length() > 2000) {
            throw new BizException(ErrorCode.MESSAGE_TOO_LONG);
        }
        /**权限*/
        Conversation conversation = conversationMapper.selectById(convId);
        //会话是否存在
        if (conversation == null) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_FOUND);
        }
        //我是否为会话双方
        boolean A = me.equals(conversation.getAId());
        boolean B = me.equals(conversation.getBId());
        if (!A && !B) {
            throw new BizException(ErrorCode.NO_PERMISSION_TO_CONVERSATION);
        }
        //是否还是好友：删好友后会话还在，但不能再发消息
        Long peerId = A ? conversation.getBId() : conversation.getAId();
        Long isFriend = friendShipMapper.selectCount(
                new LambdaQueryWrapper<Friendship>()
                        .eq(Friendship::getUserId, me)
                        .eq(Friendship::getFriendId, peerId)
        );
        if (isFriend == 0) {
            throw new BizException(ErrorCode.NOT_FRIEND);
        }
        
        //判断幂等：这个 clientMsgId 存过没有
        String clientMsgId = dto.getClientMsgId();
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getClientMsgId, clientMsgId);
        Message message = messageMapper.selectOne(wrapper);
        if (message != null) {
            MessageVO vo = new MessageVO();
            BeanUtils.copyProperties(message, vo);
            vo.setIsMine(me.equals(message.getFromId()));
            vo.setRecalled(message.getRecalledAt() != null);
            return vo;
        }

        /**存消息*/
        //获取消息类型
        String type = (dto.getType() == null || dto.getType().isBlank()) ? "TEXT" : dto.getType();
        Message m = Message.builder()
                .conversationId(convId)
                .fromId(me)
                .clientMsgId(clientMsgId)
                .type(type)
                .content(content)
                .createdAt(LocalDateTime.now())
                .build();
        messageMapper.insert(m);
        log.info("插入消息 id={}", m.getId());

        /**更新会话*/
        String preview;
        if ("IMAGE".equals(type)) {
            preview = "[图片]";
        } else if ("VOICE".equals(type)) {
            preview = "[语音]";
        } else if ("STICKER".equals(type)) {
            preview = "[表情]";
        } else {
            preview = content.length() > 60 ? content.substring(0, 60) + "…" : content;
        }
        LambdaUpdateWrapper<Conversation> uw = new LambdaUpdateWrapper<>();
        uw.eq(Conversation::getId, convId)
                .set(Conversation::getLastMsgId, m.getId())
                .set(Conversation::getLastMsgPreview, preview)
                .set(Conversation::getLastMsgAt, m.getCreatedAt())
                .setSql(A ? "b_unread = b_unread + 1" : "a_unread = a_unread + 1");
        conversationMapper.update(null, uw);
        //推送消息
        Long userId = A ? conversation.getBId() : conversation.getAId();
        wsPushUtil.pushMessage(userId,m);
        //返回
        MessageVO vo = new MessageVO();
        BeanUtils.copyProperties(m, vo);
        vo.setIsMine(true);
        vo.setRecalled(false);
        return vo;
    }

    /**
     * 未读总数
     *
     * @return
     */
    @Override
    public Long unreadTotal() {
        Long me = BaseContext.getCurrentId();
        //查出我所有的会话
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getAId, me)
                .or()
                .eq(Conversation::getBId, me);
        List<Conversation> list = conversationMapper.selectList(wrapper);

        long total = 0;
        for (Conversation c : list) {
            //我是 A 就加 aUnread，是 B 就加 bUnread
            total += me.equals(c.getAId()) ? c.getAUnread() : c.getBUnread();
        }
        return total;
    }

    /**
     * 标记已读
     *
     * @param convId
     * @return
     */
    @Override
    public Long markRead(Long convId) {
        Long me = BaseContext.getCurrentId();
        Conversation conversation = conversationMapper.selectById(convId);
        //会话不存在
        if (conversation == null) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_FOUND);
        }
        //我是不是会话双方
        if (!me.equals(conversation.getAId()) && !me.equals(conversation.getBId())) {
            throw new BizException(ErrorCode.NO_PERMISSION_TO_CONVERSATION);
        }

        boolean A = me.equals(conversation.getAId());
        //先记下「清之前有多少未读」，返回给前端去减红点
        Long cleared = Long.valueOf(A ? conversation.getAUnread() : conversation.getBUnread());

        //把「我」的未读清零 + 更新已读时间
        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateWrapper<Conversation> uw = new LambdaUpdateWrapper<>();
        uw.eq(Conversation::getId, convId);
        if (A) {
            uw.set(Conversation::getAUnread, 0)
                    .set(Conversation::getAReadAt, now);
        } else {
            uw.set(Conversation::getBUnread, 0)
                    .set(Conversation::getBReadAt, now);
        }
        conversationMapper.update(null, uw);

        //告诉对方：我（me）已经读到了现在，好让对方气泡上冒出「已读」
        Long peerId = A ? conversation.getBId() : conversation.getAId();
        wsPushUtil.pushRequest(peerId, "READ_RECEIPT",
                Map.of("conversationId", convId, "readAt", now.toString()));

        return cleared;
    }

    /**
     * 撤回消息
     *
     * @param msgId
     */
    @Override
    public void recall(Long msgId) {
        Long me = BaseContext.getCurrentId();
        Message message = messageMapper.selectById(msgId);
        //消息不存在
        if (message == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        //只能撤回自己发的
        if (!me.equals(message.getFromId())) {
            throw new BizException(ErrorCode.RECALL_NOT_OWNER);
        }
        //已经撤回过了
        if (message.getRecalledAt() != null) {
            throw new BizException(ErrorCode.ALREADY_RECALLED);
        }
        //超时（2 分钟）不能撤
        LocalDateTime now = LocalDateTime.now();
        if (message.getCreatedAt().plusMinutes(2).isBefore(now)) {
            throw new BizException(ErrorCode.RECALL_TIMEOUT);
        }

        //标记已撤回
        message.setRecalledAt(now);
        messageMapper.updateById(message);

        //推送给对方：这条消息撤回了
        Conversation conversation = conversationMapper.selectById(message.getConversationId());
        if (conversation != null) {
            Long peerId = me.equals(conversation.getAId()) ? conversation.getBId() : conversation.getAId();
            wsPushUtil.pushRequest(peerId, "MESSAGE_RECALLED",
                    Map.of("conversationId", message.getConversationId(), "messageId", message.getId()));
        }
    }
}