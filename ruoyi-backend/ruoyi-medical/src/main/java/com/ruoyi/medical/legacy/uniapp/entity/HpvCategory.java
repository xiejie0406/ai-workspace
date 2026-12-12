package com.ruoyi.medical.legacy.uniapp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author xiejie
 * @since 2024-03-28
 */
@Getter
@Setter
@TableName("hpv_category")
@ApiModel(value = "HpvCategory对象", description = "")
public class HpvCategory implements Serializable {


    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String name;


}
