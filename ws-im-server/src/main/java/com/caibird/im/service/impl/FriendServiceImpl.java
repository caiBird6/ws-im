package com.caibird.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caibird.im.common.enums.ErrorCode;
import com.caibird.im.common.context.BaseContext;
import com.caibird.im.common.enums.Request;
import com.caibird.im.common.exception.BizException;
import com.caibird.im.mapper.FriendRequestMapper;
import com.caibird.im.mapper.FriendShipMapper;
import com.caibird.im.mapper.UserMapper;
import com.caibird.im.pojo.dto.HandleRequestDTO;
import com.caibird.im.pojo.dto.RequestsDTO;
import com.caibird.im.pojo.entity.FriendRequest;
import com.caibird.im.pojo.entity.Friendship;
import com.caibird.im.pojo.entity.User;
import com.caibird.im.pojo.vo.FriendsVO;
import com.caibird.im.pojo.vo.RequestVO;
import com.caibird.im.pojo.vo.UserBriefVO;
import com.caibird.im.service.FriendService;
import com.caibird.im.util.WsPushUtil;
import com.caibird.im.ws.WsSessionManager;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;



@Service
@RequiredArgsConstructor
public class FriendServiceImpl implements FriendService {
    private final FriendRequestMapper requestMapper;
    private final UserMapper userMapper;
    private final FriendShipMapper friendShipMapper;
    private final WsPushUtil wsPushUtil;
    private final WsSessionManager wsSessionManager;

    /**
     * 申请好友
     *
     * @param requestsDTO
     * @return
     */
    @Override
    public RequestVO requests(RequestsDTO requestsDTO) {
        Long fromId = BaseContext.getCurrentId();
        //判断前端参数是否为空
        if (requestsDTO.getToUserId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        //不能添加自己为好友
        if (fromId.equals(requestsDTO.getToUserId())) {
            throw new BizException(ErrorCode.CANNOT_ADD_SELF);
        }
        //添加用户必须存在
        User user = userMapper.selectById(requestsDTO.getToUserId());
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        //已是好友不能重复添加
        Long isFriend = friendShipMapper.selectCount(
                new LambdaQueryWrapper<Friendship>()
                        .eq(Friendship::getUserId, fromId)
                        .eq(Friendship::getFriendId, requestsDTO.getToUserId())
        );
        if (isFriend > 0) {
            throw new BizException(ErrorCode.ALREADY_FRIEND);
        }

        //不能重复添加
        Long pending = requestMapper.selectCount(
                new LambdaQueryWrapper<FriendRequest>()
                        .eq(FriendRequest::getFromId, fromId)
                        .eq(FriendRequest::getToId, requestsDTO.getToUserId())
                        .eq(FriendRequest::getStatus, Request.PENDING.name())
        );
        if (pending > 0) {
            throw new BizException(ErrorCode.FRIEND_REQUEST_PENDING);
        }
        FriendRequest request = FriendRequest.builder()
                .fromId(fromId)
                .toId(requestsDTO.getToUserId())
                .message(requestsDTO.getMessage())
                .build();
        requestMapper.insert(request);
        //推送
        wsPushUtil.pushRequest(requestsDTO.getToUserId(),
                "FRIEND_REQUEST",
                Map.of("requestId", request.getId()));
        //返回vo
        RequestVO vo = new RequestVO();
        vo.setId(request.getId());
        return vo;
    }

    /**
     * 收到申请
     *
     * @return
     */
    @Override
    public List<RequestVO> list() {
        //查询库中"我"收到的申请
        Long me = BaseContext.getCurrentId();
        LambdaQueryWrapper<FriendRequest> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FriendRequest::getToId, me)
                .eq(FriendRequest::getStatus, Request.PENDING.name())
                .orderByDesc(FriendRequest::getCreatedAt);
        List<FriendRequest> requests = requestMapper.selectList(wrapper);
        //无人申请
        if (requests.isEmpty()) {
            return new ArrayList<>();
        }
        //收集发送人id,一次性查库
        List<Long> ids = new ArrayList<>();
        for (FriendRequest request : requests) {
            ids.add(request.getFromId());
        }
        List<User> users = userMapper.selectByIds(ids);
        Map<Long, User> userMap = new HashMap<>();
        for (User user : users) {
            userMap.put(user.getId(), user);
        }

        //封装到VO,返回前端
        List<RequestVO> vos = new ArrayList<>();
        for (FriendRequest request : requests) {
            RequestVO vo = new RequestVO();
            vo.setId(request.getId());
            vo.setMessage(request.getMessage());
            vo.setCreatedAt(request.getCreatedAt());
            vo.setStatus(request.getStatus());
            //从 userMap 取出 fromId 对应的 User
            User user = userMap.get(request.getFromId());
            if (user == null) {
                continue;
            }
            UserBriefVO briefVO = new UserBriefVO();
            BeanUtils.copyProperties(user, briefVO);
            briefVO.setUserId(user.getId());
            vo.setFromUser(briefVO);
            vos.add(vo);
        }
        return vos;
    }

