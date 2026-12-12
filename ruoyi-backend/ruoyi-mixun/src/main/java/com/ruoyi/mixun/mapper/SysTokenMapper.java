package com.ruoyi.mixun.mapper;

import java.util.List;
import java.util.Map;

import com.ruoyi.mixun.model.SysToken;

/**
 * 小程序信息Mapper接口
 *
 * @author ruoyi
 * @date 2022-11-28
 */
public interface SysTokenMapper
{
    /**
     * 查询小程序信息
     *
     * @param id 小程序信息主键
     * @return 小程序信息
     */
    public SysToken selectSysTokenById(Long id);

    /**
     * 查询小程序信息列表
     *
     * @param sysToken 小程序信息
     * @return 小程序信息集合
     */
    public List<SysToken> selectSysTokenList(SysToken sysToken);

    /**
     * 新增小程序信息
     *
     * @param sysToken 小程序信息
     * @return 结果
     */
    public int insertSysToken(SysToken sysToken);

    /**
     * 修改小程序信息
     *
     * @param sysToken 小程序信息
     * @return 结果
     */
    public int updateSysToken(SysToken sysToken);

    /**
     * 删除小程序信息
     *
     * @param id 小程序信息主键
     * @return 结果
     */
    public int deleteSysTokenById(Long id);

    /**
     * 批量删除小程序信息
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteSysTokenByIds(Long[] ids);

    Map<String, Object> getToken();

    int updateToken(SysToken accessToken);
}
