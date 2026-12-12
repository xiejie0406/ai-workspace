package com.ruoyi.medical.legacy.medical.entity;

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
 * @since 2024-03-19
 */
@Getter
@Setter
  @ApiModel(value = "Dept对象", description = "")
public class Dept extends BaseEntity {


      // @TableId(value = "id", type = IdType.AUTO)
      // private Long id;

      @ApiModelProperty("科目名称")
      private String name;

      @ApiModelProperty("科目描述")
      private String description;

    // private String isDeleted;


}