    /**
     * 同意 / 拒绝申请
     *
     * @param dto
     */
    @Transactional
    @Override
    public void action(Long id, HandleRequestDTO dto) {
        Long me = BaseContext.getCurrentId();
        FriendRequest request = requestMapper.selectById(id);
        //是否为空
        if (request == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        //是否是"我"的申请
        if (!request.getToId().equals(me)) {
            throw new BizException(ErrorCode.NO_PERMISSION_TO_HANDLE);
        }
        //是否是待同意/拒绝
        if (!Request.PENDING.name().equals(request.getStatus())) {
            throw new BizException(ErrorCode.REQUEST_ALREADY_HANDLED);
        }
        //设置状态  三元运算符: 条件 ? 成立时的值 : 不成立时的值
        request.setStatus(Request.ACCEPT.name().equals(dto.getAction()) ? Request.ACCEPTED.name() : Request.REJECTED.name());
        request.setHandledAt(LocalDateTime.now());
        requestMapper.updateById(request);
        //同意后插入好友表
        if (Request.ACCEPT.name().equals(dto.getAction())) {
            //插入两条,代表双向关系
            Friendship fromShip = new Friendship();
            Friendship toShip = new Friendship();
            fromShip.setUserId(request.getFromId());
            fromShip.setFriendId(request.getToId());
            toShip.setUserId(request.getToId());
            toShip.setFriendId(request.getFromId());
            friendShipMapper.insert(fromShip);
            friendShipMapper.insert(toShip);
            //推送
            wsPushUtil.pushRequest(request.getFromId()
                    ,"FRIEND_ACCEPTED",
                    Map.of("requestId",request.getId()));
        }
    }
    /**
     * 好友列表
     *
     * @return
     */
    @Override
    public List<FriendsVO> friendlist() {
        //在库中查询自己的好友关系
        Long me = BaseContext.getCurrentId();
        LambdaQueryWrapper<Friendship> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Friendship::getUserId, me);
        List<Friendship> friends = friendShipMapper.selectList(wrapper);
        //判断是否好友为空
        if (friends.isEmpty()) {
            return new ArrayList<>();
        }
        //收集好友id
        List<Long> ids = new ArrayList<>();
        //遍历friends,拿出好友id,
        for (Friendship friend : friends) {
            ids.add(friend.getFriendId());
        }
        //根据id查询好友信息
        List<User> users = userMapper.selectByIds(ids);
        //将好友信息封装到VO返回给前端
        List<FriendsVO> vos = new ArrayList<>();
        for (User user : users) {
            FriendsVO vo = new FriendsVO();
            vo.setUserId(user.getId());
            vo.setAvatar(user.getAvatar());
            vo.setNickname(user.getNickname());
            LocalDateTime last = wsSessionManager.getLastActiveAt(user.getId());
            vo.setLastActiveAt(last != null ? last.toString() : null);
            vo.setOnline(wsSessionManager.isOnline(user.getId()));
            vos.add(vo);
        }
        return vos;
    }

    /**
     * 删除好友
     * @param friendId
     */
    @Transactional
    @Override
    public void delete(Long friendId) {
        Long me = BaseContext.getCurrentId();
        //删「我 → 对方」这条
        friendShipMapper.delete(new LambdaQueryWrapper<Friendship>()
                .eq(Friendship::getUserId, me)
                .eq(Friendship::getFriendId, friendId));
        //删「对方 → 我」这条
        friendShipMapper.delete(new LambdaQueryWrapper<Friendship>()
                .eq(Friendship::getUserId, friendId)
                .eq(Friendship::getFriendId, me));
        wsPushUtil.pushRequest(friendId,"FRIEND_DELETE"
                ,Map.of());
    }
}

