package com.caibird.im.pojo.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RequestVO {
    private Long id;
    private UserBriefVO fromUser;      // 谁发来的
    private String message;
    private String status;
    private LocalDateTime createdAt;
}
