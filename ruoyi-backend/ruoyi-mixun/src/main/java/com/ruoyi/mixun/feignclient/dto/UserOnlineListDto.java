package com.ruoyi.mixun.feignclient.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

@Data
@NoArgsConstructor
@ToString
public class UserOnlineListDto implements Serializable {

    private List<Long> uidList; //当前在线的且空闲的女用户列表

}
