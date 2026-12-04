package com.caibird.im.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MessagePageVO {

    private List<MessageVO> list;
    //还有没有更早的消息
    private Boolean hasMore;
}

