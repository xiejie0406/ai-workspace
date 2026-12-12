package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.TiktokPayMchConfig;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 抖音小程序担保支付配置 Mapper 接口
 * </p>
 *
 * @author
 * @since 2022-10-11
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Repository("com.ruoyi.mixun.mapper.TiktokPayMchConfigMapper")
public interface TiktokPayMchConfigMapper extends BaseMapper<TiktokPayMchConfig> {

}
