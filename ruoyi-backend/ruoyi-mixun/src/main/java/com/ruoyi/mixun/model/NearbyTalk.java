package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

import java.util.Date;

/**
 * 附近说说对象 w_nearby_talk
 *
 * @author ruoyi
 * @date 2023-07-29
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_nearby_talk")
@ApiModel(value = "NearbyTalk对象", description = "附近说说")
public class NearbyTalk extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * uid
     */
    @Excel(name = "uid")
    private Long uid;

    /**
     * 说说内容
     */
    @Excel(name = "说说内容")
    private String content;

    /**
     * 说说图片
     */
    @Excel(name = "说说图片，多张图片逗号隔开")
    private String img;

    /**
     * 发表地址
     */
    @Excel(name = "发表地址")
    private String address;

    @Excel(name = "经度")
    private Double longitude;

    @Excel(name = "纬度")
    private Double latitude;

    /**
     * 浏览量
     */
    @Excel(name = "浏览量")
    private Long pv;

    /**
     * 点赞数
     */
    @Excel(name = "点赞数")
    private Long likeNum;

    /**
     * 评论数
     */
    @Excel(name = "评论数")
    private Long commentNum;

    @Excel(name = "分享数")
    private Long shareNum;

    @Excel(name = "未读消息数")
    private Long unreadNum;

    /**
     * 是否发布 1是0否
     */
    @Excel(name = "是否发布 1是0否")
    private Integer status;


    @ApiModelProperty(value = "1 仅自己可见，默认不传")
    private Integer onlyOneself;

    @ApiModelProperty(value = "1 仅粉丝可见，默认不传")
    private Integer onlyFans;

    @ApiModelProperty(value = "圈子id，默认不传")
    private String onlyCircle;

    @ApiModelProperty(value = "会员等级几级可见 ")
    private Integer memberLevel;

    @ApiModelProperty(value = "不给谁看 uid数组")
    private String notAnyoneSee;

    @ApiModelProperty(value = "部分可见 uid数组")
    private String anyoneSee;

    @ApiModelProperty(value = "是否关闭打赏 1是，默认不传")
    private Integer turnOffRewards;

    @ApiModelProperty(value = "公开 0不公开")
    private Integer open;

    private Long forwardId;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty(value = "是否删除 1是，默认不传")
    private Integer deleted;
}
