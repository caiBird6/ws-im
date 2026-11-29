package com.caibird.im.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id; //主键

    private String account; //账号
    private String nickname; //昵称
    private String password; //密码
    private String avatar; //头像地址
    private String signature; //个性签名
    private String region; //地区
    private LocalDateTime createdAt;//创建时间

}
