package com.caibird.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caibird.im.common.BizException;
import com.caibird.im.common.ErrorCode;
import com.caibird.im.mapper.UserMapper;
import com.caibird.im.pojo.dto.RegisterDTO;
import com.caibird.im.pojo.entity.User;
import com.caibird.im.pojo.vo.RegisterVO;
import com.caibird.im.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserMapper userMapper;

    /**
     * 新用户注册
     * @param registerdto
     * @return
     */
    @Override
    public RegisterVO register(RegisterDTO registerdto) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getAccount,registerdto.getAccount());
        User exist = userMapper.selectOne(wrapper);
        if (exist != null){
            throw new BizException(ErrorCode.ACCOUNT_EXISTS);
        }
        User user = new User();
        BeanUtils.copyProperties(registerdto,user);
        //BCrypt加密
        /** 造一个加密器*/
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        /** 把密码从明文覆盖成密文*/
        user.setPassword(encoder.encode(registerdto.getPassword()));

        userMapper.insert(user);
        RegisterVO vo = new RegisterVO(user.getId());
        return vo;
    }
}
