package com.caibird.im.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateConversationDTO {

    /** 对方的 userId */
    private Long peerUserId;
}
