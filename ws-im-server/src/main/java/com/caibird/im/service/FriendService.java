package com.caibird.im.service;

import com.caibird.im.pojo.dto.HandleRequestDTO;
import com.caibird.im.pojo.dto.RequestsDTO;
import com.caibird.im.pojo.vo.FriendsVO;
import com.caibird.im.pojo.vo.RequestVO;

import java.util.List;

public interface FriendService{
    /**
     * 申请好友
     * @param requestsDTO
     * @return
     */
    RequestVO requests(RequestsDTO requestsDTO);

    /**
     * 收到申请
     * @return
     */
    List<RequestVO> list();

    /**
     * 同意 / 拒绝申请
     * @param id
     * @param dto
     */
    void action(Long id, HandleRequestDTO dto);

    /**
     * 好友列表
     * @return
     */
    List<FriendsVO> friendlist();

    /**
     * 删除好友
     * @param userId
     */
    void delete(Long userId);
}
