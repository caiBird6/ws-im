package com.caibird.im.service;

import com.caibird.im.pojo.dto.PasswordDTO;
import com.caibird.im.pojo.dto.UserDTO;
import com.caibird.im.pojo.dto.UserSearchDTO;
import com.caibird.im.pojo.vo.UserSearchVO;
import com.caibird.im.pojo.vo.UserVO;

import java.util.List;

public interface UserService {
    /**
     * 当前用户
     * @return
     */
    UserVO user();

    /**
     * 修改资料
     * @param userDTO
     * @return
     */
    UserVO update(UserDTO userDTO);

    /**
     * 修改密码
     * @param passwordDTO
     */
    void updatePassword(PasswordDTO passwordDTO);

    /**
     * 搜索用户
     * @param userSearchDTO
     * @return
     */
    List<UserSearchVO> searchUsers(UserSearchDTO userSearchDTO);

    /**
     * 资料卡展示
     * @param id
     * @return
     */
    UserVO detail(Long id);
}
