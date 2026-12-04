package com.caibird.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caibird.im.common.enums.ErrorCode;
import com.caibird.im.common.context.BaseContext;
import com.caibird.im.common.exception.BizException;
import com.caibird.im.mapper.FriendShipMapper;
import com.caibird.im.mapper.UserMapper;
import com.caibird.im.pojo.dto.PasswordDTO;
import com.caibird.im.pojo.dto.UserDTO;
import com.caibird.im.pojo.dto.UserSearchDTO;
import com.caibird.im.pojo.entity.Friendship;
import com.caibird.im.pojo.entity.User;
import com.caibird.im.pojo.vo.UserSearchVO;
import com.caibird.im.pojo.vo.UserVO;
import com.caibird.im.service.TokenService;
import com.caibird.im.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final TokenService tokenService;
    private final FriendShipMapper friendShipMapper;

    /**
     * 造一个加密器
     */
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /**
     * 查询当前用户
     *
     * @return
     */
    @Override
    public UserVO user() {
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.selectById(userId);
        UserVO vo = new UserVO();
        vo.setUserId(user.getId());
        BeanUtils.copyProperties(user,vo);
        return vo;
    }

    /**
     * 修改资料
     *
     * @param userDTO
     * @return
     */
    @Override
    public UserVO update(UserDTO userDTO) {
        Long userId = BaseContext.getCurrentId();
        User user = new User();
        user.setId(userId);
        BeanUtils.copyProperties(userDTO, user);
        userMapper.updateById(user);
        UserVO vo = UserVO.builder()
                .userId(userId)
                .nickname(user.getNickname())
                .signature(user.getSignature())
                .region(user.getRegion())
                .build();
        return vo;
    }

    /**
     * 修改密码
     *
     * @param passwordDTO
     */
    @Override
    public void updatePassword(PasswordDTO passwordDTO) {
        Long userId = BaseContext.getCurrentId();

        User exist = userMapper.selectById(userId);
        //密码比对
        if (exist == null || !encoder.matches(passwordDTO.getOldPassword(), exist.getPassword())) {
            throw new BizException(ErrorCode.WRONG_OLD_PASSWORD);
        }
        User user = User.builder()
                .id(userId)
                /** 把密码从明文覆盖成密文*/
                .password(encoder.encode(passwordDTO.getNewPassword()))
                .build();
        userMapper.updateById(user);
        //密码修改成功后划掉旧token
        tokenService.remove(userId);
    }

    /**
     * 搜索用户
     *
     * @param userSearchDTO
     * @return
     */
    @Override
    public List<UserSearchVO> searchUsers(UserSearchDTO userSearchDTO) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.eq(User::getAccount,userSearchDTO.getKeyword())
                .or()
                .like(User::getNickname,userSearchDTO.getKeyword()))
                .ne(User::getId, BaseContext.getCurrentId());
        List<User> users = userMapper.selectList(wrapper);

        List<UserSearchVO> vos = new ArrayList<>();
        for (User user : users) {
                UserSearchVO vo = new UserSearchVO();
                vo.setUserId(user.getId());
                vo.setNickname(user.getNickname());
                vo.setAccount(user.getAccount());
                vo.setAvatar(user.getAvatar());
                vos.add(vo);
        }
        return vos;
    }

    /**
     * 资料卡展示
     * @param id
     * @return
     */
    @Override
    public UserVO detail(Long id) {
        User user = userMapper.selectById(id);
        UserVO vo = new UserVO();
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        vo.setUserId(user.getId());
        Long me = BaseContext.getCurrentId();
        Friendship f = friendShipMapper.selectOne(
                new LambdaQueryWrapper<Friendship>()
                        .eq(Friendship::getUserId, me)
                        .eq(Friendship::getFriendId, id)
        );
        vo.setIsFriend(f != null);
        vo.setFriendSince(f != null ? f.getCreatedAt() : null);
        BeanUtils.copyProperties(user,vo);
        return vo;
    }
}
