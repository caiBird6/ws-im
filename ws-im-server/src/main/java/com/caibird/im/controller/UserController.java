package com.caibird.im.controller;

import com.caibird.im.common.exception.BizException;
import com.caibird.im.common.ErrorCode;
import com.caibird.im.common.Result;
import com.caibird.im.mapper.UserMapper;
import com.caibird.im.pojo.entity.User;
import com.caibird.im.util.AliOssUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@Slf4j
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final AliOssUtil aliOssUtil;
    private final UserMapper userMapper;
    /**
     * 文件上传
     * @param file
     * @param userId
     * @return
     */
    @PostMapping("/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file,
                                       @RequestParam("userId") Long userId) {
        log.info("用户:{} 开始上传文件...",userId);
        if (file == null || file.isEmpty()){
            throw new BizException(ErrorCode.FILE_EMPTY);
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            log.error("读取上传文件失败", e);
            throw new BizException(ErrorCode.FILE_READ_FAILED);
        }
        //原始文件名
        String original = file.getOriginalFilename();
        //文件类型
        String ext = original.substring(original.lastIndexOf("."));
        //拼接文件名
        String objectName = UUID.randomUUID() + ext;
        String url = aliOssUtil.upload(bytes, objectName);
        //将url写回数据库
        User user = User.builder()
                .id(userId)
                .avatar(url)
                .build();
        userMapper.updateById(user);
        return Result.success(url);
    }
}

