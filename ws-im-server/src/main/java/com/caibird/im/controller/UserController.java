package com.caibird.im.controller;

import com.caibird.im.common.Result;
import com.caibird.im.common.context.BaseContext;
import com.caibird.im.pojo.dto.PasswordDTO;
import com.caibird.im.pojo.dto.UserDTO;
import com.caibird.im.pojo.dto.UserSearchDTO;
import com.caibird.im.pojo.vo.UserSearchVO;
import com.caibird.im.pojo.vo.UserVO;
import com.caibird.im.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    /**
     * 当前用户
     * @return
     */
    @GetMapping("/me")
    public Result<UserVO> user(){
        UserVO vo = userService.user();
        log.info("当前用户,vo: {}",vo);
        return Result.success(vo);
    }

    /**
     * 修改资料
     * @return
     */
    @PutMapping("/me")
    public Result<UserVO> update(@RequestBody UserDTO userDTO){
        log.info("修改资料: {}",userDTO);
        UserVO vo = userService.update(userDTO);
        return Result.success(vo);
    }

    /**
     * 修改密码
     * @param passwordDTO
     * @return
     */
    @PutMapping("/me/password")
    public Result updatePassword(@RequestBody PasswordDTO passwordDTO){
        Long userId = BaseContext.getCurrentId();
        log.info("用户:{} 修改密码",userId);
        userService.updatePassword(passwordDTO);
        return Result.success();
    }

    /**
     * 搜索用户
     * @param userSearchDTO
     * @return
     */
    @GetMapping
    public Result<List<UserSearchVO>> searchUsers(UserSearchDTO userSearchDTO){
        log.info("搜索用户: {}",userSearchDTO);
        List<UserSearchVO> users = userService.searchUsers(userSearchDTO);
        return Result.success(users);
    }

    /**
     * 资料卡展示
     * @param id
     * @return
     */
    @GetMapping("/{id}")
    public Result<UserVO> detail(@PathVariable Long id) {
        UserVO vo = userService.detail(id);
        log.info("资料卡展示,vo: {}",vo);
        return Result.success(vo);
    }

}
