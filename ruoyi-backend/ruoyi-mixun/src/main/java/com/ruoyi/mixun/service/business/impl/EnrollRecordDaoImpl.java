package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.EnrollRecord;
import com.ruoyi.mixun.mapper.EnrollRecordMapper;
import com.ruoyi.mixun.service.business.EnrollRecordDao;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-20
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.EnrollRecordDaoImpl")
public class EnrollRecordDaoImpl extends ServiceImpl<EnrollRecordMapper, EnrollRecord> implements EnrollRecordDao {

    @Override
    public boolean insert(EnrollRecord enrollRecord) {
        return this.baseMapper.insert(enrollRecord) > 0;
    }

    @Override
    public boolean isExist(Long uid, String date) {
        return this.lambdaQuery()
                .eq(EnrollRecord::getUid, uid)
                .eq(EnrollRecord::getDate, date)
                .exists();
    }
}
