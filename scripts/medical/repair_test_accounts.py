"""只纠正本轮已批准合成账号的凭据长度；不修改管理员或放宽平台规则。"""
from pathlib import Path
import json
import secrets
import bcrypt
from inspect_environment import ROOT, local_env, config, query

state_file = ROOT / '.runtime/medical-live/test-environment-apply.json'
state = json.loads(state_file.read_text('utf-8'))
private_file = ROOT / '.runtime/medical-live/private/test-credentials.json'
credentials = json.loads(private_file.read_text('utf-8'))
values = local_env()
platform = config(values['RUOYI_DB_URL'], values['RUOYI_DB_USERNAME'], values['RUOYI_DB_PASSWORD'])
fixed = {}
for row in state['accounts']:
    user_id = int(row['platformUserId'])
    if user_id not in (100, 101) or row['legacyUserId'] not in (9000011, 9000012):
        raise SystemExit('已批准合成样本标识不符，停止')
    found = query(platform, f"SELECT user_name,create_by,remark FROM sys_user WHERE user_id={user_id}")
    if len(found) != 1 or found[0][1] != 'medical-uat' or '合成验收账号' not in found[0][2]:
        raise SystemExit('账号不属于本轮合成样本，停止')
    if query(platform, f'SELECT role_id FROM sys_user_role WHERE user_id={user_id}'):
        raise SystemExit('合成患者被赋予角色，停止并核实')
    name = 'medical_uat_patient' if row['legacyUserId'] == 9000011 else 'medical_uat_b'
    password = secrets.token_urlsafe(12)
    assert 2 <= len(name) <= 20 and 5 <= len(password) <= 20
    encoded = bcrypt.hashpw(password.encode(), bcrypt.gensalt(rounds=12)).decode()
    query(platform, f"UPDATE sys_user SET user_name='{name}',password='{encoded}',update_by='medical-uat',update_time=NOW() WHERE user_id={user_id} AND create_by='medical-uat'")
    fixed[name] = {'username': name, 'password': password, 'platformUserId': user_id, 'legacyUserId': row['legacyUserId']}
    row['username'] = name
private_file.write_text(json.dumps(fixed, ensure_ascii=False, indent=2), 'utf-8')
state['credentialLengthCorrection'] = {'reason': '遵循平台用户名2..20/密码5..20限制', 'existingRealAccountsChanged': False, 'platformRulesRelaxed': False}
state_file.write_text(json.dumps(state, ensure_ascii=False, indent=2) + '\n', 'utf-8')
print(json.dumps({'correctedSyntheticAccounts': len(fixed), 'usernameLengthsValid': True, 'passwordLengthsValid': True, 'adminChanged': False, 'platformRulesChanged': False}))
