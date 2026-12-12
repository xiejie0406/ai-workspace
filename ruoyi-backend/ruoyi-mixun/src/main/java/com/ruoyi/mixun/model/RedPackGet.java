package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.mixun.Excel;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Date;

/**
 * 红包领取对象 w_red_pack_get
 *
 * @author ruoyi
 * @date 2023-03-06
 */
@Data
@NoArgsConstructor
@ToString
@TableName(value = "w_red_pack_get", autoResultMap = true)
public class RedPackGet extends BaseEntity{
    private static final long serialVersionUID = 1L;

    /**
     * 编号
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 链接
     */
    @Excel(name = "链接")
    private String redPackUrl;

    /**
     * 0未领取，1领取
     */
    @Excel(name = "0未领取，1领取")
    private String status;

    /**
     * 领取人编号
     */
    @Excel(name = "领取人编号")
    private Long uid;

    /**
     * 领取时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "领取时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date getTime;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
