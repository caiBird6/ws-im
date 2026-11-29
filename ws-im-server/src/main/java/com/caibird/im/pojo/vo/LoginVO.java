package com.caibird.im.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginVO {
    private Long userId;
    private String account;
    private String nickname;
    private String avatar;
    private String token;
}
