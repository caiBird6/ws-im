package com.caibird.im.util;
/**
 * ws即时推送
 */

import com.caibird.im.ws.WsSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class WsPushUtil {

    private final WsSessionManager sessions;
    private final ObjectMapper objectMapper;

    public void pushRequest(Long userId, String event, Map<String, Object> data) {
        WebSocketSession target = sessions.get(userId);
        if (target == null || !target.isOpen()) {
            return;   // 不在线不推送
        }
        //拼接信封: event + data
        Map<String, Object> envelope = new HashMap<>();
        envelope.put("event", event);
        envelope.put("data", data);
        try {
            //转成json
            String json = objectMapper.writeValueAsString(envelope);
            target.sendMessage(new TextMessage(json));
            log.info("已推送给用户 {}", userId);
        } catch (IOException e) {
            log.warn("推送给 {} 失败: {}", userId, e.getMessage());
        }
    }

    public void pushMessage(Long userId, Object obj) {
        WebSocketSession target = sessions.get(userId);
        if (target == null || !target.isOpen()) {
            return;   // 不在线不推送
        }
        try {
            String json = objectMapper.writeValueAsString(obj);
            target.sendMessage(new TextMessage(json));
            log.info("已推送给用户 {}", userId);
        } catch (Exception e) {
            log.warn("推送给 {} 失败: {}", userId, e.getMessage());
        }
    }
}
