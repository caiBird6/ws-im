package com.caibird.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caibird.im.common.context.BaseContext;
import com.caibird.im.common.exception.BizException;
import com.caibird.im.common.enums.ErrorCode;
import com.caibird.im.mapper.UserMapper;
import com.caibird.im.pojo.dto.LoginDTO;
import com.caibird.im.pojo.dto.RegisterDTO;
import com.caibird.im.pojo.entity.User;
import com.caibird.im.pojo.vo.LoginVO;
import com.caibird.im.pojo.vo.RegisterVO;
import com.caibird.im.service.AuthService;
import com.caibird.im.service.TokenService;
import com.caibird.im.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final TokenService tokenService;
    /** 造一个加密器*/
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /**
     * 新用户注册
     * @param registerdto
     * @return
     */
    @Override
    public RegisterVO register(RegisterDTO registerdto) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        //账号比对
        wrapper.eq(User::getAccount,registerdto.getAccount());
        User exist = userMapper.selectOne(wrapper);
        if (exist != null){
            throw new BizException(ErrorCode.ACCOUNT_EXISTS);
        }
        User user = new User();
        BeanUtils.copyProperties(registerdto,user);
        //BCrypt加密
        /** 把密码从明文覆盖成密文*/
        user.setPassword(encoder.encode(registerdto.getPassword()));

        userMapper.insert(user);
        RegisterVO vo = new RegisterVO(user.getId());
        return vo;
    }

    /**
     * 用户登录
     * @param loginDTO
     * @return
     */
    @Override
    public LoginVO login(LoginDTO loginDTO) {


        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        //账号比对
        wrapper.eq(User::getAccount,loginDTO.getAccount());
        User exist = userMapper.selectOne(wrapper);
        //密码比对
        if (exist == null || !encoder.matches(loginDTO.getPassword(), exist.getPassword())) {
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }
        //登录成功后生成令牌
        String token = jwtUtil.generate(exist.getId(), exist.getAccount());
        tokenService.save(exist.getId(),token);
        LoginVO vo = new LoginVO(exist.getId(), exist.getAccount(), exist.getNickname(), exist.getAvatar(),token);
        return vo;
    }

    /**
     * 退出登录
     */
    @Override
    public void logout() {
        Long userId = BaseContext.getCurrentId();
        tokenService.remove(userId);
        log.info("用户 {} 退出登录", userId);
    }
}
