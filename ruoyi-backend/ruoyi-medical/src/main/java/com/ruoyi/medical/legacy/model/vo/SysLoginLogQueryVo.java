package com.ruoyi.medical.legacy.model.vo;

import lombok.Data;
import io.swagger.annotations.ApiModelProperty;

/**
 * 登录日志查询
 */
@Data
public class SysLoginLogQueryVo {
	
	@ApiModelProperty(value = "用户账号")
	private String username;

	private String createTimeBegin;
	private String createTimeEnd;

}

