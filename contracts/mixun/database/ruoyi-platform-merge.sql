-- 离线待审增量；不覆盖源sys_*、不授权角色、不更新现有菜单/字典、不改变navType。
-- 必须在一条无--force的MySQL连接执行；任一guard失败立即断开且回滚；执行前备份及核对目标。
-- 历史withdraw_channel=1/2语义冲突，未植入猜测标签；只明确99模拟。
SET @mixun_old_sql_mode = @@SESSION.sql_mode;
SET SESSION sql_mode='STRICT_ALL_TABLES,NO_AUTO_VALUE_ON_ZERO';
CREATE TEMPORARY TABLE mixun_platform_merge_guard(ok TINYINT NOT NULL);
START TRANSACTION;
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=0 AND path='mixun')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='mixun' AND (menu_type<>'M' OR COALESCE(component,'')<>''))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/appDictionary/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='appDictionary')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='appDictionary' AND (COALESCE(component,'')<>'mixun/appDictionary/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:appDictionary:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/appDictionary/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/appDictionary/index' AND path<>'appDictionary')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:appDictionary:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:appDictionary:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/appDictionary/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:appDictionary:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:appDictionary:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/appDictionary/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:appDictionary:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:appDictionary:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/appDictionary/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:appDictionary:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:appDictionary:list' AND (COALESCE(component,'')<>'mixun/appDictionary/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:appDictionary:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:appDictionary:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/appDictionary/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:appDictionary:refreshCache')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:appDictionary:refreshCache' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/appDictionary/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:appDictionary:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:appDictionary:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/appDictionary/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/audit/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='audit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='audit' AND (COALESCE(component,'')<>'mixun/audit/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:audit:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/audit/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/audit/index' AND path<>'audit')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:audit:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:audit:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/audit/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:audit:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:audit:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/audit/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:audit:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:audit:list' AND (COALESCE(component,'')<>'mixun/audit/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:audit:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:audit:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/audit/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/chatCircle/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='chatCircle')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='chatCircle' AND (COALESCE(component,'')<>'mixun/chatCircle/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:chatCircle:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/chatCircle/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/chatCircle/index' AND path<>'chatCircle')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:chatCircle:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:chatCircle:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/chatCircle/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:chatCircle:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:chatCircle:list' AND (COALESCE(component,'')<>'mixun/chatCircle/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:chatCircle:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:chatCircle:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/chatCircle/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/chatUserList/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='chatUserList')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='chatUserList' AND (COALESCE(component,'')<>'mixun/chatUserList/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:chatUserList:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/chatUserList/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/chatUserList/index' AND path<>'chatUserList')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:chatUserList:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:chatUserList:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/chatUserList/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:chatUserList:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:chatUserList:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/chatUserList/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:chatUserList:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:chatUserList:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/chatUserList/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:chatUserList:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:chatUserList:list' AND (COALESCE(component,'')<>'mixun/chatUserList/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:chatUserList:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:chatUserList:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/chatUserList/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:chatUserList:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:chatUserList:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/chatUserList/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/enrollRecord/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='enrollRecord')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='enrollRecord' AND (COALESCE(component,'')<>'mixun/enrollRecord/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:enrollRecord:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/enrollRecord/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/enrollRecord/index' AND path<>'enrollRecord')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:enrollRecord:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:enrollRecord:list' AND (COALESCE(component,'')<>'mixun/enrollRecord/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:enrollRecord:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:enrollRecord:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/enrollRecord/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/eventTrackLog/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='eventTrackLog')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='eventTrackLog' AND (COALESCE(component,'')<>'mixun/eventTrackLog/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:eventTrackLog:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/eventTrackLog/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/eventTrackLog/index' AND path<>'eventTrackLog')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:eventTrackLog:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:eventTrackLog:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/eventTrackLog/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:eventTrackLog:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:eventTrackLog:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/eventTrackLog/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:eventTrackLog:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:eventTrackLog:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/eventTrackLog/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:eventTrackLog:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:eventTrackLog:list' AND (COALESCE(component,'')<>'mixun/eventTrackLog/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:eventTrackLog:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:eventTrackLog:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/eventTrackLog/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:eventTrackLog:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:eventTrackLog:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/eventTrackLog/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/msgNotify/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='msgNotify')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='msgNotify' AND (COALESCE(component,'')<>'mixun/msgNotify/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:msgNotify:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/msgNotify/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/msgNotify/index' AND path<>'msgNotify')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:msgNotify:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:msgNotify:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/msgNotify/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:msgNotify:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:msgNotify:list' AND (COALESCE(component,'')<>'mixun/msgNotify/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:msgNotify:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:msgNotify:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/msgNotify/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/nearbyTalk/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='nearbyTalk')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='nearbyTalk' AND (COALESCE(component,'')<>'mixun/nearbyTalk/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:nearbyTalk:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/nearbyTalk/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/nearbyTalk/index' AND path<>'nearbyTalk')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalk:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalk:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalk/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalk:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalk:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalk/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalk:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalk:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalk/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalk:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalk:list' AND (COALESCE(component,'')<>'mixun/nearbyTalk/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalk:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalk:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalk/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalk:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalk:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalk/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/nearbyTalkComment/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='nearbyTalkComment')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='nearbyTalkComment' AND (COALESCE(component,'')<>'mixun/nearbyTalkComment/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:nearbyTalkComment:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/nearbyTalkComment/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/nearbyTalkComment/index' AND path<>'nearbyTalkComment')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkComment:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkComment:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalkComment/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkComment:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkComment:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalkComment/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkComment:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkComment:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalkComment/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkComment:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkComment:list' AND (COALESCE(component,'')<>'mixun/nearbyTalkComment/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkComment:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkComment:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalkComment/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkComment:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkComment:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalkComment/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/nearbyTalkLikeShare/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='nearbyTalkLikeShare')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='nearbyTalkLikeShare' AND (COALESCE(component,'')<>'mixun/nearbyTalkLikeShare/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:nearbyTalkLikeShare:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/nearbyTalkLikeShare/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/nearbyTalkLikeShare/index' AND path<>'nearbyTalkLikeShare')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalkLikeShare/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalkLikeShare/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalkLikeShare/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:list' AND (COALESCE(component,'')<>'mixun/nearbyTalkLikeShare/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalkLikeShare/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:nearbyTalkLikeShare:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/nearbyTalkLikeShare/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/product/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='product')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='product' AND (COALESCE(component,'')<>'mixun/product/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:product:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/product/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/product/index' AND path<>'product')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:product:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:product:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/product/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:product:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:product:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/product/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:product:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:product:list' AND (COALESCE(component,'')<>'mixun/product/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:product:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:product:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/product/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/punish/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='punish')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='punish' AND (COALESCE(component,'')<>'mixun/punish/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:punish:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/punish/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/punish/index' AND path<>'punish')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:punish:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:punish:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/punish/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:punish:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:punish:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/punish/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:punish:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:punish:list' AND (COALESCE(component,'')<>'mixun/punish/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:punish:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:punish:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/punish/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/qaAnswer/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='qaAnswer')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='qaAnswer' AND (COALESCE(component,'')<>'mixun/qaAnswer/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:qaAnswer:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/qaAnswer/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/qaAnswer/index' AND path<>'qaAnswer')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:qaAnswer:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:qaAnswer:list' AND (COALESCE(component,'')<>'mixun/qaAnswer/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:qaAnswer:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:qaAnswer:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/qaAnswer/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/qaAnswerSheet/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='qaAnswerSheet')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='qaAnswerSheet' AND (COALESCE(component,'')<>'mixun/qaAnswerSheet/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:qaAnswerSheet:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/qaAnswerSheet/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/qaAnswerSheet/index' AND path<>'qaAnswerSheet')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:qaAnswerSheet:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:qaAnswerSheet:list' AND (COALESCE(component,'')<>'mixun/qaAnswerSheet/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:qaAnswerSheet:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:qaAnswerSheet:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/qaAnswerSheet/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/qaPaper/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='qaPaper')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='qaPaper' AND (COALESCE(component,'')<>'mixun/qaPaper/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:qaPaper:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/qaPaper/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/qaPaper/index' AND path<>'qaPaper')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:qaPaper:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:qaPaper:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/qaPaper/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:qaPaper:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:qaPaper:list' AND (COALESCE(component,'')<>'mixun/qaPaper/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:qaPaper:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:qaPaper:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/qaPaper/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/qaQuestion/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='qaQuestion')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='qaQuestion' AND (COALESCE(component,'')<>'mixun/qaQuestion/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:qaQuestion:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/qaQuestion/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/qaQuestion/index' AND path<>'qaQuestion')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:qaQuestion:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:qaQuestion:list' AND (COALESCE(component,'')<>'mixun/qaQuestion/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:qaQuestion:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:qaQuestion:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/qaQuestion/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/rechargeOrder/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='rechargeOrder')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='rechargeOrder' AND (COALESCE(component,'')<>'mixun/rechargeOrder/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:rechargeOrder:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/rechargeOrder/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/rechargeOrder/index' AND path<>'rechargeOrder')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:rechargeOrder:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:rechargeOrder:list' AND (COALESCE(component,'')<>'mixun/rechargeOrder/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:rechargeOrder:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:rechargeOrder:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/rechargeOrder/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/redPackGet/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='redPackGet')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='redPackGet' AND (COALESCE(component,'')<>'mixun/redPackGet/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:redPackGet:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/redPackGet/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/redPackGet/index' AND path<>'redPackGet')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:redPackGet:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:redPackGet:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/redPackGet/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:redPackGet:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:redPackGet:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/redPackGet/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:redPackGet:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:redPackGet:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/redPackGet/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:redPackGet:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:redPackGet:list' AND (COALESCE(component,'')<>'mixun/redPackGet/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:redPackGet:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:redPackGet:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/redPackGet/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:redPackGet:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:redPackGet:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/redPackGet/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/rewards/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='rewards')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='rewards' AND (COALESCE(component,'')<>'mixun/rewards/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:rewards:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/rewards/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/rewards/index' AND path<>'rewards')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:rewards:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:rewards:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/rewards/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:rewards:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:rewards:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/rewards/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:rewards:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:rewards:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/rewards/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:rewards:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:rewards:list' AND (COALESCE(component,'')<>'mixun/rewards/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:rewards:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:rewards:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/rewards/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:rewards:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:rewards:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/rewards/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/settleWithdrawDetail/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='settleWithdrawDetail')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='settleWithdrawDetail' AND (COALESCE(component,'')<>'mixun/settleWithdrawDetail/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:settleWithdrawDetail:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/settleWithdrawDetail/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/settleWithdrawDetail/index' AND path<>'settleWithdrawDetail')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:settleWithdrawDetail:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:settleWithdrawDetail:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/settleWithdrawDetail/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:settleWithdrawDetail:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:settleWithdrawDetail:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/settleWithdrawDetail/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:settleWithdrawDetail:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:settleWithdrawDetail:list' AND (COALESCE(component,'')<>'mixun/settleWithdrawDetail/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:settleWithdrawDetail:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:settleWithdrawDetail:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/settleWithdrawDetail/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/smsTestMobile/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='smsTestMobile')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='smsTestMobile' AND (COALESCE(component,'')<>'mixun/smsTestMobile/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:smsTestMobile:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/smsTestMobile/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/smsTestMobile/index' AND path<>'smsTestMobile')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:smsTestMobile:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:smsTestMobile:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/smsTestMobile/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:smsTestMobile:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:smsTestMobile:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/smsTestMobile/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:smsTestMobile:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:smsTestMobile:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/smsTestMobile/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:smsTestMobile:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:smsTestMobile:list' AND (COALESCE(component,'')<>'mixun/smsTestMobile/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:smsTestMobile:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:smsTestMobile:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/smsTestMobile/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:smsTestMobile:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:smsTestMobile:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/smsTestMobile/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/taskDetail/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='taskDetail')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='taskDetail' AND (COALESCE(component,'')<>'mixun/taskDetail/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:taskDetail:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/taskDetail/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/taskDetail/index' AND path<>'taskDetail')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:taskDetail:add')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:taskDetail:add' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/taskDetail/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:taskDetail:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:taskDetail:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/taskDetail/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:taskDetail:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:taskDetail:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/taskDetail/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:taskDetail:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:taskDetail:list' AND (COALESCE(component,'')<>'mixun/taskDetail/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:taskDetail:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:taskDetail:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/taskDetail/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:taskDetail:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:taskDetail:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/taskDetail/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/user/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='user')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='user' AND (COALESCE(component,'')<>'mixun/user/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:user:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/user/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/user/index' AND path<>'user')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:user:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:user:list' AND (COALESCE(component,'')<>'mixun/user/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:user:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:user:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/user/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userAlipayBinding/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userAlipayBinding')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userAlipayBinding' AND (COALESCE(component,'')<>'mixun/userAlipayBinding/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:userAlipayBinding:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/userAlipayBinding/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userAlipayBinding/index' AND path<>'userAlipayBinding')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userAlipayBinding:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userAlipayBinding:list' AND (COALESCE(component,'')<>'mixun/userAlipayBinding/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userAlipayBinding:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userAlipayBinding:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userAlipayBinding/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userAuthInfo/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userAuthInfo')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userAuthInfo' AND (COALESCE(component,'')<>'mixun/userAuthInfo/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:userAuthInfo:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/userAuthInfo/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userAuthInfo/index' AND path<>'userAuthInfo')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userAuthInfo:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userAuthInfo:list' AND (COALESCE(component,'')<>'mixun/userAuthInfo/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userAuthInfo:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userAuthInfo:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userAuthInfo/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userComplainInfo/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userComplainInfo')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userComplainInfo' AND (COALESCE(component,'')<>'mixun/userComplainInfo/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:userComplainInfo:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/userComplainInfo/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userComplainInfo/index' AND path<>'userComplainInfo')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userComplainInfo:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userComplainInfo:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userComplainInfo/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userComplainInfo:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userComplainInfo:list' AND (COALESCE(component,'')<>'mixun/userComplainInfo/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userComplainInfo:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userComplainInfo:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userComplainInfo/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userEnroll/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userEnroll')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userEnroll' AND (COALESCE(component,'')<>'mixun/userEnroll/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:userEnroll:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/userEnroll/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userEnroll/index' AND path<>'userEnroll')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userEnroll:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userEnroll:list' AND (COALESCE(component,'')<>'mixun/userEnroll/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userEnroll:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userEnroll:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userEnroll/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userinfo/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userinfo')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userinfo' AND (COALESCE(component,'')<>'mixun/userinfo/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:userinfo:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/userinfo/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userinfo/index' AND path<>'userinfo')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userinfo:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userinfo:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userinfo/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userinfo:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userinfo:list' AND (COALESCE(component,'')<>'mixun/userinfo/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userinfo:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userinfo:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userinfo/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userIntercept/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userIntercept')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userIntercept' AND (COALESCE(component,'')<>'mixun/userIntercept/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:userIntercept:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/userIntercept/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userIntercept/index' AND path<>'userIntercept')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userIntercept:edit')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userIntercept:edit' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userIntercept/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userIntercept:export')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userIntercept:export' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userIntercept/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userIntercept:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userIntercept:list' AND (COALESCE(component,'')<>'mixun/userIntercept/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userIntercept:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userIntercept:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userIntercept/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userIntercept:remove')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userIntercept:remove' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userIntercept/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userLookRecord/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userLookRecord')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userLookRecord' AND (COALESCE(component,'')<>'mixun/userLookRecord/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:userLookRecord:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/userLookRecord/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userLookRecord/index' AND path<>'userLookRecord')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userLookRecord:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userLookRecord:list' AND (COALESCE(component,'')<>'mixun/userLookRecord/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userLookRecord:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userLookRecord:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userLookRecord/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userSpouseConfig/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userSpouseConfig')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userSpouseConfig' AND (COALESCE(component,'')<>'mixun/userSpouseConfig/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:userSpouseConfig:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/userSpouseConfig/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userSpouseConfig/index' AND path<>'userSpouseConfig')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userSpouseConfig:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userSpouseConfig:list' AND (COALESCE(component,'')<>'mixun/userSpouseConfig/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userSpouseConfig:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userSpouseConfig:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userSpouseConfig/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userWalletBalance/index' AND parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userWalletBalance')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun') AND path='userWalletBalance' AND (COALESCE(component,'')<>'mixun/userWalletBalance/index' OR menu_type<>'C' OR COALESCE(perms,'')<>'mixun:userWalletBalance:list'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE component='mixun/userWalletBalance/index')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE component='mixun/userWalletBalance/index' AND path<>'userWalletBalance')),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userWalletBalance:list')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userWalletBalance:list' AND (COALESCE(component,'')<>'mixun/userWalletBalance/index' OR parent_id<>COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun'),-1)))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_menu WHERE perms='mixun:userWalletBalance:query')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms='mixun:userWalletBalance:query' AND parent_id NOT IN (SELECT menu_id FROM sys_menu WHERE component='mixun/userWalletBalance/index' AND parent_id=(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='alipay_certify_audit_status' AND (dict_name<>'认证审核状态' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='alipay_certify_audit_status' AND dict_value='0')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='alipay_certify_audit_status' AND dict_value='0' AND (dict_label<>'待审核' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='alipay_certify_audit_status' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='alipay_certify_audit_status' AND dict_value='1' AND (dict_label<>'通过' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='alipay_certify_audit_status' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='alipay_certify_audit_status' AND dict_value='2' AND (dict_label<>'不通过' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='alipay_certify_audit_type' AND (dict_name<>'实名认证类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='alipay_certify_audit_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='alipay_certify_audit_type' AND dict_value='1' AND (dict_label<>'易盾认证' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='alipay_certify_audit_type' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='alipay_certify_audit_type' AND dict_value='2' AND (dict_label<>'支付宝刷脸' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='app_dictionary_type' AND (dict_name<>'app字典类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='app_dictionary_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='app_dictionary_type' AND dict_value='1' AND (dict_label<>'下发APP参数' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='app_dictionary_type' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='app_dictionary_type' AND dict_value='2' AND (dict_label<>'后端参数' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='app_yes_no' AND (dict_name<>'app是否' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='app_yes_no' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='app_yes_no' AND dict_value='1' AND (dict_label<>'是' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='app_yes_no' AND dict_value='0')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='app_yes_no' AND dict_value='0' AND (dict_label<>'否' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='complain_info_reward_status' AND (dict_name<>'举报奖励状态' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='complain_info_reward_status' AND dict_value='0')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_reward_status' AND dict_value='0' AND (dict_label<>'不需奖励' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='complain_info_reward_status' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_reward_status' AND dict_value='1' AND (dict_label<>'待奖励水晶' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='complain_info_reward_status' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_reward_status' AND dict_value='2' AND (dict_label<>'已奖励' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='complain_info_status' AND (dict_name<>'举报状态' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='0')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='0' AND (dict_label<>'未处理' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='1' AND (dict_label<>'有效举报' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='2' AND (dict_label<>'无效举报' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='3')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='3' AND (dict_label<>'不处理' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='device_type' AND (dict_name<>'设备类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='device_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='device_type' AND dict_value='1' AND (dict_label<>'Android' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='device_type' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='device_type' AND dict_value='2' AND (dict_label<>'IOS' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='msg_type' AND (dict_name<>'消息类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='msg_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='msg_type' AND dict_value='1' AND (dict_label<>'文本消息' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='msg_type' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='msg_type' AND dict_value='2' AND (dict_label<>'图片消息' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='msg_type' AND dict_value='3')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='msg_type' AND dict_value='3' AND (dict_label<>'外部跳转' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='nearby_talk_op_type' AND (dict_name<>'附近说说操作类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='nearby_talk_op_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='nearby_talk_op_type' AND dict_value='1' AND (dict_label<>'点赞' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='nearby_talk_op_type' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='nearby_talk_op_type' AND dict_value='2' AND (dict_label<>'分享' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='notify_type' AND (dict_name<>'通知类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='1' AND (dict_label<>'系统消息' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='2' AND (dict_label<>'被举报' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='3')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='3' AND (dict_label<>'账号冻结' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='4')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='4' AND (dict_label<>'账号恢复' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='plat_type' AND (dict_name<>'平台类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='plat_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='plat_type' AND dict_value='1' AND (dict_label<>'微信小程序' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='product_plat_type' AND (dict_name<>'产品平台类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='product_plat_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='product_plat_type' AND dict_value='1' AND (dict_label<>'微信' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='product_type' AND (dict_name<>'商品类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='product_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='product_type' AND dict_value='1' AND (dict_label<>'积分商品' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='punish_type' AND (dict_name<>'处罚类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='punish_type' AND dict_value='PUBLISH_INFO')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='punish_type' AND dict_value='PUBLISH_INFO' AND (dict_label<>'限制发布信息' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='qa_paper_status' AND (dict_name<>'问答卷状态' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='0')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='0' AND (dict_label<>'已保存(草稿)' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='1' AND (dict_label<>'待审核' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='2' AND (dict_label<>'审核通过' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='3')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='3' AND (dict_label<>'拒绝' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='question_type' AND (dict_name<>'题目类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='question_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='question_type' AND dict_value='1' AND (dict_label<>'选择题' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='question_type' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='question_type' AND dict_value='2' AND (dict_label<>'判断题' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='recharge_channel' AND (dict_name<>'充值渠道' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='recharge_channel' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='recharge_channel' AND dict_value='1' AND (dict_label<>'支付宝' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='recharge_channel' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='recharge_channel' AND dict_value='2' AND (dict_label<>'微信' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='report_type' AND (dict_name<>'举报类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='0')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='0' AND (dict_label<>'举报用户' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='1' AND (dict_label<>'举报群聊' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='2' AND (dict_label<>'举报圈子' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='3')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='3' AND (dict_label<>'举报说说 ' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='settlement_status' AND (dict_name<>'历史结算状态' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='0')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='0' AND (dict_label<>'待发放' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='1' AND (dict_label<>'发放成功' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='2' AND (dict_label<>'发放失败（中间状态）' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='3')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='3' AND (dict_label<>'终止发放' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='4')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='4' AND (dict_label<>'失败重发' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='task_type' AND (dict_name<>'任务类型' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='task_type' AND dict_value='0')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='task_type' AND dict_value='0' AND (dict_label<>'每日签到' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='task_type' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='task_type' AND dict_value='1' AND (dict_label<>'充值' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='withdraw_channel' AND (dict_name<>'提现渠道' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='withdraw_channel' AND dict_value='99')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_channel' AND dict_value='99' AND (dict_label<>'模拟渠道' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='withdraw_status' AND (dict_name<>'提现状态' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='0')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='0' AND (dict_label<>'在途' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='1')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='1' AND (dict_label<>'成功' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='2')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='2' AND (dict_label<>'失败' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='4')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='4' AND (dict_label<>'延时发放' OR status<>'0'))),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(((SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='5')<=1),1,NULL);
INSERT INTO mixun_platform_merge_guard(ok) SELECT IF((NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='5' AND (dict_label<>'提现已撤回' OR status<>'0'))),1,NULL);
-- 密询菜单定义：仅待执行脚本，本次没有写真实数据库或分配角色。
-- 复用若依 getRouters/权限树；不注册第二套前端主导航。
-- 执行前核对目标sys_menu结构、mixun路径是否已有其他归属；不要在生产库直接执行。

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


INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '认证审核状态','alipay_certify_audit_status','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='alipay_certify_audit_status');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 1,'待审核','0','alipay_certify_audit_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='alipay_certify_audit_status' AND dict_value='0');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 2,'通过','1','alipay_certify_audit_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='alipay_certify_audit_status' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 3,'不通过','2','alipay_certify_audit_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='alipay_certify_audit_status' AND dict_value='2');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '实名认证类型','alipay_certify_audit_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='alipay_certify_audit_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 1,'易盾认证','1','alipay_certify_audit_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='alipay_certify_audit_type' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 2,'支付宝刷脸','2','alipay_certify_audit_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='alipay_certify_audit_type' AND dict_value='2');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT 'app字典类型','app_dictionary_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='app_dictionary_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'下发APP参数','1','app_dictionary_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='app_dictionary_type' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'后端参数','2','app_dictionary_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='app_dictionary_type' AND dict_value='2');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT 'app是否','app_yes_no','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='app_yes_no');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'是','1','app_yes_no','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='app_yes_no' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'否','0','app_yes_no','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='app_yes_no' AND dict_value='0');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '举报奖励状态','complain_info_reward_status','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='complain_info_reward_status');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 1,'不需奖励','0','complain_info_reward_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_reward_status' AND dict_value='0');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 2,'待奖励水晶','1','complain_info_reward_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_reward_status' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 3,'已奖励','2','complain_info_reward_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_reward_status' AND dict_value='2');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '举报状态','complain_info_status','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='complain_info_status');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'未处理','0','complain_info_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='0');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'有效举报','1','complain_info_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'无效举报','2','complain_info_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='2');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'不处理','3','complain_info_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='complain_info_status' AND dict_value='3');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '设备类型','device_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='device_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'Android','1','device_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='device_type' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'IOS','2','device_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='device_type' AND dict_value='2');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '消息类型','msg_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='msg_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'文本消息','1','msg_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='msg_type' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'图片消息','2','msg_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='msg_type' AND dict_value='2');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'外部跳转','3','msg_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='msg_type' AND dict_value='3');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '附近说说操作类型','nearby_talk_op_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='nearby_talk_op_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'点赞','1','nearby_talk_op_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='nearby_talk_op_type' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'分享','2','nearby_talk_op_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='nearby_talk_op_type' AND dict_value='2');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '通知类型','notify_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='notify_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'系统消息','1','notify_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'被举报','2','notify_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='2');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'账号冻结','3','notify_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='3');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'账号恢复','4','notify_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='notify_type' AND dict_value='4');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '平台类型','plat_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='plat_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'微信小程序','1','plat_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='plat_type' AND dict_value='1');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '产品平台类型','product_plat_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='product_plat_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'微信','1','product_plat_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='product_plat_type' AND dict_value='1');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '商品类型','product_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='product_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'积分商品','1','product_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='product_type' AND dict_value='1');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '处罚类型','punish_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='punish_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'限制发布信息','PUBLISH_INFO','punish_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='punish_type' AND dict_value='PUBLISH_INFO');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '问答卷状态','qa_paper_status','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='qa_paper_status');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'已保存(草稿)','0','qa_paper_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='0');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'待审核','1','qa_paper_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'审核通过','2','qa_paper_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='2');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'拒绝','3','qa_paper_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='qa_paper_status' AND dict_value='3');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '题目类型','question_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='question_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'选择题','1','question_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='question_type' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'判断题','2','question_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='question_type' AND dict_value='2');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '充值渠道','recharge_channel','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='recharge_channel');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'支付宝','1','recharge_channel','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='recharge_channel' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'微信','2','recharge_channel','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='recharge_channel' AND dict_value='2');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '举报类型','report_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='report_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 3,'举报用户','0','report_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='0');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 2,'举报群聊','1','report_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 1,'举报圈子','2','report_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='2');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'举报说说 ','3','report_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='report_type' AND dict_value='3');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '历史结算状态','settlement_status','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='settlement_status');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 1,'待发放','0','settlement_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='0');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 2,'发放成功','1','settlement_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 3,'发放失败（中间状态）','2','settlement_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='2');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 4,'终止发放','3','settlement_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='3');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 5,'失败重发','4','settlement_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='settlement_status' AND dict_value='4');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '任务类型','task_type','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='task_type');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'每日签到','0','task_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='task_type' AND dict_value='0');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'充值','1','task_type','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='task_type' AND dict_value='1');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '提现渠道','withdraw_channel','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='withdraw_channel');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 1,'模拟渠道','99','withdraw_channel','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_channel' AND dict_value='99');
INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT '提现状态','withdraw_status','0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type='withdraw_status');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'在途','0','withdraw_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='0');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'成功','1','withdraw_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='1');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'失败','2','withdraw_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='2');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 0,'延时发放','4','withdraw_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='4');
INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT 5,'提现已撤回','5','withdraw_status','N','0','admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type='withdraw_status' AND dict_value='5');
COMMIT;
DROP TEMPORARY TABLE mixun_platform_merge_guard;
SET SESSION sql_mode=@mixun_old_sql_mode;
