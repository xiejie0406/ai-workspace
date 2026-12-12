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

@Data
@NoArgsConstructor
@ToString
@TableName(value = "w_user_auth_info", autoResultMap = true)
public class UserAuthInfo{

    private static final long serialVersionUID=1L;
    /** id */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 用户ID */
    @Excel(name = "用户ID" )
    private Long uid;
    /** 真实姓名 */
    @Excel(name = "真实姓名" )
    private String realName;
    /** 身份证号 */
    @Excel(name = "身份证号" )
    private String idCardNo;
    /** 身份证正面照片url */
    @Excel(name = "身份证正面照片url" )
    private String idCardFrontImg;
    /** 身份证反面照片url */
    @Excel(name = "身份证反面照片url" )
    private String idCardBackImg;
    /** 身份证照片审核状态 */
    @Excel(name = "身份证照片审核状态" )
    private Integer idCardAuditStatus;
    /** 视频url */
    @Excel(name = "视频url" )
    private String videoUrl;
    /** 视频审核状态 */
    @Excel(name = "视频审核状态" )
    private Integer videoAuditStatus;
    /** 拍照认证图片url */
    @Excel(name = "拍照认证图片url" )
    private String pictureUrl;
    /** 拍照认证图片审核状态 */
    @Excel(name = "拍照认证图片审核状态" )
    private Integer pictureAuditStatus;
    /** 审核时间 */
//    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss" )
//    @Excel(name = "审核时间" , width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss" )
//    private Date verifyTime;
    /** 审核人uid */
//    @Excel(name = "审核人uid" )
//    private Long opUid;
    /** 实名认证类型 */
    @Excel(name = "实名认证类型" )
    private Integer realNameAuthType;
}
