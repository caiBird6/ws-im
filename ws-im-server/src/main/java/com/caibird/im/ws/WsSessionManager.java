package com.caibird.im.ws;

/**
 * 谁在线     Map<userId, WebSocketSession>
 * 最后活跃   Map<userId, 时间戳>
 */

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class WsSessionManager {
    /** 谁在线：userId → 他这条连接 */
    private final Map<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();

    /** 最后活跃：userId → 最近一次上线/下线的时间（内存态，重启清空即可） */
    private final Map<Long, LocalDateTime> lastActive = new ConcurrentHashMap<>();

    public void add(Long userId, WebSocketSession session) {
        sessions.put(userId, session);
        markActive(userId);
        log.info("用户 {} 上线，当前在线 {} 人", userId, sessions.size());
    }

    public void remove(Long userId) {
        sessions.remove(userId);
        markActive(userId);
        log.info("用户 {} 下线，当前在线 {} 人", userId, sessions.size());
    }

    public WebSocketSession get(Long userId) {
        return sessions.get(userId);
    }

    public boolean isOnline(Long userId) {
        return sessions.containsKey(userId);
    }

    /** 记录一次活跃（上线或下线都算「刚才活跃过」） */
    public void markActive(Long userId) {
        lastActive.put(userId, LocalDateTime.now());
    }

    /** 取最后活跃时间，没有记录就返回 null */
    public LocalDateTime getLastActiveAt(Long userId) {
        return lastActive.get(userId);
    }
}
