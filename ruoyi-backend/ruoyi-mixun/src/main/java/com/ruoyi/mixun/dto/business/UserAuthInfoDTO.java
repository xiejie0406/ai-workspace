package com.ruoyi.mixun.dto.business;

import com.fasterxml.jackson.annotation.JsonFormat;

import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.model.UserAuthInfo;
import lombok.Data;

import java.util.Date;

@Data
public class UserAuthInfoDTO {

    /**
     * user_id
     */
    private Long uid;
    /**
     * 性别
     */
    private String sex;
    /**
     * 昵称
     */
    private String nickname;
    /**
     * 身份证背面照片
     */
    private String idCardBackImg;
    /**
     * 身份证正面照片
     */
    private String idCardFrontImg;
    /**
     * 身份证号
     */
    private String idCardNo;
    /**
     * 真实姓名
     */
    private String realName;
    /**
     * 认证视频
     */
    private String videoUrl;

    /**
     * 审核通过时间，没有记录该值的话，不传
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date verifyTime;



    public static UserAuthInfoDTO build(User user, UserAuthInfo authInfo){
        UserAuthInfoDTO userAuthInfoDTO = new UserAuthInfoDTO();
        userAuthInfoDTO.setUid(user.getUid());
        userAuthInfoDTO.setNickname(user.getNickname());
        userAuthInfoDTO.setIdCardBackImg(authInfo.getIdCardBackImg());
        userAuthInfoDTO.setIdCardFrontImg(authInfo.getIdCardFrontImg());
        userAuthInfoDTO.setIdCardNo(authInfo.getIdCardNo());
        userAuthInfoDTO.setRealName(authInfo.getRealName());
        userAuthInfoDTO.setVideoUrl(authInfo.getVideoUrl());
        return userAuthInfoDTO;
    }
}
