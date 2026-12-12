package com.ruoyi.mixun.constant;

public enum VerifyInfoType {
    /**
     * 头像
     */
    headimg,

    /**
     * 昵称
     */
    nickname,

    /**
     * 个性签名
     */
    sign,

    /**
     * 动态文字内容
     */
    feed,
    /**
     * 互动视频
     */
    contact_video,

    /**
     * 动态图片内容
     */
    photo,

    /**
     * 身份证认证照片
     */
    identify,

    /**
     * 认证视频
     */
    video,

    /**
     * 注册拍照审核照片
     */
    initialized,

    /**
     * 提现身份证审核
     */
    withdraw,

    /**
     * 微信
     */
    wechat,

    /**
     * 视频截图
     */
    video_call_audit,

    /**
     * 举报
     */
    complain,

    /**
     * 账号注销
     */
    account_cancel,

    /**
     * 登录审核
     */
    login,
    /**
     * 搭讪声卡
     */
    accost_voice_clip
    ;

    public boolean isText() {
        return this == nickname || this == sign || this == feed;
    }

    public boolean isImage() {
        return this == headimg || this == photo || this == identify || this == initialized || this == withdraw;
    }

    public boolean isVideo() {
        return this == video;
    }
    public boolean accost_voice_clip() {
        return this == accost_voice_clip;
    }
}
