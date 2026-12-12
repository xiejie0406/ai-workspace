package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserTiktokInfo;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 抖音授权登录数据 Mapper 接口
 * </p>
 *
 * @author
 * @since 2022-08-17
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Repository("com.ruoyi.mixun.mapper.UserTiktokInfoMapper")
public interface UserTiktokInfoMapper extends BaseMapper<UserTiktokInfo> {

}
