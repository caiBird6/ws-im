package com.caibird.im.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册请求参数。
 * 只放注册接口需要的三样，不拿 entity 直接接参数。
 */
@Data
public class RegisterDTO {

    /** 账号：4-20 位字母或数字，必须唯一 */
    @NotBlank(message = "账号不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9]{4,20}$", message = "账号要 4-20 位字母或数字")
    private String account;

    /** 昵称：1-16 个字符 */
    @NotBlank(message = "昵称不能为空")
    @Size(min = 1, max = 16, message = "昵称 1-16 个字")
    private String nickname;

    /** 密码：6-32 位明文，入库前用 BCrypt 加密 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码 6-32 位")
    private String password;
}
