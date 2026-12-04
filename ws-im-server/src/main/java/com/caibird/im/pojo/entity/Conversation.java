package com.caibird.im.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Conversation {
    @TableId(type = IdType.AUTO)
    private Long id; /** 会话主键（自增） */
    private Long aId; /** 参与者 A —— 始终是 userId 较小的那个 */
    private Long bId; /** 参与者 B —— 始终是 userId 较大的那个 */
    private Long lastMsgId; /** 最后一条消息的 id（点进会话时用它定位起点） */
    private String lastMsgPreview; /** 最后一条消息的预览文本（列表页那半行灰字） */
    private LocalDateTime lastMsgAt; /** 最后一条消息的时间（列表按这个倒序排） */
    private Integer aUnread; /** A 的未读数 */
    private Integer bUnread; /** B 的未读数 */
    private LocalDateTime aReadAt;  /** A 最后一次读到的时间（给 B 显示已读回执） */
    private LocalDateTime bReadAt; /** B 最后一次读到的时间（给 A 显示已读回执） */
    private LocalDateTime aDeletedAt; /** A 删除会话的时间；非 null 表示 A 那边已删 */
    private LocalDateTime bDeletedAt; /** B 删除会话的时间；非 null 表示 B 那边已删 */
    private LocalDateTime createdAt; /** 会话创建时间 */

}
