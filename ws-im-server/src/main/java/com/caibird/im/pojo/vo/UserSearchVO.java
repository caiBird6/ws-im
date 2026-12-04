package com.caibird.im.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserSearchVO {
    private Long userId;
    private String nickname;
    private String account;
    private String avatar;
    private Boolean online;
    private Boolean isFriend;
    private Boolean hasPendingRequest;
}
