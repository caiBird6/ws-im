package com.caibird.im.service;

import com.caibird.im.pojo.dto.LoginDTO;
import com.caibird.im.pojo.dto.RegisterDTO;
import com.caibird.im.pojo.vo.LoginVO;
import com.caibird.im.pojo.vo.RegisterVO;

public interface AuthService {
    /**
     * 新用户注册
     * @param registerdto
     * @return
     */
    RegisterVO register(RegisterDTO registerdto);

    /**
     * 用户登录
     * @param loginDTO
     * @return
     */
    LoginVO login(LoginDTO loginDTO);

    /**
     * 退出登录(单端登录)
     */
    void logout();
}
