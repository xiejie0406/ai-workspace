package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.EnrollRecord;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-20
 */
public interface EnrollRecordDao extends IService<EnrollRecord> {

    boolean insert(EnrollRecord enrollRecord);

    boolean isExist(Long uid, String date);
}
