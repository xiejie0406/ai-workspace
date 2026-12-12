package com.ruoyi.mixun.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 被拉黑的用户信息
 */
@Data
@NoArgsConstructor
@ToString
public class BlackUserDTO implements Serializable {

    private static final long serialVersionUID = -1800286600488687393L;
    private Long uid;
    private String nickname;
    private String avatarUrl;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date blockTime;

    private String remarkName;

}
