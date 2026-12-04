package com.caibird.im.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Message {

    /** 自增主键，前端拿它做游标翻页 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 属于哪个会话 */
    private Long conversationId;

    /** 谁发的 */
    private Long fromId;

    /** 客户端生成的消息 id，用于发送去重和本地占位替换 */
    private String clientMsgId;

    /** 消息类型：TEXT / IMAGE / FILE */
    private String type;

    /** 正文，图片消息这里存 URL */
    private String content;

    /** 单条消息的已读时间，暂不使用（已读走会话级 a_read_at / b_read_at） */
    private LocalDateTime readAt;

    /** 撤回时间，非 null 表示已撤回 */
    private LocalDateTime recalledAt;

    /** 发送时间，不设则走数据库 CURRENT_TIMESTAMP */
    private LocalDateTime createdAt;
}

