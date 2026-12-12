-- KnowFlow 若依菜单候选脚本；本轮未执行，不创建账号或修改角色。
-- 执行前核对目标库、路径和权限；明确授权后将开关改为1。
SET @knowflow_menu_apply = 0;
START TRANSACTION;
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '企业智能体',0,39,'knowflow',NULL,'Knowflow',1,0,'M','0','0','','component','migration',NOW(),'KnowFlow独立业务模块'
WHERE @knowflow_menu_apply=1 AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='knowflow');
SET @knowflow_root=(SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='knowflow' AND menu_type='M' ORDER BY menu_id LIMIT 1);
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '企业智能体工作台',@knowflow_root,1,'index','knowflow/index','KnowflowIndex',1,1,'C','0','0','knowflow:access','dashboard','migration',NOW(),'业务内部页面沿用若依隐藏详情路由与同一权限'
WHERE @knowflow_menu_apply=1 AND @knowflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@knowflow_root AND path='index');
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '执行智能体工具',@knowflow_root,101,'',NULL,'',1,0,'F','1','0','knowflow:tools:execute','#','migration',NOW(),'需额外显式工具开关，不因模块访问权限自动授予'
WHERE @knowflow_menu_apply=1 AND @knowflow_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='knowflow:tools:execute');
COMMIT;
-- 回退须先核对本次生成的menu_id与引用；不提供按宽泛名称批量删除的脚本。
