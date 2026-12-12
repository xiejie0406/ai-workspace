"""恢复同名医疗开发库及最小测试身份；默认只生成计划，执行必须另有明确用户批准。"""
from pathlib import Path
import argparse
import hashlib
import json
import os
import secrets
import subprocess
import bcrypt
from inspect_environment import ROOT, local_env, config, query

SCHEMA = ROOT / 'ruoyi-backend/ruoyi-medical/src/main/resources/db/manual/medical-development-schema.sql'
BINDING = ROOT / 'ruoyi-backend/ruoyi-medical/src/main/resources/db/manual/medical-user-link.sql'
MENU = ROOT / 'ruoyi-backend/sql/ruoyi-medical-menu.sql'
EVIDENCE = ROOT / '文档/项目/智慧医疗项目/证据'
PLAN = EVIDENCE / '开发库恢复计划.json'
STATE = ROOT / '.runtime/medical-live/test-environment-apply.json'
ACCOUNTS = [('medical_uat_patient', '医疗验收患者甲', 9000011), ('medical_uat_b', '医疗验收患者乙', 9000012)]


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def write_state(state):
    STATE.parent.mkdir(parents=True, exist_ok=True)
    STATE.write_text(json.dumps(state, ensure_ascii=False, indent=2) + '\n', 'utf-8')


def plan():
    data = {
        'date': '2026-12-06', 'executed': False, 'requiresExplicitApproval': True,
        'database': 'medical-test-v1', 'host': '本机MySQL3306', 'existingDatabaseVerifiedMissing': True,
        'structure': '源码推导的21业务表+1身份绑定表；不是原库备份，不恢复历史数据',
        'platform': '现有ry-vue只新增医疗菜单、两名无角色患者测试账号，既有admin不改密码/角色',
        'accounts': [{'username': name, 'nickname': nick, 'legacyId': legacy, 'backendRoles': []} for name, nick, legacy in ACCOUNTS],
        'adminBinding': {'platformUserId': 1, 'legacyId': 9000010, 'existingRoleChanged': False},
        'businessSamples': '仅后续页面/接口操作建立明确医疗验收前缀的合成记录；不发送短信/邮件、不真实支付',
        'files': [{'path': str(p.relative_to(ROOT)).replace('\\', '/'), 'sha256': sha(p)} for p in [SCHEMA, BINDING, MENU]],
        'stoppingConditions': ['目标不是本机原名开发库', '原名库已存在或发现未知数据', '平台已有同名测试账号/医疗菜单', '审阅后脚本哈希发生变化'],
        'recovery': '每阶段记录新增对象；不自动DROP库/表，不自动删除账号，不覆盖原记录；清理需按样本清单另行明确',
    }
    EVIDENCE.mkdir(parents=True, exist_ok=True)
    PLAN.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', 'utf-8')
    print(json.dumps({'planWritten': True, 'executed': False, 'tables': 22, 'patientAccounts': 2, 'existingAccountsModified': 0}))


