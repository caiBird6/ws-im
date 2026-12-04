package com.caibird.im.pojo.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SendMessageDTO {
    private String type; //消息类型
    private String content; //消息内容
    private String clientMsgId; //客户端消息唯一Id
}
