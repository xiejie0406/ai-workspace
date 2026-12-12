package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.UserEnroll;
import com.ruoyi.mixun.mapper.UserEnrollMapper;
import com.ruoyi.mixun.service.business.UserEnrollDao;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author sueyoung
 * @since 2022-09-28
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.UserEnrollDaoImpl")
public class UserEnrollDaoImpl extends ServiceImpl<UserEnrollMapper, UserEnroll> implements UserEnrollDao {

    private static final Integer RETRY_COUNT = 3;

    @Override
    public UserEnroll getByUid(Long uid) {
//        根据Uid 获取 UserEnroll
        return this.lambdaQuery().eq(UserEnroll::getUid, uid).one();
    }


    @Override
    public boolean insert(UserEnroll userEnroll) {
        return this.baseMapper.insert(userEnroll) > 0;
    }

    @Override
    public boolean update(UserEnroll userEnroll, String lastEnrollDate) {
        return this.lambdaUpdate()
                .eq(UserEnroll::getUid, userEnroll.getUid())
                .eq(UserEnroll::getLastEnrollDate, userEnroll.getLastEnrollDate())
                .set(UserEnroll::getEnrollCount, userEnroll.getEnrollCount())
                .set(UserEnroll::getTotalAward, userEnroll.getTotalAward())
                .set(UserEnroll::getLastEnrollDate, lastEnrollDate)
                .update();
    }
}
