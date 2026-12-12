package com.ruoyi.mixun.constant;

public enum EventTypeEnum {
    first_active("first_active", "app首次激活"),
    user_register("user_register", "注册（首次登录）"),
    app_start("app_start", "每次打开app"),
    user_login("user_login", "登录"),
    random_recommend("random_recommend", "缘分推荐"),
    advanced_search_key("advanced_search_key", "高级搜索"),
    bechecked("bechecked", "已查看列表"),
    pre_pay_bechecked("pre_pay_bechecked", "被查看按键"),
    can_pay_bechecked("can_pay_bechecked", "取消付费查看被查看列表"),
    my_coin("my_coin", "我的积分"),
    my_level("my_level", "我的等级"),
    set_ask_page("set_ask_page", "问答设置键"),
    touch_gaosi("touch_gaosi", "点击模糊图"),
    main_send_page("main_send_page", "首页发布信息键"),
    re_copy("re_copy", "已查看列表复制联系方式"),
    edit_broadcast_key("edit_broadcast_key", "开始编辑发布附近说键"),
    go_charge_page("go_charge_page", "充值选项"),
    nearby_page("nearby_page", "附近说"),
    agree_key("agree_key", "点赞"),
    first_recharge("first_recharge", "首次支付成功");

    private String type;
    private String name;

    EventTypeEnum(String type, String name) {
        this.type = type;
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
    }
}
