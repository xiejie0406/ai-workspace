package com.ruoyi.mixun.common.compatmodel;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.collect.Maps;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.util.Map;

/**
 * <p>
 * 支持转换，序列化，带主键id的Entity基类
 * </p>
 *
 * @author lyj
 */
@Getter
@Setter
@Accessors(chain = true)
@ToString(callSuper = true)
public abstract class SuperEntityWithId extends SuperEntityWithConvert {
    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 请求参数，用于接收前端开始时间beginTime和结束时间endTime的筛选 */
    @TableField(exist = false)
    @JsonIgnore
    private Map<String, Object> params = Maps.newHashMap();
}
