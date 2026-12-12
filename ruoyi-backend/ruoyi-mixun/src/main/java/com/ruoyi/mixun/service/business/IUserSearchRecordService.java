package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserSearchRecord;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
public interface IUserSearchRecordService extends IService<UserSearchRecord> {

    public String querySearchHistory(Long uid);

    public void deleteSearchHistory(Long uid);

    public void addSearchHistory(Long uid,String content);

}
