package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

import java.util.Date;

/**
 * 表情包对象 w_file
 *
 * @author ruoyi
 * @date 2024-05-21
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_file")
public class Emote {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** uid */
    @ApiModelProperty(value = "用户id")
    private Long uid;

    /** 文件名称 */
    @Excel(name = "文件名称")
    @ApiModelProperty(value = "文件名称")
    private String name;

    /** 类型 1表情图片 */
    @Excel(name = "类型 1表情图片")
    @ApiModelProperty(value = "类型 1表情图片")
    private String type;

    /** 文件地址 */
    @Excel(name = "文件地址")
    @ApiModelProperty(value = "文件地址")
    private String url;

    /** 上传时间 */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "上传时间")
    @Excel(name = "上传时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date time;

    /** 文件MD5 */
    @Excel(name = "文件MD5")
    @ApiModelProperty(value = "文件MD5")
    private String md5;

    /** 是否启用 */
    @Excel(name = "是否启用")
    @ApiModelProperty(value = "是否启用")
    private Integer enable;

}
