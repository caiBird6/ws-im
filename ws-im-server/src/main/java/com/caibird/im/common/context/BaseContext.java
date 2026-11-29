package com.caibird.im.common.context;

/**
 * 保存「当前请求是谁」的用户 id
 * <p>
 * Tomcat 一个请求一根线程，用 ThreadLocal 存，各线程互不干扰。
 * 请求结束时必须调 removeCurrentId() 清理 —— 线程是复用的，不清会把旧值带到下一个请求。
 */
public final class BaseContext {

    /** 私有：只能通过下面三个方法操作，防止外面绕过封装直接改 */
    private static final ThreadLocal<Long> THREAD_LOCAL = new ThreadLocal<>();

    /** 工具类，禁止 new */
    private BaseContext() {
    }

    public static void setCurrentId(Long id) {
        THREAD_LOCAL.set(id);
    }

    public static Long getCurrentId() {
        return THREAD_LOCAL.get();
    }

    public static void removeCurrentId() {
        THREAD_LOCAL.remove();
    }
}
