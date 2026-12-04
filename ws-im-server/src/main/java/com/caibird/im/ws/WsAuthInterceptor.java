
/**
 * 握手时验证token
 */
package com.caibird.im.ws;

import com.caibird.im.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class WsAuthInterceptor implements HandshakeInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes){
        String query = request.getURI().getQuery();//获取query参数
        //验证是否带token
        // 地址长这样：ws://localhost:8081/ws?token=eyJhbGci...
        if (query == null || !query.startsWith("token=")) {
            log.warn("握手没带 token，拒绝");
            return false;
        }
        //解析token,接住异常
        String token = query.substring("token=".length());
        Long userId;
        try {
            userId = jwtUtil.parse(token);
        } catch (Exception e) {
            log.warn("token 无效，拒绝：{}", e.getMessage());
            return false;
        }
        attributes.put("userId", userId);
        return true;

    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, @Nullable Exception exception) {

    }
}


