package com.ruoyi.mixun.service.business.impl;

import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.SysToken;
import com.ruoyi.mixun.mapper.SysTokenMapper;
import com.ruoyi.mixun.service.business.ISysTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 小程序信息Service业务层处理
 *
 * @author ruoyi
 * @date 2022-11-28
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.SysTokenServiceImpl")
public class SysTokenServiceImpl implements ISysTokenService
{
    @Autowired
    private SysTokenMapper sysTokenMapper;

    /**
     * 查询小程序信息
     *
     * @param id 小程序信息主键
     * @return 小程序信息
     */
    @Override
    public SysToken selectSysTokenById(Long id)
    {
        return sysTokenMapper.selectSysTokenById(id);
    }

    /**
     * 查询小程序信息列表
     *
     * @param sysToken 小程序信息
     * @return 小程序信息
     */
    @Override
    public List<SysToken> selectSysTokenList(SysToken sysToken)
    {
        return sysTokenMapper.selectSysTokenList(sysToken);
    }

    /**
     * 新增小程序信息
     *
     * @param sysToken 小程序信息
     * @return 结果
     */
    @Override
    public int insertSysToken(SysToken sysToken)
    {
        return sysTokenMapper.insertSysToken(sysToken);
    }

    /**
     * 修改小程序信息
     *
     * @param sysToken 小程序信息
     * @return 结果
     */
    @Override
    public int updateSysToken(SysToken sysToken)
    {
//        sysToken.setUpdateTime(DateUtils.getNowDate());
        return sysTokenMapper.updateSysToken(sysToken);
    }

    /**
     * 批量删除小程序信息
     *
     * @param ids 需要删除的小程序信息主键
     * @return 结果
     */
    @Override
    public int deleteSysTokenByIds(Long[] ids)
    {
        return sysTokenMapper.deleteSysTokenByIds(ids);
    }

    /**
     * 删除小程序信息信息
     *
     * @param id 小程序信息主键
     * @return 结果
     */
    @Override
    public int deleteSysTokenById(Long id)
    {
        return sysTokenMapper.deleteSysTokenById(id);
    }


    /*获取我们的token*/
    @Override
    public Map<String, Object> getToken() {
        return sysTokenMapper.getToken();
    }

    /*重新的修改我们的token*/
    @Override
    public int updateToken(SysToken accessToken) {
        return sysTokenMapper.updateToken(accessToken);
    }
}
