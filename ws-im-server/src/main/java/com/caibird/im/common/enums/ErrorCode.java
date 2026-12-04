package com.caibird.im.common.enums;

/**
 * 号段：0 成功 / 1xxxx 通用参数 / 2xxxx 认证权限 / 3xxxx 用户好友 / 4xxxx 会话消息 / 5xxxx WebSocket / 9xxxx 系统
 */
public enum ErrorCode {

    // ---------- 通用 / 参数 10000–10999 ----------
    PARAM_ERROR(10001, 400, "参数校验失败"),
    FORMAT_ERROR(10002, 400, "请求格式错误"),
    NOT_FOUND(10003, 404, "内容不存在"),
    STATE_CONFLICT(10004, 409, "当前状态不支持该操作"),
    REPEAT_SUBMIT(10005, 409, "请勿重复提交"),
    TOO_MANY_REQUESTS(10006, 429, "操作过于频繁，请稍后再试"),

    // ---------- 认证 / 权限 20000–20999 ----------
    UNAUTHORIZED(20001, 401, "请先登录"),
    TOKEN_EXPIRED(20002, 401, "登录已失效，请重新登录"),
    LOGIN_FAILED(20005, 400, "账号或密码错误"),
    LOGIN_LOCKED(20006, 429, "登录失败次数过多，请 15 分钟后再试"),
    ACCOUNT_EXISTS(20007, 409, "该账号已被注册"),
    WRONG_OLD_PASSWORD(20008, 400, "原密码错误"),

    // ---------- 用户 / 好友 30000–30999 ----------
    USER_NOT_FOUND(30001, 404, "用户不存在"),
    CANNOT_ADD_SELF(30002, 400, "不能加自己为好友"),
    ALREADY_FRIEND(30003, 409, "你们已经是好友了"),
    FRIEND_REQUEST_PENDING(30004, 409, "已有待处理的好友申请"),
    NO_PERMISSION_TO_HANDLE(30005, 403, "无权处理该申请"),
    REQUEST_ALREADY_HANDLED(30006, 409, "该申请已处理"),

    // ---------- 会话 / 消息 40000–40999 ----------
    FILE_EMPTY(40000, 400, "文件不能为空"),   // 序号接在现有 30 条后面
    CONVERSATION_NOT_FOUND(40001, 404, "会话不存在"),
    NO_PERMISSION_TO_CONVERSATION(40002, 403, "无权访问该会话"),
    NOT_FRIEND(40003, 403, "你们还不是好友，无法发起会话"),
    EMPTY_MESSAGE(40004, 400, "消息内容不能为空"),
    MESSAGE_TOO_LONG(40005, 400, "消息内容过长"),
    MESSAGE_VIOLATION(40006, 400, "消息含有违规内容"),
    MESSAGE_EMPTY(40011, 400, "消息内容不能为空"),
    RECALL_TIMEOUT(40007, 409, "超过撤回时限（2 分钟）"),
    RECALL_NOT_OWNER(40008, 403, "只能撤回自己发送的消息"),
    ALREADY_RECALLED(40009, 409, "该消息已撤回"),
    FILE_READ_FAILED(41000, 500, "文件读取失败"),
    FILE_TOO_LARGE(42000, 413, "文件不能超过 10MB"),
    FILE_TYPE_NOT_ALLOWED(43000, 415, "不支持的文件类型"),
    // ---------- WebSocket 50000–50999 ----------
    WS_AUTH_FAILED(50001, 401, "WebSocket 握手鉴权失败"),

    // ---------- 系统 90000–90999 ----------
    SYSTEM_ERROR(90001, 500, "系统开小差了，请稍后重试");

    private final int code;
    private final int httpCode;
    private final String message;

    ErrorCode(int code, int httpCode, String message) {
        this.code = code;
        this.httpCode = httpCode;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public int getHttpCode() {
        return httpCode;
    }

    public String getMessage() {
        return message;
    }
}
