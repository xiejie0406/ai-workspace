-- PaiFlow 若依授权入口及按钮权限。由 scripts/paiflow/generate-menu-permissions.py 生成。
-- 只提供可审查脚本；不自动执行，不写 sys_role_menu，不授予用户/角色权限。
-- 将 NULL 显式替换为部署方已核定的原 React 工作台完整公开入口 URL。
-- 不从本机端口推定部署 URL，不创建第二套前端、账号或导航。
SET @paiflow_workbench_url = NULL;
SET @paiflow_url_valid = COALESCE(@paiflow_workbench_url REGEXP '^https?://[^/[:space:]?#@]+(/[^[:space:]?#@]*)?$'
 AND (BINARY LEFT(@paiflow_workbench_url,7)=BINARY 'http://' OR BINARY LEFT(@paiflow_workbench_url,8)=BINARY 'https://')
 AND LOCATE(CHAR(92),@paiflow_workbench_url)=0 AND CHAR_LENGTH(@paiflow_workbench_url)<=200,0);
SELECT IF(@paiflow_url_valid=1,'入口URL格式通过；仍须核对实际托管、认证及角色','未指定批准入口；本脚本不写入任何菜单') AS paiflow_menu_plan;
START TRANSACTION;
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT 'PaiFlow工作流',0,36,'paiflow',NULL,'','Paiflow',1,0,'M','0','0','','tree','paiflow-migration',NOW(),'原React工作台若依授权入口'
 WHERE @paiflow_url_valid=1 AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='paiflow');
