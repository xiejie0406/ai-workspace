package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserExtInfo;
import org.springframework.stereotype.Repository;

@com.ruoyi.mixun.integration.MixunEnabled

@Repository("com.ruoyi.mixun.mapper.UserExtInfoMapper")
public interface UserExtInfoMapper extends BaseMapper<UserExtInfo> {
}
