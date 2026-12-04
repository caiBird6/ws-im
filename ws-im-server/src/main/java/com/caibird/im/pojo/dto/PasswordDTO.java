package com.caibird.im.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PasswordDTO {

    @NotBlank(message = "密码不能为空")
    private String oldPassword;
    @NotBlank(message = "密码不能为空")
    private String newPassword;
}
