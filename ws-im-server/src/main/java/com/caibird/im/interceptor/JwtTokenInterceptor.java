package com.caibird.im.interceptor;

import com.caibird.im.common.enums.ErrorCode;
import com.caibird.im.common.context.BaseContext;
import com.caibird.im.service.TokenService;
import com.caibird.im.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * JWT 令牌校验拦截器
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class JwtTokenInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final TokenService tokenService;

    /**
     * 校验 JWT：方法执行之前跑
     *
     * @return true 放行 / false 拦下
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 判断当前拦截到的是 Controller 的方法还是其他资源
        if (!(handler instanceof HandlerMethod)) {
            // 静态资源等非动态方法，直接放行
            return true;
        }

        // 前端发的是 Authorization: Bearer xxx
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            log.warn("请求未携带令牌：{} {}", request.getMethod(), request.getRequestURI());
            writeUnauthorized(response, "请先登录");
            return false;
        }
        String token = header.substring(7);
        //验票 + 存票
        try {
            Long userId = jwtUtil.parse(token);
            log.info("当前用户id：{}", userId);
            //查表
            if (!tokenService.isValid(userId, token)) {
                log.warn("token 已失效或被顶下线，userId={}", userId);
                writeUnauthorized(response, "登录已失效，请重新登录");
                return false;
            }
            BaseContext.setCurrentId(userId);
            return true;   // 放行
        } catch (Exception e) {
            log.warn("令牌校验失败：{}", e.getMessage());
            writeUnauthorized(response, ErrorCode.UNAUTHORIZED.getMessage());
            return false;
        }
    }

    /**
     * 请求结束后跑：擦桌子
     * Tomcat 线程是复用的，不清理会把上一个用户的 id 带到下一个请求里
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        BaseContext.removeCurrentId();
    }

    /**
     * 拦截器里 return false 不会走 GlobalExceptionHandler，所以自己拼一份 JSON 响应体
     */
    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(ErrorCode.UNAUTHORIZED.getHttpCode());
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + ErrorCode.UNAUTHORIZED.getCode()
                + ",\"message\":\"" + message + "\",\"data\":null,\"traceId\":null}");
    }
}
