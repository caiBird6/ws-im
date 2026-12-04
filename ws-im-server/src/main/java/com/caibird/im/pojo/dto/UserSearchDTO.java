package com.caibird.im.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class UserSearchDTO {
    private String keyword;
}
