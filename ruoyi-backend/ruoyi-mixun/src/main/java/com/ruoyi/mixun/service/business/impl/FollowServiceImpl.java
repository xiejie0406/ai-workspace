package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.Follow;
import com.ruoyi.mixun.mapper.FollowMapper;
import com.ruoyi.mixun.service.business.IFollowService;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.FollowServiceImpl")
public class FollowServiceImpl extends ServiceImpl<FollowMapper, Follow> implements IFollowService {

}
