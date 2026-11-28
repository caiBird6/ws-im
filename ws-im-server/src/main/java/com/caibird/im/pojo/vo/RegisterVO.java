package com.caibird.im.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 注册的响应数据。
 * 只暴露 userId，实体 User 不直接出网络。
 */
@Data
@AllArgsConstructor
public class RegisterVO {

    private Long userId;
}
