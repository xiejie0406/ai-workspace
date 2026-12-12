package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.ChatGroup;
import com.ruoyi.mixun.model.ChatGroupUser;
import com.ruoyi.mixun.dto.business.GroupchatDetails;
import com.ruoyi.mixun.vo.business.ChatGroupSearchParam;

import java.util.List;

public interface IChatGroupService extends IService<ChatGroup> {


    public boolean quitGroup(ChatGroupUser chatGroupUser);

    public boolean updateGroupUserRemark(ChatGroupUser chatGroupUser);

    public ChatGroupUser selectGroupUserByUidAndGroupId(ChatGroupUser chatGroupUser);

    public boolean updateGroupUserNameInGroup(ChatGroupUser chatGroupUser);

    public boolean inviteUserToGroup(List<Long> uidList,Long groupId);

    public String kickOutUserList(ChatGroupUser groupUser, List<Long> uidList);

    public List<ChatGroup> getMyGroupList(Long uidBy);

//    GroupchatDetails GroupchatDetails(Long id);

    GroupchatDetails AllGroupMembers(ChatGroupSearchParam param,Long uidBy);


    int InspectionAuthority(Long uid, Long id);

    GroupchatDetails AllGroupMembersSearch(ChatGroupSearchParam param,Long uidBy);
}
