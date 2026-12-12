package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.Excel;
import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 查看用户对象 user_buy
 *
 * @author ruoyi
 * @date 2023-01-30
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "UserLookRecord对象", description = "用户查看记录对象 ")
@TableName("w_user_look_record")
public class UserLookRecord {
    private static final long serialVersionUID = 1L;

    /**
     * 编号
     */
    private Long id;

    /**
     * 我的uid
     */
    @Excel(name = "我的uid")
    private Long uid;

    /**
     * 被我查看的uid
     */
    @Excel(name = "被我查看的uid")
    private Long targetUid;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "查看时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date lookTime;

}
