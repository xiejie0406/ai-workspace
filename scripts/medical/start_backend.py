"""启动仅启用医疗的本机若依通道；复用已有MySQL/Redis，不初始化数据。"""
from pathlib import Path
import hashlib
import json
import os
import socket
import subprocess
import yaml
from urllib.parse import urlsplit, unquote, parse_qsl, urlunsplit
from inspect_environment import ROOT, local_env

PORT = 18103
RUNTIME = ROOT / '.runtime/medical-live'
MODULES = {'interview', 'fashion', 'aden', 'aps', 'aipicture', 'aippt', 'paismart', 'paiflow', 'paiagent', 'paicli', 'knowflow', 'mixun'}


def flags(node, prefix):
    result = []
    if isinstance(node, dict):
        for key, value in node.items():
            if key == 'enabled':
                result.append('--' + prefix + '.enabled=false')
            elif isinstance(value, dict):
                result += flags(value, prefix + '.' + key)
    return result


def checked_mysql_url(url, require_medical_database=True):
    """只解析，不连接；拒绝远程/多主机、URL内身份和自动建库。错误不回显连接串。"""
    if not isinstance(url, str) or not url.startswith('jdbc:mysql://'):
        raise ValueError('医疗连接必须使用显式MySQL JDBC URL')
    try:
        parsed = urlsplit(url.removeprefix('jdbc:'))
        port = parsed.port
        host = parsed.hostname
    except ValueError:
        raise ValueError('医疗MySQL连接格式无效') from None
    if host not in {'localhost', '127.0.0.1', '::1'} or port is not None and not 1 <= port <= 65535:
        raise ValueError('医疗连接仅允许已批准的本机MySQL')
    if parsed.username is not None or parsed.password is not None or parsed.fragment:
        raise ValueError('医疗URL不得携带身份或片段，请使用专用环境变量')
    database = unquote(parsed.path.removeprefix('/'))
    if not database or '/' in database or require_medical_database and database != 'medical-test-v1':
        raise ValueError('医疗连接必须明确使用已批准的medical-test-v1')
    for key, value in parse_qsl(parsed.query, keep_blank_values=True):
        option = key.lower()
        if option == 'createdatabaseifnotexist' and value.lower() != 'false':
            raise ValueError('医疗启动不允许URL自动建库')
        if option in {'user', 'username', 'password', 'database', 'databasename', 'catalog', 'schema', 'currentschema', 'connectioninitsql', 'initsql'}:
            raise ValueError('医疗URL含不允许的身份、目标库或初始化覆盖参数')
    return parsed


def resolve_runtime_environment(process_environment=None, workspace_values=None):
    """当前工作区配置与显式环境优先；无医疗配置时复用本机平台身份，仅换批准库名。"""
    env = dict(os.environ if process_environment is None else process_environment)
    values = (local_env() if (ROOT / '.env').is_file() else {}) if workspace_values is None else workspace_values
    for key, value in values.items():
        # 沿用原通道规则：工作区平台配置覆盖继承值，防止拿到其他通道的全局平台连接。
        if key.startswith(('RUOYI_DB_', 'RUOYI_MANAGED_SECRET_')):
            env[key] = value
        elif key.startswith('MEDICAL_DATASOURCE_') and not env.get(key):
            env[key] = value
    keys = ['MEDICAL_DATASOURCE_URL', 'MEDICAL_DATASOURCE_USERNAME', 'MEDICAL_DATASOURCE_PASSWORD']
    configured = [bool(env.get(key)) for key in keys]
    if any(configured) and not all(configured):
        raise ValueError('医疗显式配置不完整，须同时提供URL、用户名和密码，未混用平台凭据')
    if all(configured):
        checked_mysql_url(env[keys[0]])
    else:
        platform_keys = ['RUOYI_DB_URL', 'RUOYI_DB_USERNAME', 'RUOYI_DB_PASSWORD']
        if not all(env.get(key) for key in platform_keys):
            raise ValueError('当前工作区缺少完整本机平台数据库配置，未读取旧工程配置')
        parsed = checked_mysql_url(env[platform_keys[0]], require_medical_database=False)
        env[keys[0]] = 'jdbc:' + urlunsplit(parsed._replace(path='/medical-test-v1'))
        env[keys[1]] = env[platform_keys[1]]
        env[keys[2]] = env[platform_keys[2]]
        checked_mysql_url(env[keys[0]])
    for key in list(env):
        if key.lower().split('_')[0] in MODULES and key.endswith('_ENABLED'):
            env[key] = 'false'
    env['MEDICAL_ENABLED'] = 'true'
    env['RUOYI_LOCAL_CAPTCHA_DEBUG_ENABLED'] = 'true'
    return env


