package com.ruoyi.knowflow;

/** 工具默认关闭；来源手动new工具与Demo入口也必须经过此边界。 */
public final class KnowFlowToolGuard {
    private KnowFlowToolGuard() { }
    public static boolean isEnabled() {
        return Boolean.parseBoolean(System.getProperty("knowflow.tools.enabled",
                System.getenv().getOrDefault("KNOWFLOW_TOOLS_ENABLED", "false")));
    }
    public static void requireEnabled() {
        if (!isEnabled()) {
            throw new SecurityException("KnowFlow外部/文件工具尚未获得显式启用");
        }
        var user = com.ruoyi.common.utils.SecurityUtils.getLoginUser();
        if (!com.ruoyi.common.utils.SecurityUtils.isAdmin(user.getUserId())
                && !user.getPermissions().contains("knowflow:tools:execute")) {
            throw new SecurityException("缺少KnowFlow工具执行权限");
        }
    }
}
