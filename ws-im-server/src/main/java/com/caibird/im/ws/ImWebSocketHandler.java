package com.caibird.im.ws;

/**
 * 连上/断开/收消息
 */

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caibird.im.mapper.FriendShipMapper;
import com.caibird.im.pojo.entity.Friendship;
import com.caibird.im.util.WsPushUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImWebSocketHandler extends TextWebSocketHandler {

    private final WsSessionManager sessions;
    private final WsPushUtil wsPushUtil;
    private final FriendShipMapper friendShipMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            sessions.add(userId, session);      // 连上 → 记进 Map
            pushPresence(userId, true);         // 上线 → 通知所有好友
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            sessions.remove(userId);            // 断开 → 从 Map 删掉
            pushPresence(userId, false);        // 下线 → 通知所有好友
        }
    }

    /**
     * 把「我上线/下线」这个事件推给我的每一个好友。
     * 好友关系存了两条（我→他、他→我），这里只查「我 → 他」这一方向，
     * 拿到 friendId 就是我要通知的人。
     */
    private void pushPresence(Long userId, boolean online) {
        List<Friendship> friends = friendShipMapper.selectList(
                new LambdaQueryWrapper<Friendship>()
                        .eq(Friendship::getUserId, userId)
        );
        LocalDateTime lastActive = sessions.getLastActiveAt(userId);
        for (Friendship f : friends) {
            wsPushUtil.pushRequest(
                    f.getFriendId(),
                    "PRESENCE",
                    Map.of(
                            "userId", userId,
                            "online", online,
                            "lastActiveAt", lastActive != null ? lastActive.toString() : null
                    )
            );
        }
    }
}
