package com.caibird.im.common;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/**
 * 全局异常处理器：Controller 里抛出的任何异常，都先到这里翻译成统一的 Result 再返回前端。
 * 固定写法，换项目也可以照抄。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** ① 业务异常：我们自己主动 throw 的那些（BizException） */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBiz(BizException e, HttpServletResponse response) {
        response.setStatus(e.getHttpCode());
        log.warn("业务异常 code={}, msg={}", e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    /** ② 参数校验失败：DTO 上的 @Valid 没通过时走这里 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValid(MethodArgumentNotValidException e, HttpServletResponse response) {
        response.setStatus(400);
        List<FieldError> errors = e.getBindingResult().getFieldErrors();
        String msg = errors.isEmpty() ? ErrorCode.PARAM_ERROR.getMessage() : errors.get(0).getDefaultMessage();
        log.warn("参数校验失败: {}", msg);
        return Result.error(ErrorCode.PARAM_ERROR.getCode(), msg);
    }

    /** ③ 兜底：上面两个都没接住的，全归这里 */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e, HttpServletResponse response) {
        response.setStatus(ErrorCode.SYSTEM_ERROR.getHttpCode());
        log.error("未捕获异常", e);
        return Result.error(ErrorCode.SYSTEM_ERROR.getCode(), ErrorCode.SYSTEM_ERROR.getMessage());
    }
}