def apply():
    previous = json.loads(PLAN.read_text('utf-8'))
    for item in previous['files']:
        if sha(ROOT / item['path']) != item['sha256']:
            raise SystemExit('计划审阅后输入脚本已变化，停止执行并重新审阅')
    values = local_env()
    platform = config(values['RUOYI_DB_URL'], values['RUOYI_DB_USERNAME'], values['RUOYI_DB_PASSWORD'])
    if platform['database'] != 'ry-vue' or platform['port'] != 3306:
        raise SystemExit('平台目标不符，停止')
    medical = {**platform, 'database': 'medical-test-v1'}
    if query(platform, "SELECT SCHEMA_NAME FROM information_schema.SCHEMATA WHERE SCHEMA_NAME='medical-test-v1'", False):
        raise SystemExit('原名数据库已存在，停止避免覆盖；先核对来源')
    if query(platform, "SELECT user_id FROM sys_user WHERE user_name IN ('medical_uat_patient','medical_uat_b','medical_uat_patient_b')"):
        raise SystemExit('同名测试账号已存在，停止避免覆盖')
    if query(platform, "SELECT menu_id FROM sys_menu WHERE path='medical' OR component LIKE 'medical/%'"):
        raise SystemExit('医疗菜单已存在，停止避免覆盖')
    state = {'date': '2026-12-06', 'source': '用户另行明确批准的源码推导本地开发验证', 'completedSteps': [], 'accounts': []}
    write_state(state)
    query(platform, "CREATE DATABASE `medical-test-v1` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci", False)
    state['completedSteps'].append('创建原名本机开发库，未恢复历史记录')
    write_state(state)
    query(medical, "SET @medical_development_schema_confirm='SOURCE_DERIVED_SYNTHETIC_ONLY';\n" + SCHEMA.read_text('utf-8-sig'))
    query(medical, BINDING.read_text('utf-8-sig'))
    state['completedSteps'].append('创建21源码推导业务表及显式身份绑定表')
    write_state(state)
    private = ROOT / '.runtime/medical-live/private'
    private.mkdir(parents=True, exist_ok=True)
    owner = subprocess.run(['whoami'], capture_output=True, text=True, check=True).stdout.strip()
    acl = subprocess.run(['icacls', str(private), '/inheritance:r', '/grant:r', owner + ':(OI)(CI)F'], capture_output=True)
    if acl.returncode:
        raise SystemExit('无法建立测试凭据独占目录；已创建开发结构，账号阶段未执行')
    credentials = {}
    for name, nickname, legacy in ACCOUNTS:
        password = secrets.token_urlsafe(12)  # 16字符，遵循若依现有5..20长度限制。
        encoded = bcrypt.hashpw(password.encode(), bcrypt.gensalt(rounds=12)).decode()
        sql = f"START TRANSACTION; INSERT INTO sys_user(user_name,nick_name,user_type,password,status,del_flag,create_by,create_time,remark) VALUES('{name}','{nickname}','00','{encoded}','0','0','medical-uat',NOW(),'本机医疗合成验收账号，无后台角色'); SELECT LAST_INSERT_ID(); COMMIT;"
        user_id = int(query(platform, sql)[0][0])
        query(medical, f'INSERT INTO medical_user_link(platform_user_id,legacy_user_id,enabled) VALUES({user_id},{legacy},1)')
        state['accounts'].append({'username': name, 'platformUserId': user_id, 'legacyUserId': legacy, 'backendRoles': []})
        credentials[name] = {'username': name, 'password': password, 'platformUserId': user_id, 'legacyUserId': legacy}
        (private / 'test-credentials.json').write_text(json.dumps(credentials, ensure_ascii=False, indent=2), 'utf-8')
        write_state(state)
    query(medical, 'INSERT INTO medical_user_link(platform_user_id,legacy_user_id,enabled) VALUES(1,9000010,1)')
    menu_sql = MENU.read_text('utf-8-sig').replace('SET @medical_menu_apply = 0;', 'SET @medical_menu_apply = 1;', 1)
    query(platform, menu_sql)
    state['completedSteps'].append('新增两名无角色患者账号、三条医疗身份绑定及医疗菜单；未改管理员原密码/角色')
    state['tableCount'] = int(query(medical, 'SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE()')[0][0])
    state['medicalMenuCount'] = int(query(platform, "SELECT COUNT(*) FROM sys_menu WHERE path='medical' OR component LIKE 'medical/%'")[0][0])
    state['businessRowsSeeded'] = 0
    state['success'] = True
    write_state(state)
    print(json.dumps({'success': True, 'tables': state['tableCount'], 'patientAccounts': len(state['accounts']), 'medicalMenus': state['medicalMenuCount'], 'businessRowsSeeded': 0}))


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--apply', action='store_true')
    parser.add_argument('--approval', choices=['medical-local-development-20261206'])
    args = parser.parse_args()
    if args.apply:
        if not args.approval:
            parser.error('实际执行还需明确用户批准；默认只生成计划')
        apply()
    else:
        plan()
