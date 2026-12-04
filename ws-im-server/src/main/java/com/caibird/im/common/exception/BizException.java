package com.caibird.im.common.exception;

import com.caibird.im.common.enums.ErrorCode;

/**
 * 业务异常。Service 层发现业务规则不满足时直接抛出，由 GlobalExceptionHandler 统一转成 Result。
 * 继承 RuntimeException：@Transactional 默认回滚它，且调用方无需声明 throws。
 */
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务错误码，见 ErrorCode */
    private final int code;
    /** 配套的 HTTP 状态码 */
    private final int httpCode;

    /** 用枚举自带的默认文案 */
    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
        this.httpCode = errorCode.getHttpCode();
    }
    /** 用自定义文案覆盖枚举里的默认文案，适合带变量的提示 */
    public BizException(ErrorCode errorCode,String message) {
        super(message);
        this.code = errorCode.getCode();
        this.httpCode = errorCode.getHttpCode();
    }

    public int getCode() {
        return code;
    }

    public int getHttpCode() {
        return httpCode;
    }

}
