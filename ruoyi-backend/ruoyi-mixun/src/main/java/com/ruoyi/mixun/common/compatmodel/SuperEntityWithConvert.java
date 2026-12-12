package com.ruoyi.mixun.common.compatmodel;

import com.ruoyi.mixun.common.utils.bean.Convert;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * <p>
 * 支持转换，序列化的Entity基类
 * </p>
 *
 * @author lyj
 */
@Getter
@Setter
public abstract class SuperEntityWithConvert implements Convert, Serializable {

}
