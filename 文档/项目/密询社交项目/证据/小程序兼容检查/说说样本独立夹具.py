"""纯合成夹具：替换所有DB/API访问和工作根目录，不执行真实SQL/HTTP。"""
from pathlib import Path
import contextlib,io,json,tempfile,sys,importlib.util
from unittest.mock import patch
ROOT=next(p for p in Path(__file__).resolve().parents if (p/'scripts/mixun/prepare_social_uat.py').exists())
sys.path.insert(0,str(ROOT/'scripts/mixun'))
def scenario(kind):
 spec=importlib.util.spec_from_file_location('review_social_fixture',ROOT/'scripts/mixun/prepare_social_uat.py');m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
 with tempfile.TemporaryDirectory() as directory:
  base=Path(directory);private=base/'.runtime/mixun-migration/private';private.mkdir(parents=True)
  public=base/'文档/项目/密询社交项目/证据/本地验收样本.json';public.parent.mkdir(parents=True)
  public.write_text(json.dumps({'members':{'B':{'uid':'4364','mixunId':'MXUAT_SYNTHETIC_B'}},'privateCredentialFile':'.runtime/mixun-migration/private/credentials.json'}),encoding='utf8')
  (private/'member-session-B.json').write_text(json.dumps({'uid':'4364','token':'SYNTHETIC_TOKEN_NOT_REAL'}),encoding='utf8')
  m.ROOT=base;m.STATE=base/'state.json';m.platform_connection=lambda:({'host':'localhost','port':3306,'database':'ry-vue'},None)
  reads=[];writes=[];calls=[]
  def mysql(sql,connection=None):
   assert sql.startswith('SET SESSION TRANSACTION READ ONLY; START TRANSACTION READ ONLY;') and sql.rstrip().endswith('ROLLBACK;')
   assert not any(word in sql.upper() for word in ['INSERT ','UPDATE ','DELETE ','ALTER ','CREATE ']);reads.append(sql)
   if 'FROM w_user WHERE' in sql:return '1'
   if 'content LIKE' in sql:return ''
   if 'FROM w_nearby_talk_comment' in sql:return '103'
   return '101\t1\t0' if '-public' in sql else '102\t1\t1'
  def api(path,payload,token):
   calls.append(path);assert token=='SYNTHETIC_TOKEN_NOT_REAL'
   if path=='user/info/me':return 200,{'code':0,'data':{'user':{'uid':'4364'}}}
   if path=='nearbyTalk/publishingPolicy':return 200,{'code':0,'data':{'mode':'LOCAL_DIRECT','automaticAudit':False}}
   assert m.STATE.exists(),'首个业务写之前必须已有原子执行标记'
   state=json.loads(m.STATE.read_text(encoding='utf8'));assert state['pendingAction']
   writes.append((path,payload))
   if kind=='failure' and len(writes)==2:raise TimeoutError('synthetic-no-response')
   return 200,{'code':0,'data':None}
  m.mysql=mysql;m.call=api;out=io.StringIO()
  argv=['prepare_social_uat.py']+([] if kind=='plan' else ['--execute-reviewed-plan'])
  with patch.object(sys,'argv',argv),contextlib.redirect_stdout(out):
   if kind=='failure':
    try:m.main()
    except RuntimeError:pass
    else:raise AssertionError('接口超时不得成功')
    state=json.loads(m.STATE.read_text(encoding='utf8'));assert state['status']=='stopped-verify-before-resume' and state['pendingAction']=='publish-private';assert len(writes)==2
   else:m.main()
   if kind=='plan':assert not calls and not writes and not m.STATE.exists()
   if kind=='success':
    assert [w[0] for w in writes]==['nearbyTalk/save','nearbyTalk/save','nearbyTalk/comment']
    assert writes[0][1]['onlyOneself']==0 and writes[1][1]['onlyOneself']==1
    assert all(w[1].get('onlyFans',0)==0 for w in writes)
    assert json.loads(m.STATE.read_text(encoding='utf8'))['status']=='completed-api-and-readback-only'
   if kind!='plan':
    before=len(writes)
    try:m.main()
    except RuntimeError:pass
    else:raise AssertionError('已有标记不应重发')
    assert len(writes)==before
  assert 'SYNTHETIC_TOKEN_NOT_REAL' not in out.getvalue()
  if m.STATE.exists():assert 'SYNTHETIC_TOKEN_NOT_REAL' not in m.STATE.read_text(encoding='utf8')
  return {'case':kind,'result':'PASS','readOnlyQueries':len(reads),'businessWrites':len(writes),'realHttpOrDatabase':False}
if __name__=='__main__':print(json.dumps([scenario(k) for k in ['plan','success','failure']],ensure_ascii=False))
