"""脚本实现者自测，不是独立复核；只合成凭据、mock，无DB/HTTP/真实ACL操作。"""
from pathlib import Path
import contextlib,copy,importlib.util,io,json,re,subprocess,sys,tempfile,unittest
from unittest.mock import patch
ROOT=Path(__file__).resolve().parents[5];sys.path.insert(0,str(ROOT/'scripts/mixun'))
spec=importlib.util.spec_from_file_location('admin_uat_target',ROOT/'scripts/mixun/prepare_admin_uat.py')
m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
PLAN=json.loads((ROOT/'文档/项目/密询社交项目/证据/后台验收账号准备计划.json').read_text(encoding='utf8'))
PAGES=json.loads((ROOT/'文档/项目/密询社交项目/证据/菜单与页面映射.json').read_text(encoding='utf8'))['pages']

class AdminUatPreparationTest(unittest.TestCase):
 def context(self):
  return {'menus':copy.deepcopy(PLAN['grantedMenus']),'columns':{},'pages':PAGES,'uniqueNameIndexes':{'user_name':False,'role_key':False,'role_name':False},'baseline':copy.deepcopy(PLAN['beforeOldRowDigests'])}
 def test_exact_122_scope_and_other_project_or_menu_drift_rejected(self):
  rows=copy.deepcopy(PLAN['grantedMenus']);m.validate_menus(rows,PAGES)
  for mutate in ['permission','id','extra']:
   bad=copy.deepcopy(rows)
   if mutate=='permission':next(r for r in bad if r['perms'])['perms']='system:user:edit'
   if mutate=='id':bad[-1]['menu_id']='999999999'
   if mutate=='extra':bad.append(copy.deepcopy(bad[-1]))
   with self.assertRaises(RuntimeError):m.validate_menus(bad,PAGES)
 def test_existing_username_or_role_stops_inspection(self):
  def query(sql,**kw):
   if 'FROM sys_user WHERE user_name=' in sql:return '1\n0'
   return ''
  with patch.object(m,'mysql',side_effect=query),patch.object(m,'validate_schema'),patch.object(m,'validate_menus'),patch.object(m,'capture_baseline') as baseline:
   # Real engine/schema reads are irrelevant to the collision branch, supply inert structure.
   def response(sql,**kw):
    if 'information_schema.tables' in sql:return '\n'.join(t+'\tInnoDB' for t in m.TABLE_KEYS)
    if 'information_schema.triggers' in sql:return '0'
    if 'information_schema.columns' in sql or 'information_schema.statistics' in sql:return ''
    if sql==m.MENU_QUERY:return '\n'.join('\t'.join(r[k] for k in ['menu_id','parent_id','perms','menu_type','component','path','status','visible']) for r in PLAN['grantedMenus'])
    if 'FROM sys_user WHERE user_name=' in sql:return '1\n0'
    raise AssertionError('unexpected query; no SQL body logged')
   with patch.object(m,'mysql',side_effect=response):
    with self.assertRaises(RuntimeError):m.inspect_target(({'host':'localhost','port':3306,'database':'ry-vue'},{}))
   baseline.assert_not_called()
 def test_wrong_database_target_never_queries(self):
  with patch.object(m,'mysql') as query:
   with self.assertRaises(RuntimeError):m.inspect_target(({'host':'localhost','port':3307,'database':'ry-vue'},{}))
   query.assert_not_called()
 def test_login_url_rejects_credentials_query_and_remote(self):
  for url in ['https://example.invalid/login','http://name:secret@localhost/login','http://localhost/login?token=fixture']:
   with self.assertRaises(RuntimeError):m.validate_login_url(url)
  self.assertEqual('http://localhost:12345/login',m.validate_login_url('http://localhost:12345/login'))
 def run_case(self,case):
  with tempfile.TemporaryDirectory() as name:
   root=Path(name);private=root/'private';private.mkdir();e=root/'evidence';e.mkdir()
   context=self.context();connection=({'host':'localhost','port':3306,'database':'ry-vue','user':'fixture'},{});stdout=io.StringIO();transactions=[]
   def transact(sql,conn):
    self.assertIs(connection,conn);transactions.append(sql)
    self.assertTrue(sql.count('START TRANSACTION;')==sql.count('COMMIT;')==1)
    self.assertTrue('GET_LOCK(' in sql and '--force' not in sql)
    self.assertTrue(not re.search(r'(?:^|;)\s*(?:UPDATE|DELETE|REPLACE|TRUNCATE|DROP)\b',sql,re.I),'仅新增；禁止输出SQL正文')
    self.assertTrue(sql.count('SELECT COUNT(*) FROM sys_menu WHERE ')==122)
    start=sql.index('START TRANSACTION;');first_insert=sql.index('INSERT INTO sys_role(')
    self.assertLess(sql.index('SET TRANSACTION ISOLATION LEVEL REPEATABLE READ;'),start)
    for menu in context['menus']:
     lock=sql.index('SELECT menu_id INTO @mixun_admin_menu_lock FROM sys_menu WHERE menu_id='+menu['menu_id']+' FOR SHARE;')
     guard=sql.index('SELECT COUNT(*) FROM sys_menu WHERE menu_id='+menu['menu_id']+' AND')
     self.assertTrue(start<lock<guard<first_insert,'每个菜单必须在事务内先锁再guard再建角色；不输出SQL')
    ids=re.findall(r'\(@mixun_admin_role,(\d+)\)',sql)
    self.assertTrue(len(ids)==122 and set(ids)=={r['menu_id'] for r in context['menus']})
    self.assertTrue('@mixun_admin_user>1' in sql and '@mixun_admin_role>1' in sql)
    self.assertTrue('sys_user_post WHERE user_id=@mixun_admin_user' in sql and 'sys_role_dept WHERE role_id=@mixun_admin_role' in sql)
    self.assertTrue("1000,'5',1,1,'0','0'" in sql and "'00',NULL," in sql)
    if case=='transaction-failure':raise RuntimeError('fixture transaction failed')
    return 777,888
   def verify(conn,uid,rid,menus,encoded,pages):
    self.assertIs(conn,connection);self.assertEqual((777,888),(uid,rid));self.assertEqual(122,len(menus))
    private_text=(private/'凭据.md').read_text(encoding='utf8');pwd=re.search(r'密码：`([^`]+)`',private_text)[1]
    self.assertTrue(m.bcrypt.checkpw(pwd.encode(),encoded.encode()),'真实bcrypt验证；不输出凭据')
   def baseline(conn,columns,exclude=None):
    self.assertIs(conn,connection)
    result=copy.deepcopy(context['baseline'])
    if exclude:
     self.assertTrue('user_id<>777' in exclude['sys_user'] and 'role_id<>888' in exclude['sys_role'])
     if case=='old-row-change':result['sys_user']['sha256']='0'*64
    else:
     for t,delta in {'sys_user':1,'sys_role':1,'sys_user_role':1,'sys_role_menu':122}.items():result[t]['count']+=delta
    return result
   with patch.object(m,'ROOT',root),patch.object(m,'REPORT',e/'report.json'),patch.object(m,'DOCUMENT',root/'账号入口.md'),patch.object(m,'COORDINATOR',root/'coordinator.json'),patch.object(m,'private_directory',return_value=private),patch.object(m,'run_transaction',side_effect=transact),patch.object(m,'verify_created',side_effect=verify),patch.object(m,'capture_baseline',side_effect=baseline),contextlib.redirect_stdout(stdout):
    if case in ['transaction-failure','old-row-change']:
     with self.assertRaises(RuntimeError):m.execute(context,connection,'http://localhost:12345/login')
    else:m.execute(context,connection,'http://localhost:12345/login')
    before=len(transactions)
    with self.assertRaises(RuntimeError):m.execute(context,connection,'http://localhost:12345/login')
    self.assertEqual(before,len(transactions),'重复执行不再写DB')
   text=(private/'凭据.md').read_text(encoding='utf8');pwd=re.search(r'密码：`([^`]+)`',text)[1]
   self.assertTrue(pwd not in stdout.getvalue(),'日志不得含凭据')
   for public in list(e.glob('*'))+list(root.glob('*.md')):
    self.assertTrue(pwd not in public.read_text(encoding='utf8'),'公开文件不得含凭据')
   state=json.loads((root/'coordinator.json').read_text(encoding='utf8'))
   if case=='success':
    self.assertEqual('verified',state['status']);report=json.loads((e/'report.json').read_text(encoding='utf8'));self.assertEqual(122,report['menuAssignments']);self.assertTrue(report['oldRowsUnchanged']);self.assertTrue((root/'账号入口.md').is_file())
   else:self.assertEqual('failed-or-commit-unknown-verify-before-resume',state['status']);self.assertFalse((e/'report.json').exists())
 def test_success_ordinary_role_exact_menus_private_password_repeat_stops(self):self.run_case('success')
 def test_transaction_failure_preserves_pending_without_public_success(self):self.run_case('transaction-failure')
 def test_changed_old_rows_are_not_claimed_unchanged(self):self.run_case('old-row-change')
 def test_post_menu_drift_and_same_name_conflict_never_report_success(self):
  connection=({'host':'localhost','port':3306,'database':'ry-vue','user':'fixture'},{});menus=copy.deepcopy(PLAN['grantedMenus'])
  for case in ['clean','menu-drift','duplicate-name']:
   def query(sql,**kw):
    self.assertIs(connection,kw['connection'])
    if sql.startswith('SELECT COUNT(*) FROM sys_user WHERE user_name='):return '2\n1\n1' if case=='duplicate-name' else '1\n1\n1'
    if sql==m.MENU_QUERY:
     rows=copy.deepcopy(menus)
     if case=='menu-drift':next(r for r in rows if r['perms'])['perms']='system:user:edit'
     return '\n'.join('\t'.join(r[k] for k in ['menu_id','parent_id','perms','menu_type','component','path','status','visible']) for r in rows)
    if sql.startswith('SELECT u.user_name'):return '\t'.join([m.USERNAME,'00','1','0','0','1',m.ROLE_KEY,'5','0','0','888'])
    if sql.startswith('SELECT role_id,menu_id'):return '\n'.join('888\t'+r['menu_id'] for r in menus)
    raise AssertionError('unexpected readonly query; SQL suppressed')
   with patch.object(m,'mysql',side_effect=query):
    if case=='clean':m.verify_created(connection,777,888,menus,'fixture-encoded',PAGES)
    else:
     with self.assertRaises(RuntimeError):m.verify_created(connection,777,888,menus,'fixture-encoded',PAGES)
 def test_mysql_client_disables_reconnect_and_hides_error_body(self):
  conn=({'host':'localhost','port':3306,'database':'ry-vue','user':'fixture'},{});observed=[]
  def run(args,**kw):
   observed.append(args);self.assertTrue('--binary-mode' in args and '--skip-reconnect' in args and '--force' not in args)
   return subprocess.CompletedProcess(args,1,stdout=b'',stderr=b'ERROR 1048 fixture-private-credential')
  with patch.object(m.subprocess,'run',side_effect=run):
   with self.assertRaises(RuntimeError) as caught:m.run_transaction('fixture',conn)
  self.assertTrue('fixture-private-credential' not in str(caught.exception));self.assertTrue('1048' in str(caught.exception));self.assertEqual(1,len(observed))
 def test_default_main_generates_no_credentials_or_marker(self):
  with tempfile.TemporaryDirectory() as name:
   root=Path(name);conn=({'host':'localhost','port':3306,'database':'ry-vue'},{});out=io.StringIO()
   with patch.object(m,'PLAN',root/'plan.json'),patch.object(m,'platform_connection',return_value=conn),patch.object(m,'inspect_target',return_value=self.context()),patch.object(m,'private_directory') as private,patch.object(sys,'argv',['fixture']),contextlib.redirect_stdout(out):m.main()
   private.assert_not_called();self.assertFalse(json.loads((root/'plan.json').read_text(encoding='utf8'))['generatedCredentials'])
if __name__=='__main__':unittest.main(verbosity=2)
