package com.ruoyi.mixun.feignclient.param;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class RandomChatCreateParam implements Serializable {

    private Long uid;
    private Integer bid = 2; // 1-在一起，2-卓勤项目app，3-浩天项目app，根据bid区分推荐逻辑
    private String randomChatId;
    private Integer randomChatType; // 1-音频，2-视频

}
