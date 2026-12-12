package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Date;

@Data
@NoArgsConstructor
@ToString
@TableName("w_user_alipay_binding")
public class UserAlipayBinding {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long uid;
    private String alipayAccount;
    private String realName;
    private Date createTime;
    private Date updateTime;
}
