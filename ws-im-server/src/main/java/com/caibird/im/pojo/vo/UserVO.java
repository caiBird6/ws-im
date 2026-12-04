package com.caibird.im.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserVO {

    private Long userId; //主键

    private String account; //账号
    private String nickname; //昵称
    private String avatar; //头像地址
    private String signature; //个性签名
    private String region; //地区
    private LocalDateTime createdAt;//创建时间

    /** 我和他是不是好友 */
    private Boolean isFriend;

    /** 成为好友的时间（不是好友就是 null） */
    private LocalDateTime friendSince;
}
