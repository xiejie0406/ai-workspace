package com.ruoyi.mixun.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserDeviceWhite;
import org.springframework.stereotype.Repository;

/**
 * 设备白名单Mapper接口
 *
 * @author ruoyi
 * @date 2022-05-31
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Repository("com.ruoyi.mixun.mapper.UserDeviceWhiteMapper")
public interface UserDeviceWhiteMapper extends BaseMapper<UserDeviceWhite> {

}
