-- 智慧医疗若依授权菜单增量。只交付文件，不自动执行。
-- 不创建用户、不开放注册、不写角色授权；先审核目标库与现有菜单，再显式改开关。
SET @medical_menu_apply = 0;
START TRANSACTION;
INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '智慧医疗',0,39,'medical',NULL,'Medical',1,0,'M','0','0','','people','migration',NOW(),'智慧医疗业务入口'
WHERE @medical_menu_apply=1 AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='medical');
SET @medical_root=(SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='medical' AND menu_type='M' ORDER BY menu_id LIMIT 1);

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '业务概览',@medical_root,1,'overview','medical/dashboard/index','MedicalOverview',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='overview');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '科室管理',@medical_root,2,'dept','medical/dept/list','MedicalDept',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='dept');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '医生管理',@medical_root,3,'doctor','medical/doctor/list','MedicalDoctor',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='doctor');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '排班管理',@medical_root,4,'schedule','medical/schedule/list','MedicalSchedule',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='schedule');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '挂号管理',@medical_root,5,'appointment','medical/appointment/list','MedicalAppointment',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='appointment');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '就诊人管理',@medical_root,6,'patient','medical/patient/patientInfo/list','MedicalPatient',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='patient');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '问诊管理',@medical_root,7,'consultation','medical/patient/consultation/list','MedicalConsultation',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='consultation');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '住院管理',@medical_root,8,'hospitalization','medical/patient/hospitalization/list','MedicalHospitalization',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='hospitalization');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '病历管理',@medical_root,9,'record','medical/record/list','MedicalRecord',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='record');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '费用管理',@medical_root,10,'expense','medical/expense/list','MedicalExpense',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='expense');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '体检管理',@medical_root,11,'physicalexamination','medical/physicalexamination/list','MedicalExamination',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='physicalexamination');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '医疗统计',@medical_root,12,'statistics','medical/echarts/list','MedicalStatistics',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='statistics');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '视频管理',@medical_root,13,'movie','medical/system/movie/list','MedicalMovie',1,0,'C','0','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='movie');

INSERT INTO sys_menu(menu_name,parent_id,order_num,path,component,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT '视频播放',@medical_root,14,'movie-player','medical/system/movie/assignVideo','MedicalMoviePlayer',1,0,'C','1','0','medical:legacy:manage','list','migration',NOW(),'医疗业务迁移；仅受权管理人员'
WHERE @medical_menu_apply=1 AND @medical_root IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=@medical_root AND path='movie-player');

COMMIT;
