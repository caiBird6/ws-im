package com.caibird.im.pojo.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Friendship {

    private Long userId;
    private Long friendId;
    private LocalDateTime createdAt;
}
