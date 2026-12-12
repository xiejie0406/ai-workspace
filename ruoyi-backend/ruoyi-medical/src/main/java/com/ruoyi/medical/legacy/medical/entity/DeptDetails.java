package com.ruoyi.medical.legacy.medical.entity;
import com.ruoyi.medical.legacy.model.base.BaseEntity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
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
 * @since 2024-03-23
 */
@Getter
@Setter
  @TableName("dept_details")
@ApiModel(value = "DeptDetails对象", description = "")
public class DeptDetails extends BaseEntity {


/*      @TableId(value = "id", type = IdType.AUTO)
      private Long id;*/

    private String name;

    private Integer deptId;

/*    private LocalDateTime createTime;

    private LocalDateTime updateTime;*/

    private Integer isDeleted;

    private String icon;


}
