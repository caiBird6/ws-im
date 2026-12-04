package com.caibird.im.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FriendsVO {

    private Long userId;
    private String nickname;
    private String avatar;
    private Boolean online;
    private String lastActiveAt;
}
