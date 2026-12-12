package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.UserMessageLikes;
import com.ruoyi.mixun.mapper.UserMessageLikesMapper;
import com.ruoyi.mixun.service.business.IUserMessageLikesService;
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
@Service("com.ruoyi.mixun.service.business.impl.UserMessageLikesServiceImpl")
public class UserMessageLikesServiceImpl extends ServiceImpl<UserMessageLikesMapper, UserMessageLikes> implements IUserMessageLikesService {

}
