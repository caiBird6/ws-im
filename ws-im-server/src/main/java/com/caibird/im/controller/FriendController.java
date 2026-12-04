package com.caibird.im.controller;

import com.caibird.im.common.Result;
import com.caibird.im.pojo.dto.HandleRequestDTO;
import com.caibird.im.pojo.dto.RequestsDTO;
import com.caibird.im.pojo.vo.FriendsVO;
import com.caibird.im.pojo.vo.RequestVO;
import com.caibird.im.service.FriendService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/friends")
@RequiredArgsConstructor
public class FriendController {
    private final FriendService friendService;

    /**
     * 申请好友
     * @param requestsDTO
     * @return
     */
    @PostMapping("/requests")
    public Result<RequestVO> requests(@RequestBody @NonNull RequestsDTO requestsDTO){
        log.info("申请好友,用户{}: {}",requestsDTO.getToUserId(),requestsDTO.getMessage());
        RequestVO vo = friendService.requests(requestsDTO);
        return Result.success(vo);
    }

    /**
     * 收到的申请
     * @return
     */
    @GetMapping("/requests")
    public Result<List<RequestVO>> list() {
        log.info("收到好友申请");
        return Result.success(friendService.list());
    }

    /**
     * 同意 / 拒绝申请
     * @param dto
     * @return
     */
    @PutMapping("/requests/{id}")
    public Result<Void> action(@PathVariable Long id , @RequestBody HandleRequestDTO dto){
        log.info("接受 or 拒绝 : {}",dto);
        friendService.action(id,dto);
        return Result.success();
    }

    /**
     * 好友列表
     * @return
     */
    @GetMapping
    public Result<List<FriendsVO>> friendList(){
        List<FriendsVO> vos = friendService.friendlist();
        return Result.success(vos);
    }

    /**
     * 删除好友
     * @param friendId
     * @return
     */
    @DeleteMapping("/{friendId}")
    public Result<Void> delete(@PathVariable Long friendId){
        log.info("删除好友: {}",friendId);
        friendService.delete(friendId);
        return Result.success();
    }
}
