-- 密询菜单定义：仅待执行脚本，本次没有写真实数据库或分配角色。
-- 复用若依 getRouters/权限树；不注册第二套前端主导航。
-- 执行前核对目标sys_menu结构、mixun路径是否已有其他归属；不要在生产库直接执行。
START TRANSACTION;
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '密询社交',0,30,'mixun',NULL,1,0,'M','0','0','','peoples','admin',NOW(),'密询业务；支付仅模拟'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='mixun');
SET @mixun_root = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '业务字典',@mixun_root,1,'appDictionary','mixun/appDictionary/index',1,0,'C','0','0','mixun:appDictionary:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='appDictionary');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='appDictionary');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '业务字典新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:appDictionary:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:appDictionary:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '业务字典修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:appDictionary:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:appDictionary:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '业务字典导出',@mixun_page,3,'#',1,0,'F','0','0','mixun:appDictionary:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:appDictionary:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '业务字典查看',@mixun_page,4,'#',1,0,'F','0','0','mixun:appDictionary:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:appDictionary:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '业务字典refreshCache',@mixun_page,5,'#',1,0,'F','0','0','mixun:appDictionary:refreshCache','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:appDictionary:refreshCache');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '业务字典删除',@mixun_page,6,'#',1,0,'F','0','0','mixun:appDictionary:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:appDictionary:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模拟提现审核',@mixun_root,2,'audit','mixun/audit/index',1,0,'C','0','0','mixun:audit:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='audit');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='audit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模拟提现审核模拟审核',@mixun_page,1,'#',1,0,'F','0','0','mixun:audit:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:audit:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模拟提现审核导出',@mixun_page,2,'#',1,0,'F','0','0','mixun:audit:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:audit:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模拟提现审核查看',@mixun_page,3,'#',1,0,'F','0','0','mixun:audit:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:audit:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '聊天圈子',@mixun_root,3,'chatCircle','mixun/chatCircle/index',1,0,'C','0','0','mixun:chatCircle:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='chatCircle');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='chatCircle');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '聊天圈子修改',@mixun_page,1,'#',1,0,'F','0','0','mixun:chatCircle:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:chatCircle:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '聊天圈子查看',@mixun_page,2,'#',1,0,'F','0','0','mixun:chatCircle:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:chatCircle:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户会话',@mixun_root,4,'chatUserList','mixun/chatUserList/index',1,0,'C','0','0','mixun:chatUserList:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='chatUserList');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='chatUserList');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户会话新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:chatUserList:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:chatUserList:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户会话修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:chatUserList:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:chatUserList:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户会话导出',@mixun_page,3,'#',1,0,'F','0','0','mixun:chatUserList:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:chatUserList:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户会话查看',@mixun_page,4,'#',1,0,'F','0','0','mixun:chatUserList:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:chatUserList:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户会话删除',@mixun_page,5,'#',1,0,'F','0','0','mixun:chatUserList:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:chatUserList:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '报名记录',@mixun_root,5,'enrollRecord','mixun/enrollRecord/index',1,0,'C','0','0','mixun:enrollRecord:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='enrollRecord');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='enrollRecord');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '报名记录查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:enrollRecord:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:enrollRecord:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '行为记录',@mixun_root,6,'eventTrackLog','mixun/eventTrackLog/index',1,0,'C','0','0','mixun:eventTrackLog:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='eventTrackLog');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='eventTrackLog');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '行为记录新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:eventTrackLog:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:eventTrackLog:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '行为记录修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:eventTrackLog:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:eventTrackLog:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '行为记录导出',@mixun_page,3,'#',1,0,'F','0','0','mixun:eventTrackLog:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:eventTrackLog:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '行为记录查看',@mixun_page,4,'#',1,0,'F','0','0','mixun:eventTrackLog:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:eventTrackLog:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '行为记录删除',@mixun_page,5,'#',1,0,'F','0','0','mixun:eventTrackLog:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:eventTrackLog:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '消息通知',@mixun_root,7,'msgNotify','mixun/msgNotify/index',1,0,'C','0','0','mixun:msgNotify:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='msgNotify');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='msgNotify');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '消息通知新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:msgNotify:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:msgNotify:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '消息通知查看',@mixun_page,2,'#',1,0,'F','0','0','mixun:msgNotify:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:msgNotify:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '社区动态',@mixun_root,8,'nearbyTalk','mixun/nearbyTalk/index',1,0,'C','0','0','mixun:nearbyTalk:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='nearbyTalk');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='nearbyTalk');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '社区动态新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:nearbyTalk:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalk:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '社区动态修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:nearbyTalk:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalk:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '社区动态导出',@mixun_page,3,'#',1,0,'F','0','0','mixun:nearbyTalk:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalk:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '社区动态查看',@mixun_page,4,'#',1,0,'F','0','0','mixun:nearbyTalk:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalk:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '社区动态删除',@mixun_page,5,'#',1,0,'F','0','0','mixun:nearbyTalk:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalk:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '动态评论',@mixun_root,9,'nearbyTalkComment','mixun/nearbyTalkComment/index',1,0,'C','0','0','mixun:nearbyTalkComment:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='nearbyTalkComment');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='nearbyTalkComment');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '动态评论新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:nearbyTalkComment:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalkComment:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '动态评论修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:nearbyTalkComment:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalkComment:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '动态评论导出',@mixun_page,3,'#',1,0,'F','0','0','mixun:nearbyTalkComment:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalkComment:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '动态评论查看',@mixun_page,4,'#',1,0,'F','0','0','mixun:nearbyTalkComment:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalkComment:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '动态评论删除',@mixun_page,5,'#',1,0,'F','0','0','mixun:nearbyTalkComment:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalkComment:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '点赞分享',@mixun_root,10,'nearbyTalkLikeShare','mixun/nearbyTalkLikeShare/index',1,0,'C','0','0','mixun:nearbyTalkLikeShare:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='nearbyTalkLikeShare');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='nearbyTalkLikeShare');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '点赞分享新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:nearbyTalkLikeShare:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalkLikeShare:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '点赞分享修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:nearbyTalkLikeShare:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalkLikeShare:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '点赞分享导出',@mixun_page,3,'#',1,0,'F','0','0','mixun:nearbyTalkLikeShare:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalkLikeShare:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '点赞分享查看',@mixun_page,4,'#',1,0,'F','0','0','mixun:nearbyTalkLikeShare:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalkLikeShare:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '点赞分享删除',@mixun_page,5,'#',1,0,'F','0','0','mixun:nearbyTalkLikeShare:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:nearbyTalkLikeShare:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '充值商品',@mixun_root,11,'product','mixun/product/index',1,0,'C','0','0','mixun:product:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='product');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='product');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '充值商品新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:product:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:product:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '充值商品修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:product:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:product:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '充值商品查看',@mixun_page,3,'#',1,0,'F','0','0','mixun:product:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:product:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户处罚',@mixun_root,12,'punish','mixun/punish/index',1,0,'C','0','0','mixun:punish:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='punish');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='punish');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户处罚新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:punish:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:punish:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户处罚修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:punish:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:punish:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户处罚查看',@mixun_page,3,'#',1,0,'F','0','0','mixun:punish:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:punish:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '问答答案',@mixun_root,13,'qaAnswer','mixun/qaAnswer/index',1,0,'C','0','0','mixun:qaAnswer:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='qaAnswer');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='qaAnswer');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '问答答案查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:qaAnswer:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:qaAnswer:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '答题记录',@mixun_root,14,'qaAnswerSheet','mixun/qaAnswerSheet/index',1,0,'C','0','0','mixun:qaAnswerSheet:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='qaAnswerSheet');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='qaAnswerSheet');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '答题记录查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:qaAnswerSheet:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:qaAnswerSheet:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '问答试卷',@mixun_root,15,'qaPaper','mixun/qaPaper/index',1,0,'C','0','0','mixun:qaPaper:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='qaPaper');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='qaPaper');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '问答试卷修改',@mixun_page,1,'#',1,0,'F','0','0','mixun:qaPaper:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:qaPaper:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '问答试卷查看',@mixun_page,2,'#',1,0,'F','0','0','mixun:qaPaper:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:qaPaper:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '问答题目',@mixun_root,16,'qaQuestion','mixun/qaQuestion/index',1,0,'C','0','0','mixun:qaQuestion:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='qaQuestion');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='qaQuestion');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '问答题目查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:qaQuestion:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:qaQuestion:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模拟充值订单',@mixun_root,17,'rechargeOrder','mixun/rechargeOrder/index',1,0,'C','0','0','mixun:rechargeOrder:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='rechargeOrder');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='rechargeOrder');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模拟充值订单查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:rechargeOrder:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:rechargeOrder:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '红包领取',@mixun_root,18,'redPackGet','mixun/redPackGet/index',1,0,'C','0','0','mixun:redPackGet:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='redPackGet');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='redPackGet');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '红包领取新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:redPackGet:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:redPackGet:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '红包领取修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:redPackGet:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:redPackGet:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '红包领取导出',@mixun_page,3,'#',1,0,'F','0','0','mixun:redPackGet:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:redPackGet:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '红包领取查看',@mixun_page,4,'#',1,0,'F','0','0','mixun:redPackGet:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:redPackGet:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '红包领取删除',@mixun_page,5,'#',1,0,'F','0','0','mixun:redPackGet:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:redPackGet:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '奖励配置',@mixun_root,19,'rewards','mixun/rewards/index',1,0,'C','0','0','mixun:rewards:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='rewards');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='rewards');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '奖励配置新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:rewards:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:rewards:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '奖励配置修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:rewards:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:rewards:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '奖励配置导出',@mixun_page,3,'#',1,0,'F','0','0','mixun:rewards:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:rewards:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '奖励配置查看',@mixun_page,4,'#',1,0,'F','0','0','mixun:rewards:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:rewards:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '奖励配置删除',@mixun_page,5,'#',1,0,'F','0','0','mixun:rewards:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:rewards:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模拟出款记录',@mixun_root,20,'settleWithdrawDetail','mixun/settleWithdrawDetail/index',1,0,'C','0','0','mixun:settleWithdrawDetail:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='settleWithdrawDetail');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='settleWithdrawDetail');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模拟出款记录修改',@mixun_page,1,'#',1,0,'F','0','0','mixun:settleWithdrawDetail:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:settleWithdrawDetail:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模拟出款记录导出',@mixun_page,2,'#',1,0,'F','0','0','mixun:settleWithdrawDetail:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:settleWithdrawDetail:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '模拟出款记录查看',@mixun_page,3,'#',1,0,'F','0','0','mixun:settleWithdrawDetail:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:settleWithdrawDetail:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '测试登录名单',@mixun_root,21,'smsTestMobile','mixun/smsTestMobile/index',1,0,'C','0','0','mixun:smsTestMobile:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='smsTestMobile');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='smsTestMobile');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '测试登录名单新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:smsTestMobile:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:smsTestMobile:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '测试登录名单修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:smsTestMobile:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:smsTestMobile:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '测试登录名单导出',@mixun_page,3,'#',1,0,'F','0','0','mixun:smsTestMobile:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:smsTestMobile:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '测试登录名单查看',@mixun_page,4,'#',1,0,'F','0','0','mixun:smsTestMobile:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:smsTestMobile:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '测试登录名单删除',@mixun_page,5,'#',1,0,'F','0','0','mixun:smsTestMobile:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:smsTestMobile:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '任务配置',@mixun_root,22,'taskDetail','mixun/taskDetail/index',1,0,'C','0','0','mixun:taskDetail:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='taskDetail');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='taskDetail');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '任务配置新增',@mixun_page,1,'#',1,0,'F','0','0','mixun:taskDetail:add','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:taskDetail:add');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '任务配置修改',@mixun_page,2,'#',1,0,'F','0','0','mixun:taskDetail:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:taskDetail:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '任务配置导出',@mixun_page,3,'#',1,0,'F','0','0','mixun:taskDetail:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:taskDetail:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '任务配置查看',@mixun_page,4,'#',1,0,'F','0','0','mixun:taskDetail:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:taskDetail:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '任务配置删除',@mixun_page,5,'#',1,0,'F','0','0','mixun:taskDetail:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:taskDetail:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户账号',@mixun_root,23,'user','mixun/user/index',1,0,'C','0','0','mixun:user:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='user');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='user');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户账号查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:user:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:user:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '提现账户资料',@mixun_root,24,'userAlipayBinding','mixun/userAlipayBinding/index',1,0,'C','0','0','mixun:userAlipayBinding:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='userAlipayBinding');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='userAlipayBinding');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '提现账户资料查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:userAlipayBinding:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userAlipayBinding:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户认证',@mixun_root,25,'userAuthInfo','mixun/userAuthInfo/index',1,0,'C','0','0','mixun:userAuthInfo:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='userAuthInfo');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='userAuthInfo');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户认证查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:userAuthInfo:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userAuthInfo:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '举报处理',@mixun_root,26,'userComplainInfo','mixun/userComplainInfo/index',1,0,'C','0','0','mixun:userComplainInfo:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='userComplainInfo');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='userComplainInfo');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '举报处理修改',@mixun_page,1,'#',1,0,'F','0','0','mixun:userComplainInfo:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userComplainInfo:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '举报处理查看',@mixun_page,2,'#',1,0,'F','0','0','mixun:userComplainInfo:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userComplainInfo:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户报名',@mixun_root,27,'userEnroll','mixun/userEnroll/index',1,0,'C','0','0','mixun:userEnroll:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='userEnroll');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='userEnroll');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户报名查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:userEnroll:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userEnroll:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户资料',@mixun_root,28,'userinfo','mixun/userinfo/index',1,0,'C','0','0','mixun:userinfo:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='userinfo');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='userinfo');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户资料修改',@mixun_page,1,'#',1,0,'F','0','0','mixun:userinfo:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userinfo:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户资料查看',@mixun_page,2,'#',1,0,'F','0','0','mixun:userinfo:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userinfo:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '屏蔽记录',@mixun_root,29,'userIntercept','mixun/userIntercept/index',1,0,'C','0','0','mixun:userIntercept:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='userIntercept');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='userIntercept');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '屏蔽记录修改',@mixun_page,1,'#',1,0,'F','0','0','mixun:userIntercept:edit','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userIntercept:edit');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '屏蔽记录导出',@mixun_page,2,'#',1,0,'F','0','0','mixun:userIntercept:export','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userIntercept:export');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '屏蔽记录查看',@mixun_page,3,'#',1,0,'F','0','0','mixun:userIntercept:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userIntercept:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '屏蔽记录删除',@mixun_page,4,'#',1,0,'F','0','0','mixun:userIntercept:remove','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userIntercept:remove');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '资料查看记录',@mixun_root,30,'userLookRecord','mixun/userLookRecord/index',1,0,'C','0','0','mixun:userLookRecord:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='userLookRecord');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='userLookRecord');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '资料查看记录查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:userLookRecord:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userLookRecord:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '择偶条件',@mixun_root,31,'userSpouseConfig','mixun/userSpouseConfig/index',1,0,'C','0','0','mixun:userSpouseConfig:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='userSpouseConfig');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='userSpouseConfig');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '择偶条件查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:userSpouseConfig:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userSpouseConfig:query');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户钱包',@mixun_root,32,'userWalletBalance','mixun/userWalletBalance/index',1,0,'C','0','0','mixun:userWalletBalance:list','list','admin',NOW(),'密询完整业务迁移'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path='userWalletBalance');
SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path='userWalletBalance');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '用户钱包查看',@mixun_page,1,'#',1,0,'F','0','0','mixun:userWalletBalance:query','#','admin',NOW(),'密询按钮权限；未自动授予角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms='mixun:userWalletBalance:query');
COMMIT;
