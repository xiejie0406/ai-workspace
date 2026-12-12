package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.ChatGroup;

import java.util.List;

public interface ChatGroupMapper extends BaseMapper<ChatGroup> {

    List<ChatGroup> selectMyGroupListByUid(Long uidBy);

}
