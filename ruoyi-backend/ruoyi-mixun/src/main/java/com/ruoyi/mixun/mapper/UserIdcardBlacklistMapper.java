package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserIdcardBlacklist;

import java.util.List;

/**
 * 封禁身份证Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-17
 */
public interface UserIdcardBlacklistMapper extends BaseMapper<UserIdcardBlacklist> {
    /**
     * 查询封禁身份证
     *
     * @param id 封禁身份证ID
     * @return 封禁身份证
     */
    public UserIdcardBlacklist selectUserIdcardBlacklistById(Long id);

    /**
     * 查询封禁身份证列表
     *
     * @param userIdcardBlacklist 封禁身份证
     * @return 封禁身份证集合
     */
    public List<UserIdcardBlacklist> selectUserIdcardBlacklistList(UserIdcardBlacklist userIdcardBlacklist);


    /**
     * 新增封禁身份证
     *
     * @param userIdcardBlacklist 封禁身份证
     * @return 结果
     */
    public int insertUserIdcardBlacklist(UserIdcardBlacklist userIdcardBlacklist);

    /**
     * 修改封禁身份证
     *
     * @param userIdcardBlacklist 封禁身份证
     * @return 结果
     */
    public int updateUserIdcardBlacklist(UserIdcardBlacklist userIdcardBlacklist);

    /**
     * 删除封禁身份证
     *
     * @param id 封禁身份证ID
     * @return 结果
     */
    public int deleteUserIdcardBlacklistById(Long id);

    /**
     * 批量删除封禁身份证
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteUserIdcardBlacklistByIds(Long[] ids);

}
