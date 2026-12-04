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
public class UserSticker {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 属于谁 */
    private Long userId;

    /** 表情图 URL 或路径 */
    private String url;

    /** 收藏时间 */
    private LocalDateTime createdAt;
}
