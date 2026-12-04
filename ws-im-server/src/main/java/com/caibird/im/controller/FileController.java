package com.caibird.im.controller;

import com.caibird.im.common.Result;
import com.caibird.im.common.context.BaseContext;
import com.caibird.im.common.enums.ErrorCode;
import com.caibird.im.common.exception.BizException;
import com.caibird.im.mapper.UserMapper;
import com.caibird.im.pojo.entity.User;
import com.caibird.im.util.AliOssUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@RestController
@Slf4j
@RequiredArgsConstructor
public class FileController {

    /** 单文件上限 10MB */
    private static final long MAX_SIZE = 10 * 1024 * 1024L;

    /** 允许的扩展名：图片 / 音频 / 少量文档。不在名单里的一律拒绝 */
    private static final Set<String> ALLOWED_EXT = Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp",
            ".m4a", ".mp3", ".aac", ".amr", ".ogg", ".wav", ".webm",
            ".pdf", ".txt", ".zip"
    );

    private final AliOssUtil aliOssUtil;
    private final UserMapper userMapper;

    /**
     * 通用上传：只管把文件存进 OSS 并返回 URL，不碰任何业务表。
     * <p>
     * 头像、聊天图片、语音都走这里 —— 传上来之后这个 URL 用来做什么，由调用方决定。
     * 上传和业务解耦，以后加「发文件」也不用再写接口。
     */
    @PostMapping("/files")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        Long me = BaseContext.getCurrentId();
        log.info("用户 {} 上传文件 {}", me, file == null ? null : file.getOriginalFilename());
        return Result.success(store(file));
    }

    /**
     * 头像上传：传上去之后顺手写回 user.avatar。
     * <p>
     * 用户 id 从 token 取，不接受前端传参 —— 否则谁都能改别人的头像。
     */
    @PostMapping("/files/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        Long me = BaseContext.getCurrentId();
        String url = store(file);
        userMapper.updateById(User.builder().id(me).avatar(url).build());
        return Result.success(url);
    }

    /** 校验大小和类型，然后上传，返回可访问的 URL */
    private String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.FILE_EMPTY);
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(ErrorCode.FILE_TOO_LARGE);
        }

        // 取扩展名。没有点号时 dot 为 -1，substring 会越界，这里先挡一道
        String original = file.getOriginalFilename();
        int dot = original == null ? -1 : original.lastIndexOf('.');
        String ext = dot >= 0 ? original.substring(dot).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            log.error("读取上传文件失败", e);
            throw new BizException(ErrorCode.FILE_READ_FAILED);
        }

        return aliOssUtil.upload(bytes, UUID.randomUUID() + ext);
    }
}
