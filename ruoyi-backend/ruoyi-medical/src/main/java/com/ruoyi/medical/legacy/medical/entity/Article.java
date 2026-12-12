package com.ruoyi.medical.legacy.medical.entity;
import com.ruoyi.medical.legacy.model.base.BaseEntity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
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
 * @since 2024-03-25
 */
@Getter
@Setter
  @ApiModel(value = "Article对象", description = "")
public class Article extends BaseEntity {


      @ApiModelProperty("文章标题")
      private String title;

      @ApiModelProperty("介绍")
      private String introduce;

      @ApiModelProperty("标签")
      private String tag;

      @ApiModelProperty("图片")
      private String image;

    private Integer isDeleted;

/*
    private LocalDateTime createTime;

    private LocalDateTime updateTime;
*/


}
