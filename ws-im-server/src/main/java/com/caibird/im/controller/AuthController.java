package com.caibird.im.controller;

import com.caibird.im.common.Result;
import com.caibird.im.common.context.BaseContext;
import com.caibird.im.pojo.dto.LoginDTO;
import com.caibird.im.pojo.dto.RegisterDTO;
import com.caibird.im.pojo.vo.LoginVO;
import com.caibird.im.pojo.vo.RegisterVO;
import com.caibird.im.service.AuthService;
import com.caibird.im.service.TokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.beans.beancontext.BeanContext;


@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authservice;

    /**
     * 新用户注册
     * @param registerdto
     * @return
     */
    @PostMapping("/register")
    public Result<RegisterVO> register(@Valid @RequestBody RegisterDTO registerdto){
        log.info("新用户注册: {}",registerdto.getAccount());
        RegisterVO vo = authservice.register(registerdto);
        return Result.success(vo);
    }

    /**
     * 用户登录
     * @param loginDTO
     * @return
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO loginDTO){
        log.info("用户登录: {}",loginDTO.getAccount());
        LoginVO vo = authservice.login(loginDTO);
        return Result.success(vo);
    }

    /**
     * 用户退出登录
     * @return
     */
    @PostMapping("/logout")
    public Result<Void> logout(){
        authservice.logout();
        return Result.success();
    }
}
