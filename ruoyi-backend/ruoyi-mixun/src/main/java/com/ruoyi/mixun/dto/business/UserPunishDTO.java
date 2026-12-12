package com.ruoyi.mixun.dto.business;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.model.UserPunish;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

@Data
@NoArgsConstructor
public class UserPunishDTO implements Serializable {

    private static final long serialVersionUID = -5650993885307262528L;


    private Long uid;
    private Integer punishLevel;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;
    private String title;
    private String reason;
    public static UserPunishDTO convertFor(UserPunish record) {
        if (null == record) {
            return null;
        }
        UserPunishDTO dto = new UserPunishDTO();
        dto.setUid(record.getUid());
        dto.setTitle("您的账号被限制");
        dto.setPunishLevel(record.getPunishLevel());
        dto.setReason(record.getReason());
        dto.setEndTime(record.getEndTime());
        return dto;
    }

}
