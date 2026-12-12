package com.ruoyi.mixun.dto;

import com.ruoyi.mixun.model.UserExtInfo;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class UserExtInfoDTO implements Serializable {

    private static final long serialVersionUID = 5814005957858068322L;
    private Long uid;
    private String extInfo;

    public static UserExtInfoDTO convertFor(UserExtInfo userExtInfo) {
        UserExtInfoDTO userExtInfoDTO = new UserExtInfoDTO();
        BeanUtils.copyProperties(userExtInfo, userExtInfoDTO);
        return userExtInfoDTO;
    }

}