SET @paiflow_root = (SELECT IF(COUNT(*)=1,MIN(menu_id),NULL) FROM sys_menu WHERE parent_id=0 AND path='paiflow' AND menu_type='M');
-- 已有入口及其ID/角色关系原样保留；存在其他子页面时不再新增第二个工作台入口。
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '工作流工作台',@paiflow_root,1,@paiflow_workbench_url,NULL,'','PaiflowWorkbench',0,0,'C','0','0','paiflow:workflow:query','tree','paiflow-migration',NOW(),'保留原React页面、路由、画布和布局'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@paiflow_root AND menu_type='C');
-- 权限声明来自当前正式源码；功能按钮F无独立页面，不改变既有平台授权机制。
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '智能体复制',@paiflow_root,101,'',NULL,'','',1,0,'F','1','0','paiflow:agent:copy','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:agent:copy');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '智能体创建',@paiflow_root,102,'',NULL,'','',1,0,'F','1','0','paiflow:agent:create','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:agent:create');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '智能体修改',@paiflow_root,103,'',NULL,'','',1,0,'F','1','0','paiflow:agent:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:agent:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '智能体查看',@paiflow_root,104,'',NULL,'','',1,0,'F','1','0','paiflow:agent:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:agent:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '智能体删除',@paiflow_root,105,'',NULL,'','',1,0,'F','1','0','paiflow:agent:remove','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:agent:remove');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '应用与密钥创建',@paiflow_root,106,'',NULL,'','',1,0,'F','1','0','paiflow:application:create','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:application:create');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '应用与密钥修改',@paiflow_root,107,'',NULL,'','',1,0,'F','1','0','paiflow:application:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:application:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '应用与密钥查看',@paiflow_root,108,'',NULL,'','',1,0,'F','1','0','paiflow:application:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:application:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '应用与密钥删除',@paiflow_root,109,'',NULL,'','',1,0,'F','1','0','paiflow:application:remove','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:application:remove');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '应用与密钥执行',@paiflow_root,110,'',NULL,'','',1,0,'F','1','0','paiflow:application:run','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:application:run');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '对话创建',@paiflow_root,111,'',NULL,'','',1,0,'F','1','0','paiflow:chat:create','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:chat:create');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '对话查看',@paiflow_root,112,'',NULL,'','',1,0,'F','1','0','paiflow:chat:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:chat:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '对话删除',@paiflow_root,113,'',NULL,'','',1,0,'F','1','0','paiflow:chat:remove','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:chat:remove');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '对话执行',@paiflow_root,114,'',NULL,'','',1,0,'F','1','0','paiflow:chat:run','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:chat:run');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '数据表修改',@paiflow_root,115,'',NULL,'','',1,0,'F','1','0','paiflow:data:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:data:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '数据表查看',@paiflow_root,116,'',NULL,'','',1,0,'F','1','0','paiflow:data:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:data:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '知识资源修改',@paiflow_root,117,'',NULL,'','',1,0,'F','1','0','paiflow:knowledge:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:knowledge:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '知识资源查看',@paiflow_root,118,'',NULL,'','',1,0,'F','1','0','paiflow:knowledge:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:knowledge:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT 'MCP工具调试',@paiflow_root,119,'',NULL,'','',1,0,'F','1','0','paiflow:mcp:debug','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:mcp:debug');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT 'MCP工具查看',@paiflow_root,120,'',NULL,'','',1,0,'F','1','0','paiflow:mcp:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:mcp:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '模型创建',@paiflow_root,121,'',NULL,'','',1,0,'F','1','0','paiflow:model:create','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:model:create');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '模型修改',@paiflow_root,122,'',NULL,'','',1,0,'F','1','0','paiflow:model:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:model:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '模型查看',@paiflow_root,123,'',NULL,'','',1,0,'F','1','0','paiflow:model:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:model:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '模型删除',@paiflow_root,124,'',NULL,'','',1,0,'F','1','0','paiflow:model:remove','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:model:remove');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '通知查看',@paiflow_root,125,'',NULL,'','',1,0,'F','1','0','paiflow:notification:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:notification:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '提示词维护目录',@paiflow_root,126,'',NULL,'','',1,0,'F','1','0','paiflow:prompt:catalog','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:prompt:catalog');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '提示词创建',@paiflow_root,127,'',NULL,'','',1,0,'F','1','0','paiflow:prompt:create','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:prompt:create');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '提示词修改',@paiflow_root,128,'',NULL,'','',1,0,'F','1','0','paiflow:prompt:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:prompt:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '提示词查看',@paiflow_root,129,'',NULL,'','',1,0,'F','1','0','paiflow:prompt:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:prompt:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '提示词删除',@paiflow_root,130,'',NULL,'','',1,0,'F','1','0','paiflow:prompt:remove','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:prompt:remove');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '发布创建',@paiflow_root,131,'',NULL,'','',1,0,'F','1','0','paiflow:publication:create','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:publication:create');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '发布修改',@paiflow_root,132,'',NULL,'','',1,0,'F','1','0','paiflow:publication:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:publication:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '发布查看',@paiflow_root,133,'',NULL,'','',1,0,'F','1','0','paiflow:publication:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:publication:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT 'RPA自动化新增',@paiflow_root,134,'',NULL,'','',1,0,'F','1','0','paiflow:rpa:add','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:rpa:add');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT 'RPA自动化修改',@paiflow_root,135,'',NULL,'','',1,0,'F','1','0','paiflow:rpa:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:rpa:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT 'RPA自动化查看',@paiflow_root,136,'',NULL,'','',1,0,'F','1','0','paiflow:rpa:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:rpa:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT 'RPA自动化删除',@paiflow_root,137,'',NULL,'','',1,0,'F','1','0','paiflow:rpa:remove','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:rpa:remove');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '运行停止',@paiflow_root,138,'',NULL,'','',1,0,'F','1','0','paiflow:run:cancel','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:run:cancel');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '运行创建',@paiflow_root,139,'',NULL,'','',1,0,'F','1','0','paiflow:run:create','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:run:create');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '运行查看',@paiflow_root,140,'',NULL,'','',1,0,'F','1','0','paiflow:run:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:run:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '运行继续',@paiflow_root,141,'',NULL,'','',1,0,'F','1','0','paiflow:run:resume','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:run:resume');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '分享创建',@paiflow_root,142,'',NULL,'','',1,0,'F','1','0','paiflow:share:create','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:share:create');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '分享修改',@paiflow_root,143,'',NULL,'','',1,0,'F','1','0','paiflow:share:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:share:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '分享查看',@paiflow_root,144,'',NULL,'','',1,0,'F','1','0','paiflow:share:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:share:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '空间创建',@paiflow_root,145,'',NULL,'','',1,0,'F','1','0','paiflow:space:create','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:space:create');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '空间修改',@paiflow_root,146,'',NULL,'','',1,0,'F','1','0','paiflow:space:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:space:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '空间members',@paiflow_root,147,'',NULL,'','',1,0,'F','1','0','paiflow:space:members','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:space:members');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '空间查看',@paiflow_root,148,'',NULL,'','',1,0,'F','1','0','paiflow:space:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:space:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '工具新增',@paiflow_root,149,'',NULL,'','',1,0,'F','1','0','paiflow:tool:add','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:tool:add');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '工具修改',@paiflow_root,150,'',NULL,'','',1,0,'F','1','0','paiflow:tool:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:tool:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '工具调用',@paiflow_root,151,'',NULL,'','',1,0,'F','1','0','paiflow:tool:invoke','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:tool:invoke');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '工具查看',@paiflow_root,152,'',NULL,'','',1,0,'F','1','0','paiflow:tool:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:tool:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '工具删除',@paiflow_root,153,'',NULL,'','',1,0,'F','1','0','paiflow:tool:remove','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:tool:remove');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '工作流创建',@paiflow_root,154,'',NULL,'','',1,0,'F','1','0','paiflow:workflow:create','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:workflow:create');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '工作流修改',@paiflow_root,155,'',NULL,'','',1,0,'F','1','0','paiflow:workflow:edit','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:workflow:edit');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '工作流查看',@paiflow_root,156,'',NULL,'','',1,0,'F','1','0','paiflow:workflow:query','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:workflow:query');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,`query`,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
 SELECT '工作流删除',@paiflow_root,157,'',NULL,'','',1,0,'F','1','0','paiflow:workflow:remove','#','paiflow-migration',NOW(),'PaiFlow中心业务权限；由管理员按角色选择'
 WHERE @paiflow_url_valid=1 AND @paiflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiflow:workflow:remove');
COMMIT;
-- 生成或执行成功不等于用户已获权限；下面结果须与实际菜单/角色和原React入口核对。
SELECT menu_id,parent_id,menu_name,path,menu_type,perms,status FROM sys_menu WHERE menu_id=@paiflow_root OR parent_id=@paiflow_root ORDER BY order_num,menu_id;
