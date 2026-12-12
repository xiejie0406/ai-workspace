"""从正式中心权限声明生成若依菜单增量；只写 SQL 文件，不连接数据库。"""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "ruoyi-backend/ruoyi-paiflow/src/main/java"
TARGET = ROOT / "ruoyi-backend/ruoyi-paiflow/sql/045-paiflow-menu-permissions.sql"
GROUPS = {
    "agent": "智能体", "application": "应用与密钥", "catalog": "资源广场",
    "conversation": "正式会话", "data": "数据表", "knowledge": "知识资源",
    "model": "模型", "notification": "通知", "prompt": "提示词", "publication": "发布",
    "rpa": "RPA自动化", "run": "运行", "share": "分享", "space": "空间",
    "team": "团队", "tool": "工具", "workflow": "工作流", "mcp": "MCP工具",
    "user": "用户偏好", "runtime": "执行状态", "member": "成员",
    "chat": "对话", "message": "消息", "attachment": "附件", "channel": "发布渠道",
    "template": "工作流模板", "invitation": "邀请链接",
}
ACTIONS = {
    "query": "查看", "list": "列表", "create": "创建", "add": "新增", "edit": "修改",
    "remove": "删除", "delete": "删除", "copy": "复制", "run": "执行", "cancel": "停止",
    "reply": "回复", "resume": "继续", "publish": "发布", "export": "导出", "import": "导入",
    "catalog": "维护目录", "transfer": "转让", "invite": "邀请", "approve": "审批",
    "history": "查看历史", "clear": "清除", "feedback": "反馈", "debug": "调试",
    "manage": "管理", "upload": "上传", "download": "下载", "execute": "执行",
    "revoke": "撤销", "bind": "绑定", "rotate": "轮换", "invoke": "调用",
    "read": "读取", "write": "写入", "search": "检索", "prepare": "准备",
}


def collect_permissions():
    permissions = set()
    for path in SOURCE.rglob("*.java"):
        text = path.read_text(encoding="utf-8-sig")
        permissions.update(re.findall(r'paiflow:[a-z-]+:[a-z-]+', text))
        prefixes = set(re.findall(r'"(paiflow:[a-z-]+:)"\s*\+', text))
        # 同一类 permission("操作") 的受限组合；动态调用另由源码复核补充，不能猜全局通配符。
        operations = set(re.findall(r'permission\("([a-z-]+)"\)', text))
        # require(id,"remove") / current(...,"edit") 等辅助调用仍在同一类内拼接权限。
        operations.update(set(re.findall(r'"([a-z-]+)"', text)) & ACTIONS.keys())
        for prefix in prefixes:
            permissions.update(prefix + operation for operation in operations)
    return sorted(permissions)


def main():
    permissions = collect_permissions()
    if not permissions:
        raise SystemExit("没有读取到中心权限，拒绝生成空菜单脚本")
    lines = [
        "-- PaiFlow 若依授权入口及按钮权限。由 scripts/paiflow/generate-menu-permissions.py 生成。",
        "-- 只提供可审查脚本；不自动执行，不写 sys_role_menu，不授予用户/角色权限。",
        "-- 将 NULL 显式替换为部署方已核定的原 React 工作台完整公开入口 URL。",
        "-- 不从本机端口推定部署 URL，不创建第二套前端、账号或导航。",
        "SET @paiflow_workbench_url = NULL;",
        "SET @paiflow_url_valid = COALESCE(@paiflow_workbench_url REGEXP '^https?://[^/[:space:]?#@]+(/[^[:space:]?#@]*)?$'",
        " AND (BINARY LEFT(@paiflow_workbench_url,7)=BINARY 'http://' OR BINARY LEFT(@paiflow_workbench_url,8)=BINARY 'https://')",
        " AND LOCATE(CHAR(92),@paiflow_workbench_url)=0 AND CHAR_LENGTH(@paiflow_workbench_url)<=200,0);",
        "SELECT IF(@paiflow_url_valid=1,'入口URL格式通过；仍须核对实际托管、认证及角色','未指定批准入口；本脚本不写入任何菜单') AS paiflow_menu_plan;",
        "START TRANSACTION;",
        "INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)",
        " SELECT 'PaiFlow工作流',0,36,'paiflow',NULL,'','Paiflow',1,0,'M','0','0','','tree','paiflow-migration',NOW(),'原React工作台若依授权入口'",
        " WHERE @paiflow_url_valid=1 AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='paiflow');",
        "SET @paiflow_root = (SELECT IF(COUNT(*)=1,MIN(menu_id),NULL) FROM sys_menu WHERE parent_id=0 AND path='paiflow' AND menu_type='M');",
        "-- 已有入口及其ID/角色关系原样保留；存在其他子页面时不再新增第二个工作台入口。",
        "INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)",
        " SELECT '工作流工作台',@paiflow_root,1,@paiflow_workbench_url,NULL,'','PaiflowWorkbench',0,0,'C','0','0','paiflow:workflow:query','tree','paiflow-migration',NOW(),'保留原React页面、路由、画布和布局'",
        " WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@paiflow_root AND menu_type='C');",
        "-- 权限声明来自当前正式源码；功能按钮F无独立页面，不改变既有平台授权机制。",
    ]
    for index, permission in enumerate(permissions, 101):
        _, group, action = permission.split(":")
        name = GROUPS.get(group, group) + ACTIONS.get(action, action)
        lines += [
            "INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)",
            f" SELECT '{name}',@paiflow_root,{index},'',NULL,'','',1,0,'F','1','0','{permission}','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'",
            f" WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='{permission}');",
        ]
    lines += [
        "COMMIT;",
        "-- 生成或执行成功不等于用户已获权限；下面结果须与实际菜单/角色和原React入口核对。",
        "SELECT menu_id,parent_id,menu_name,path,menu_type,perms,status FROM sys_menu WHERE menu_id=@paiflow_root OR parent_id=@paiflow_root ORDER BY order_num,menu_id;",
    ]
    TARGET.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"已生成 {len(permissions)} 个权限声明：{TARGET.relative_to(ROOT)}；未访问数据库")


if __name__ == "__main__":
    main()
