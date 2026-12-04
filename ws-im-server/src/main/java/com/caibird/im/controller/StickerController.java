package com.caibird.im.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caibird.im.common.Result;
import com.caibird.im.common.context.BaseContext;
import com.caibird.im.mapper.UserStickerMapper;
import com.caibird.im.pojo.entity.UserSticker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/stickers")
public class StickerController {

    private final UserStickerMapper userStickerMapper;

    /**
     * 查「我」收藏的所有表情
     */
    @GetMapping
    public Result<List<UserSticker>> list() {
        Long me = BaseContext.getCurrentId();
        List<UserSticker> list = userStickerMapper.selectList(
                new LambdaQueryWrapper<UserSticker>()
                        .eq(UserSticker::getUserId, me)
                        .orderByDesc(UserSticker::getCreatedAt)
        );
        return Result.success(list);
    }

    /**
     * 收藏一个表情（传 url）
     */
    @PostMapping
    public Result<UserSticker> add(@RequestBody UserSticker sticker) {
        Long me = BaseContext.getCurrentId();
        if (sticker == null || sticker.getUrl() == null || sticker.getUrl().isBlank()) {
            return Result.error("表情 url 不能为空");
        }
        UserSticker entity = UserSticker.builder()
                .userId(me)
                .url(sticker.getUrl())
                .build();
        userStickerMapper.insert(entity);
        return Result.success(entity);
    }

    /**
     * 删一个表情
     */
    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        Long me = BaseContext.getCurrentId();
        // 只删自己的，防止删别人的
        UserSticker sticker = userStickerMapper.selectById(id);
        if (sticker == null || !me.equals(sticker.getUserId())) {
            return Result.error("表情不存在或无权删除");
        }
        userStickerMapper.deleteById(id);
        return Result.success();
    }
}
