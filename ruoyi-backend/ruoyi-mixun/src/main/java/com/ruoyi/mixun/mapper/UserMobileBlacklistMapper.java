package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserMobileBlacklist;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 手机黑名单Mapper接口
 * 
 * @author ruoyi
 * @date 2021-08-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Repository("com.ruoyi.mixun.mapper.UserMobileBlacklistMapper")
public interface UserMobileBlacklistMapper extends BaseMapper<UserMobileBlacklist>
{
    /**
     * 查询手机黑名单
     * 
     * @param id 手机黑名单ID
     * @return 手机黑名单
     */
    public UserMobileBlacklist selectMobileBlacklistById(Long id);

    /**
     * 查询手机黑名单列表
     * 
     * @param mobileBlacklist 手机黑名单
     * @return 手机黑名单集合
     */
    public List<UserMobileBlacklist> selectMobileBlacklistList(UserMobileBlacklist mobileBlacklist);

    /**
     * 新增手机黑名单
     * 
     * @param mobileBlacklist 手机黑名单
     * @return 结果
     */
    public int insertMobileBlacklist(UserMobileBlacklist mobileBlacklist);

    /**
     * 修改手机黑名单
     * 
     * @param mobileBlacklist 手机黑名单
     * @return 结果
     */
    public int updateMobileBlacklist(UserMobileBlacklist mobileBlacklist);

    /**
     * 删除手机黑名单
     * 
     * @param id 手机黑名单ID
     * @return 结果
     */
    public int deleteMobileBlacklistById(Long id);

    /**
     * 批量删除手机黑名单
     * 
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteMobileBlacklistByIds(Long[] ids);
}
