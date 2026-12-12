package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.AppUpdateFile;
import com.ruoyi.mixun.dto.AppUpdateFileDTO;

import java.util.List;

;

/**
 * APP渠道包升级配置Mapper接口
 *
 * @author meiguang
 * @date 2021-08-04
 */
public interface AppUpdateFileMapper extends BaseMapper<AppUpdateFile> {
    /**
     * 查询APP渠道包升级配置
     *
     * @param id APP渠道包升级配置ID
     * @return APP渠道包升级配置
     */
    public AppUpdateFile selectAppUpdateFileById(Long id);

    /**
     * 查询APP渠道包升级配置列表
     *
     * @param appUpdateFile APP渠道包升级配置
     * @return APP渠道包升级配置集合
     */
    public List<AppUpdateFile> selectAppUpdateFileList(AppUpdateFile appUpdateFile);

    /**
     * 联表查询
     *
     * @param appUpdateFile
     * @return
     */
    public List<AppUpdateFileDTO> selectJoinList(AppUpdateFile appUpdateFile);

    /**
     * 新增APP渠道包升级配置
     *
     * @param appUpdateFile APP渠道包升级配置
     * @return 结果
     */
    public int insertAppUpdateFile(AppUpdateFile appUpdateFile);

    /**
     * 修改APP渠道包升级配置
     *
     * @param appUpdateFile APP渠道包升级配置
     * @return 结果
     */
    public int updateAppUpdateFile(AppUpdateFile appUpdateFile);

    /**
     * 删除APP渠道包升级配置
     *
     * @param id APP渠道包升级配置ID
     * @return 结果
     */
    public int deleteAppUpdateFileById(Long id);

    /**
     * 批量删除APP渠道包升级配置
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteAppUpdateFileByIds(Long[] ids);
}
