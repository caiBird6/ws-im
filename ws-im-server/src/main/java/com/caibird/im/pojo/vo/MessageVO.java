package com.caibird.im.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MessageVO {

    private Long id;

    private Long conversationId;

    /** 谁发的 */
    private Long fromId;

    /** 客户端生成的消息 id，用于发送去重和本地占位替换 */
    private String clientMsgId;

    /** 消息类型：TEXT / IMAGE / FILE */
    private String type;

    /** 正文，图片消息这里存 URL */
    private String content;

    /** 是不是我发的，前端靠它分左 右气泡 */
    private Boolean isMine;

    /** 是否已撤回 */
    private Boolean recalled;

    /** 发送时间，不设则走数据库 CURRENT_TIMESTAMP */
    private LocalDateTime createdAt;

    /** 撤回时间，非 null 表示已撤回 */
    private LocalDateTime recalledAt;

}

