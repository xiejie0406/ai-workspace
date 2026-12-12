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
 * @since 2024-03-27
 */
@Getter
@Setter
@ApiModel(value = "Movie对象", description = "")
public class Movie extends BaseEntity {


    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("名称")
    private String name;

    private String keyword;

    private String description;

    private String actor;

    @ApiModelProperty("头像	")
    private String image;

    @ApiModelProperty("视屏地址")
    private String url;

    @ApiModelProperty("视频标题")
    private String title;

    @ApiModelProperty("播放id,阿里云提供")
    private String playId;


    private Boolean controls;

    private Boolean playbut;


}
