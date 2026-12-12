-- PaiAgent 若依授权菜单增量；本次只交付脚本，未执行。
-- 复用 sys_menu；不创建账号、不修改角色、不自动写 sys_role_menu。
-- 执行前核实目标库、已有同名菜单与组件路径；审核后显式改为 1。
SET @paiagent_menu_apply = 0;

START TRANSACTION;
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '智能体编排',0,37,'paiagent',NULL,'Paiagent',1,0,'M','0','0','','tree','migration',NOW(),'PaiAgent业务入口'
WHERE @paiagent_menu_apply=1 AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='paiagent');
SET @paiagent_root=(SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='paiagent' AND menu_type='M' ORDER BY menu_id LIMIT 1);

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '工作流编排',@paiagent_root,1,'workflows','paiagent/index','PaiagentWorkflows',1,1,'C','0','0','paiagent:workflow:list','tree','migration',NOW(),'PaiAgent Vue业务页'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@paiagent_root AND path='workflows');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模型配置',@paiagent_root,2,'models','paiagent/models','PaiagentModels',1,1,'C','0','0','paiagent:model:list','system','migration',NOW(),'PaiAgent Vue业务页'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@paiagent_root AND path='models');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '知识库',@paiagent_root,3,'knowledge','paiagent/knowledge','PaiagentKnowledge',1,1,'C','0','0','paiagent:knowledge:list','documentation','migration',NOW(),'PaiAgent Vue业务页'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@paiagent_root AND path='knowledge');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT 'MCP 工具',@paiagent_root,4,'mcp','paiagent/mcp','PaiagentMcp',1,1,'C','0','0','paiagent:mcp:list','component','migration',NOW(),'PaiAgent Vue业务页'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@paiagent_root AND path='mcp');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '执行记录',@paiagent_root,5,'executions','paiagent/executions','PaiagentExecutions',1,1,'C','0','0','paiagent:workflow:query','list','migration',NOW(),'PaiAgent Vue业务页'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@paiagent_root AND path='executions');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '查看流程',@paiagent_root,101,'',NULL,'',1,0,'F','1','0','paiagent:workflow:query','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:workflow:query');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '新建流程',@paiagent_root,102,'',NULL,'',1,0,'F','1','0','paiagent:workflow:add','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:workflow:add');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '修改流程',@paiagent_root,103,'',NULL,'',1,0,'F','1','0','paiagent:workflow:edit','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:workflow:edit');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '删除流程',@paiagent_root,104,'',NULL,'',1,0,'F','1','0','paiagent:workflow:remove','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:workflow:remove');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '运行流程',@paiagent_root,105,'',NULL,'',1,0,'F','1','0','paiagent:workflow:run','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:workflow:run');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '恢复执行',@paiagent_root,106,'',NULL,'',1,0,'F','1','0','paiagent:workflow:resume','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:workflow:resume');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '查看模型',@paiagent_root,107,'',NULL,'',1,0,'F','1','0','paiagent:model:query','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:model:query');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '管理模型',@paiagent_root,108,'',NULL,'',1,0,'F','1','0','paiagent:model:edit','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:model:edit');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '查看知识',@paiagent_root,109,'',NULL,'',1,0,'F','1','0','paiagent:knowledge:query','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:knowledge:query');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '管理知识',@paiagent_root,110,'',NULL,'',1,0,'F','1','0','paiagent:knowledge:edit','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:knowledge:edit');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '查看工具',@paiagent_root,111,'',NULL,'',1,0,'F','1','0','paiagent:mcp:query','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:mcp:query');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '管理工具',@paiagent_root,112,'',NULL,'',1,0,'F','1','0','paiagent:mcp:edit','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:mcp:edit');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '测试工具',@paiagent_root,113,'',NULL,'',1,0,'F','1','0','paiagent:mcp:test','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:mcp:test');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '技能列表',@paiagent_root,114,'',NULL,'',1,0,'F','1','0','paiagent:skill:list','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:skill:list');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '查看技能',@paiagent_root,115,'',NULL,'',1,0,'F','1','0','paiagent:skill:query','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:skill:query');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '上传媒体',@paiagent_root,116,'',NULL,'',1,0,'F','1','0','paiagent:media:upload','#','migration',NOW(),'PaiAgent操作权限'
WHERE @paiagent_menu_apply=1 AND @paiagent_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='paiagent:media:upload');

-- 实时业务页按路由重新读取，不缓存编辑会话；仅明确启用本脚本时同步已有定义。
UPDATE sys_menu SET is_cache=1
WHERE @paiagent_menu_apply=1 AND parent_id=@paiagent_root
  AND component IN ('paiagent/index','paiagent/models','paiagent/knowledge','paiagent/mcp','paiagent/executions');

COMMIT;
SELECT IF(@paiagent_menu_apply=1,'菜单脚本已执行；角色授权仍需单独配置','保护开关为0，未执行菜单写入') AS paiagent_menu_result;
