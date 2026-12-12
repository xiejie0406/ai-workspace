package com.ruoyi.medical.legacy.uniapp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ruoyi.medical.legacy.model.base.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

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
@ApiModel(value = "Hpv对象", description = "")
public class Hpv extends BaseEntity {


    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("hpv描述")
    private String description1;

    private String description2;

    @ApiModelProperty("名称")
    private String name;

    @ApiModelProperty("价格（最小，最大）")
    private Integer price;

    @ApiModelProperty("分类id")
    private Integer cid;

//    private Integer isDeleted;
//
//    private LocalDateTime createTime;
//
//    private LocalDateTime updateTime;


}
