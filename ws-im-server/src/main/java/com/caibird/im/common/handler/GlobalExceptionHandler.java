package com.caibird.im.common.handler;

import com.caibird.im.common.exception.BizException;
import com.caibird.im.common.enums.ErrorCode;
import com.caibird.im.common.Result;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.List;

/**
 * 全局异常处理器：Controller 里抛出的任何异常，都先到这里翻译成统一的 Result 再返回前端。
 * 固定写法，换项目也可以照抄。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**业务异常：主动 throw 的那些（BizException） */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBiz(BizException e, HttpServletResponse response) {
        response.setStatus(e.getHttpCode());
        log.warn("业务异常 code={}, msg={}", e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    /**参数校验失败：DTO 上的 @Valid 没通过时走这里 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValid(MethodArgumentNotValidException e, HttpServletResponse response) {
        response.setStatus(400);
        List<FieldError> errors = e.getBindingResult().getFieldErrors();
        String msg = errors.isEmpty() ? ErrorCode.PARAM_ERROR.getMessage() : errors.get(0).getDefaultMessage();
        log.warn("参数校验失败: {}", msg);
        return Result.error(ErrorCode.PARAM_ERROR.getCode(), msg);
    }

    /** 缺参数：@RequestParam 必填但没传（普通类型，如 Long userId） */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<Void> handleMissingParam(MissingServletRequestParameterException e,
                                           HttpServletResponse response) {
        response.setStatus(ErrorCode.PARAM_ERROR.getHttpCode());
        String msg = "缺少必要参数：" + e.getParameterName();
        log.warn(msg);
        return Result.error(ErrorCode.PARAM_ERROR.getCode(), msg);
    }

    /** 缺 part：@RequestParam 绑的是 MultipartFile 时，Spring 抛的是这个（不是上面那个） */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public Result<Void> handleMissingPart(MissingServletRequestPartException e,
                                          HttpServletResponse response) {
        response.setStatus(ErrorCode.PARAM_ERROR.getHttpCode());
        String msg = "缺少必要参数：" + e.getRequestPartName();
        log.warn(msg);
        return Result.error(ErrorCode.PARAM_ERROR.getCode(), msg);
    }

    /** 文件超限：MultipartResolver 解析阶段就抛了，比参数绑定还早 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleTooLarge(MaxUploadSizeExceededException e,
                                       HttpServletResponse response) {
        response.setStatus(ErrorCode.FILE_TOO_LARGE.getHttpCode());
        log.warn("上传文件超出限制: {}", e.getMessage());
        return Result.error(ErrorCode.FILE_TOO_LARGE.getCode(), ErrorCode.FILE_TOO_LARGE.getMessage());
    }

    /** 兜底：上面五个都没接住的，全归这里 */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e, HttpServletResponse response) {
        response.setStatus(ErrorCode.SYSTEM_ERROR.getHttpCode());
        log.error("未捕获异常", e);
        return Result.error(ErrorCode.SYSTEM_ERROR.getCode(), ErrorCode.SYSTEM_ERROR.getMessage());
    }
}
