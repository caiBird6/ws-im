package com.caibird.im.controller;

import com.caibird.im.common.Result;
import com.caibird.im.pojo.dto.RegisterDTO;
import com.caibird.im.pojo.entity.User;
import com.caibird.im.pojo.vo.RegisterVO;
import com.caibird.im.service.AuthService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/auth")
public class AuthController {
    @Autowired
    private AuthService service;

    @PostMapping("/register")
    public Result<RegisterVO> register(@Valid @RequestBody RegisterDTO registerdto){
        log.info("新用户注册: {}",registerdto.getAccount());
        RegisterVO vo = service.register(registerdto);
        return Result.success(vo);
    }
}
