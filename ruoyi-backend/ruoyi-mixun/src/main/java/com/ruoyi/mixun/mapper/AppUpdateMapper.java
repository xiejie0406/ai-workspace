package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.AppUpdate;
import com.ruoyi.mixun.model.AppUpdateInfo;
import com.ruoyi.mixun.dto.AppUpdateDTO;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;

@com.ruoyi.mixun.integration.MixunEnabled

@Repository("com.ruoyi.mixun.mapper.AppUpdateMapper")
public interface AppUpdateMapper extends BaseMapper<AppUpdate> {

    @Select({
            "SELECT au.version_name, au.version_code, au.is_forced, au.release_time, au.release_desc, ",
            "auf.download_url ",
            "FROM m_app_update au LEFT JOIN m_app_update_file auf ON au.version_code = auf.version_code ",
            "WHERE au.version_code > #{versionCode} AND auf.ch = #{ch} AND auf.enabled = 1",
            "ORDER BY au.version_code DESC ",
            "LIMIT 1"
    })
    AppUpdateInfo checkUpdate(Integer versionCode, String ch);

    /**
     * 查询APP包升级配置
     *
     * @param id APP包升级配置ID
     * @return APP包升级配置
     */
    public AppUpdate selectAppUpdateById(Integer id);

    /**
     * 查询APP包升级配置列表
     *
     * @param appUpdate APP包升级配置
     * @return APP包升级配置集合
     */
    public List<AppUpdate> selectAppUpdateList(AppUpdate appUpdate);

    /**
     * 联表查询
     *
     * @param appUpdate
     * @return
     */
    public List<AppUpdateDTO> selectJoinList(AppUpdate appUpdate);

    /**
     * 新增APP包升级配置
     *
     * @param appUpdate APP包升级配置
     * @return 结果
     */
    public int insertAppUpdate(AppUpdate appUpdate);

    /**
     * 修改APP包升级配置
     *
     * @param appUpdate APP包升级配置
     * @return 结果
     */
    public int updateAppUpdate(AppUpdate appUpdate);

    /**
     * 删除APP包升级配置
     *
     * @param id APP包升级配置ID
     * @return 结果
     */
    public int deleteAppUpdateById(Integer id);

    /**
     * 批量删除APP包升级配置
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteAppUpdateByIds(Integer[] ids);

}
