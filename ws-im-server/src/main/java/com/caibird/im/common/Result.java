package com.caibird.im.common;

import com.caibird.im.common.enums.ErrorCode;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
public class Result<T> {
    private int code; //0 成功，非 0 见错误码表
    private String message; //面向用户的中文提示，前端可直接 toast
    private T data; //业务数据，失败时为 null
    private String traceId; //12 位追踪 ID，反馈问题时提供

    public static <T> Result<T> success() {
        Result<T> result = new Result<>();
        result.code = 0;
        result.message = "success";
        result.traceId = newTraceId();
        return result;
    }

    public static <T> Result<T> success(T object) {
        Result<T> result = new Result<>();
        result.code = 0;
        result.message = "success";
        result.data = object;
        result.traceId = newTraceId();
        return result;
    }

    /** 带业务码的失败响应，供 GlobalExceptionHandler 使用 */
    public static <T> Result<T> error(int code, String msg) {
        Result<T> result = new Result<>();
        result.code = code;
        result.message = msg;
        result.traceId = newTraceId();
        return result;
    }

    /** 只给文案的失败响应，码默认 90001 系统异常 */
    public static <T> Result<T> error(String msg) {
        return error(ErrorCode.SYSTEM_ERROR.getCode(), msg);
    }

    /** 生成 12 位追踪 ID：去掉 UUID 里的横线后取前 12 位 */
    private static String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
