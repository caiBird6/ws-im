package com.caibird.im.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ConversationItemVO {

    private Long id;
    private UserBriefVO peer;          // 对方
    private String lastMsgPreview;    //最后一条消息
    private LocalDateTime lastMsgAt;  //最后消息时间
    private Integer unread;   //未读消息数量
    private LocalDateTime peerReadAt;   //对方已读时间

}
