package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.UserContactBook;
import com.ruoyi.mixun.mapper.UserContactBookMapper;
import com.ruoyi.mixun.service.business.IUserContactBookService;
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
@Service("com.ruoyi.mixun.service.business.impl.UserContactBookServiceImpl")
public class UserContactBookServiceImpl extends ServiceImpl<UserContactBookMapper, UserContactBook> implements IUserContactBookService {

}
