package com.caibird.im.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class UserDTO {

    private String nickname; //昵称
    private String signature; //个性签名
    private String region; //地区
}
