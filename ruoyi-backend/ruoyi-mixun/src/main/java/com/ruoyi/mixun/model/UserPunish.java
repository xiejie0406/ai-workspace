package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.constant.UserPunishType;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.util.Date;

/**
 * 处罚：用户登录、聊天、提现、设备、身份证对象 m_user_punish
 *
 * @author meiguang
 * @date 2021-10-21
 */
@TableName(value = "w_user_punish", autoResultMap = true)
public class UserPunish extends BaseEntity {

    private static final long serialVersionUID=1L;
    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 内容(IP/UID/simd/身份证/手机号) */
    @Excel(name = "内容(IP/UID/simd/身份证/手机号)" )
    private String content;
    @Excel(name = "身份证号" )
    private String idCard;
    @Excel(name = "手机号" )
    private String mobile;
    @Excel(name = "UID" )
    private Long uid;
    /** 开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss" )
    @Excel(name = "开始时间" , width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss" )
    private Date startTime;
    /** 结束时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss" )
    @Excel(name = "结束时间" , width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss" )
    private Date endTime;
    /** 类型，LOGIN:登录，CHAT:聊天；CASH:提现;DEVICE:设备；IDCARD:身份证号码 */
    @Excel(name = "类型，LOGIN:登录，CHAT:聊天；CASH:提现;DEVICE:设备；IDCARD:身份证号码" )
    private UserPunishType type;
    /** 处罚等级（1：A处罚；2：B处罚；3：C处罚；4：D处罚 */
    @Excel(name = "处罚等级" , readConverterExp = "处罚等级（1：A处罚；2：B处罚；3：C处罚；4：D处罚" )
    private Integer punishLevel;
    /** 封禁原因 */
    @Excel(name = "封禁原因" )
    private String reason;
    /** 是否扣除收益 */
    @Excel(name = "是否扣除收益" )
    private Integer cutRevenue;

    /** 创建者 */
    @Excel(name = "创建人", sort = Integer.MAX_VALUE )
    private String createBy;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "创建时间", sort = Integer.MAX_VALUE, dateFormat = "yyyy-MM-dd HH:mm:ss" )
    private Date createTime;

    /** 更新者 */
    private String updateBy;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;


    public Long getUid() {
        return uid;
    }

    public void setUid(Long uid) {
        this.uid = uid;
    }

    public void setId(Long id) {
        this.id = id;
    }
    public Long getId() {
        return id;
    }
    public void setContent(String content) {
        this.content = content;
    }
    public String getContent() {
        return content;
    }
    public void setStartTime(Date startTime) {
        this.startTime = startTime;
    }
    public Date getStartTime() {
        return startTime;
    }
    public void setEndTime(Date endTime) {
        this.endTime = endTime;
    }
    public Date getEndTime() {
        return endTime;
    }
    public void setType(UserPunishType type) {
        this.type = type;
    }
    public UserPunishType getType() {
        return type;
    }
    public void setPunishLevel(Integer punishLevel) {
        this.punishLevel = punishLevel;
    }
    public Integer getPunishLevel() {
        return punishLevel;
    }
    public void setReason(String reason) {
        this.reason = reason;
    }
    public String getReason() {
        return reason;
    }
    public void setCutRevenue(Integer cutRevenue) {
        this.cutRevenue = cutRevenue;
    }
    public Integer getCutRevenue() {
        return cutRevenue;
    }

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getUpdateBy() {
        return updateBy;
    }

    public void setUpdateBy(String updateBy) {
        this.updateBy = updateBy;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }
}