def main():
    with socket.socket() as probe:
        if probe.connect_ex(('127.0.0.1', PORT)) == 0:
            raise SystemExit('医疗端口已占用；未停止任何进程')
    artifact_file = ROOT / '.runtime/medical-live-runtime-artifact.json'
    artifact = json.loads(artifact_file.read_text('utf-8-sig'))
    jar = Path(artifact['artifact']).resolve(strict=True)
    expected_root = (RUNTIME / 'releases').resolve()
    if not jar.is_relative_to(expected_root) or hashlib.sha256(jar.read_bytes()).hexdigest() != artifact['sha256']:
        raise SystemExit('不可变运行包路径或哈希不符')
    try:
        env = resolve_runtime_environment()
    except ValueError as error:
        raise SystemExit(str(error)) from None
    off = set('--' + module + '.enabled=false' for module in MODULES)
    resources = ROOT / 'ruoyi-backend/ruoyi-admin/src/main/resources'
    for file in resources.glob('application*.yml'):
        data = yaml.safe_load(file.read_text('utf-8-sig')) or {}
        for module in MODULES:
            if module in data:
                off.update(flags(data[module], module))
    java = subprocess.run(['where.exe', 'java'], text=True, capture_output=True, check=True).stdout.splitlines()[0]
    # 只为当前医疗进程隔离本机验证码辅助目录；不改其他通道共享目录ACL。
    java_home = RUNTIME / 'private/java-home'
    java_home.mkdir(parents=True, exist_ok=True)
    arguments = [java, '-Duser.home=' + str(java_home), '-Xms256m', '-Xmx1536m', '-jar', str(jar), '--server.address=127.0.0.1',
                 '--server.port=' + str(PORT), '--spring.profiles.active=druid,local,medical',
                 '--medical.enabled=true', '--spring.quartz.auto-startup=false', '--spring.quartz.job-store-type=memory',
                 '--spring.flyway.enabled=false', '--spring.sql.init.mode=never', '--logging.level.com.ruoyi=info',
                 *sorted(off)]
    RUNTIME.mkdir(parents=True, exist_ok=True)
    stdout = (RUNTIME / 'backend.out.log').open('ab')
    stderr = (RUNTIME / 'backend.err.log').open('ab')
    process = subprocess.Popen(arguments, cwd=RUNTIME, env=env, stdin=subprocess.DEVNULL, stdout=stdout,
                               stderr=stderr, creationflags=subprocess.CREATE_NO_WINDOW)
    stdout.close()
    stderr.close()
    state = {'pid': process.pid, 'port': PORT, 'url': f'http://127.0.0.1:{PORT}', 'artifactSha256': artifact['sha256'],
             'artifact': str(jar), 'profiles': 'druid,local,medical', 'enabledBusiness': 'medical',
             'otherBusinessEnabledFlags': sorted(off), 'databaseInitialized': False, 'quartzAutoStartup': False,
             'captchaDebugRoot': str(java_home / '.ruoyi-local-captcha' / str(PORT))}
    (RUNTIME / 'backend-process.json').write_text(json.dumps(state, ensure_ascii=False, indent=2) + '\n', 'utf-8')
    print(json.dumps({'startedPid': process.pid, 'port': PORT, 'business': 'medical', 'databaseInitialized': False}))


if __name__ == '__main__':
    main()
