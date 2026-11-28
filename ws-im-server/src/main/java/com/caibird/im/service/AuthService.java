package com.caibird.im.service;

import com.caibird.im.pojo.dto.RegisterDTO;
import com.caibird.im.pojo.vo.RegisterVO;

public interface AuthService {
    RegisterVO register(RegisterDTO registerdto);
}
