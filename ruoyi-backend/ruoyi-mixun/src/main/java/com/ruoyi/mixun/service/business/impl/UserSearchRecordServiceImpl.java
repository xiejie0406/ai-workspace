package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.UserSearchRecord;
import com.ruoyi.mixun.mapper.UserSearchRecordMapper;
import com.ruoyi.mixun.service.business.IUserSearchRecordService;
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
@Service("com.ruoyi.mixun.service.business.impl.UserSearchRecordServiceImpl")
public class UserSearchRecordServiceImpl extends ServiceImpl<UserSearchRecordMapper, UserSearchRecord> implements IUserSearchRecordService {

    @Override
    public String querySearchHistory(Long uid) {
        return "";
    }

    @Override
    public void deleteSearchHistory(Long uid) {

    }

    @Override
    public void addSearchHistory(Long uid,String content) {

    }
}
