"""仅合成临时凭据/数据库桩，不读取真实密码、不调用真实数据库或登录。"""
from pathlib import Path
import tempfile,importlib.util,sys,json,re,io,contextlib,bcrypt
from unittest.mock import patch
ROOT=next(p for p in Path(__file__).resolve().parents if (p/'scripts/mixun/repair_admin_uat_credentials.py').exists())
sys.path.insert(0,str(ROOT/'scripts/mixun'))
def scenario(kind):
 spec=importlib.util.spec_from_file_location('credential_repair_fixture',ROOT/'scripts/mixun/repair_admin_uat_credentials.py');m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
 with tempfile.TemporaryDirectory() as directory:
  base=Path(directory);private=base/'.runtime/mixun-migration/private';private.mkdir(parents=True);credential=private/'凭据.md';old='O'*32;credential.write_text('密码：`'+old+'`\n',encoding='utf8')
  report=base/'文档/项目/密询社交项目/证据/后台验收账号.json';report.parent.mkdir(parents=True);report.write_text(json.dumps({'privateCredentialFile':'.runtime/mixun-migration/private/凭据.md'}),encoding='utf8')
  constants=base/'ruoyi-backend/ruoyi-common/src/main/java/com/ruoyi/common/constant/UserConstants.java';constants.parent.mkdir(parents=True);constants.write_text('PASSWORD_MIN_LENGTH = 5; PASSWORD_MAX_LENGTH = 20;',encoding='utf8')
  m.ROOT=base;m.platform_connection=lambda:({'host':'localhost','port':3306,'database':'ry-vue'},None)
  password={'hash':bcrypt.hashpw(old.encode(),bcrypt.gensalt(rounds=4)).decode()};writes=[]
  def mysql(sql,connection=None):
   if sql.startswith('SELECT user_id'):return '102\tmixun_uat_5d65\t'+password['hash']+'\t0\t0\tmixun-uat-setup\t'+('0' if kind=='logged' else '1')
   if sql.startswith('SELECT password'):return password['hash']
   assert sql.startswith('START TRANSACTION; UPDATE sys_user SET password=') and sql.endswith('SELECT ROW_COUNT(); COMMIT;')
   for guard in ["user_id=102","user_name='mixun_uat_5d65'","create_by='mixun-uat-setup'","status='0'","del_flag='0'","login_date IS NULL",'BINARY password=BINARY']:assert guard in sql
   assert 'sys_user_role' not in sql and 'sys_role' not in sql and 'sys_menu' not in sql;assert (private/'credential-repair.json').exists()
   writes.append(sql)
   if kind=='changed0':return '0'
   password['hash']=re.search(r"SET password='([^']+)'",sql)[1]
   if kind=='unknown_commit':raise RuntimeError('synthetic-unknown-commit')
   return '1'
  m.mysql=mysql;output=io.StringIO();replace=Path.replace
  def replace_file(self,target):
   if kind=='file_failure' and self.name=='credential-repaired.pending':raise OSError('synthetic-file-failure')
   return replace(self,target)
  argv=['repair_admin_uat_credentials.py']+([] if kind=='plan' else ['--execute-reviewed-plan'])
  with patch.object(sys,'argv',argv),patch.object(Path,'replace',replace_file),contextlib.redirect_stdout(output):
   if kind in ['changed0','unknown_commit','file_failure','logged']:
    try:m.main()
    except (RuntimeError,OSError):pass
    else:raise AssertionError('failure must not report success')
   else:m.main()
   pending=private/'credential-repair.json'
   if kind in ['plan','logged']:assert not writes and not pending.exists()
   elif kind=='success':
    state=json.loads(pending.read_text(encoding='utf8'));assert state['status']=='verified' and 'newPassword' not in state
    stored=re.search(r'`([^`]+)`',credential.read_text(encoding='utf8'))[1];assert len(stored)==20 and bcrypt.checkpw(stored.encode(),password['hash'].encode());assert 'newPassword' not in report.read_text(encoding='utf8')
   else:
    state=json.loads(pending.read_text(encoding='utf8'));assert state['status']=='pending' and len(state['newPassword'])==20;assert credential.read_text(encoding='utf8')=='密码：`'+old+'`\n'
    if kind!='changed0':assert bcrypt.checkpw(state['newPassword'].encode(),password['hash'].encode())
   if kind not in ['plan','logged']:
    count=len(writes)
    try:m.main()
    except RuntimeError:pass
    else:raise AssertionError('reentry must stop')
    assert len(writes)==count
  assert old not in output.getvalue() and password['hash'] not in output.getvalue()
  return {'case':kind,'result':'PASS','conditionalUpdates':len(writes),'realDatabaseOrLogin':False}
if __name__=='__main__':print(json.dumps([scenario(k) for k in ['plan','success','changed0','unknown_commit','file_failure','logged']],ensure_ascii=False))
