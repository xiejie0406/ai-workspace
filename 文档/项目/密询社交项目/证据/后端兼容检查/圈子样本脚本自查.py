"""纯合成夹具，所有SQL/HTTP/WS均替换；不执行真实业务写入。"""
from pathlib import Path
import contextlib,io,json,sys,tempfile,importlib.util,hashlib
from unittest.mock import patch
ROOT=next(p for p in Path(__file__).resolve().parents if (p/'scripts/mixun/prepare_circle_uat.py').exists())
sys.path.insert(0,str(ROOT/'scripts/mixun'))
IMAGE='http://127.0.0.1:8096/profile/upload/mixun/4363/2026/12/06/'+'a'*32+'.png'
def scenario(kind):
 spec=importlib.util.spec_from_file_location('circle_fixture',ROOT/'scripts/mixun/prepare_circle_uat.py');m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);m.verify_sources()
 with tempfile.TemporaryDirectory() as work:
  base=Path(work);private=base/'.runtime/mixun-migration/private';private.mkdir(parents=True)
  public=base/'文档/项目/密询社交项目/证据/本地验收样本.json';public.parent.mkdir(parents=True)
  public.write_text(json.dumps({'members':{'B':{'uid':'4364','mixunId':'MXUAT_SYNTHETIC_B'}},'privateCredentialFile':'.runtime/mixun-migration/private/members.json'}),encoding='utf8')
  (private/'member-session-B.json').write_text(json.dumps({'uid':'4364','token':'SYNTHETIC_CIRCLE_TOKEN'}),encoding='utf8')
  m.ROOT=base;m.STATE=base/'state.json';m.verify_sources=lambda:None;m.platform_connection=lambda:({'host':'localhost','port':3306,'database':'ry-vue'},None)
  apiWrites=[];socketMessages=[];deliveryAcks=[];frames=[];current={}
  class Socket:
   def send(self,raw):
    frame=json.loads(raw)
    if frame['type']=='ack':deliveryAcks.append(frame);return
    assert m.STATE.exists();socketMessages.append(frame);current.update(frame);number=len(socketMessages)
    frames.extend([{'type':'ack','msgId':frame['msgId'],'id':str(9000+number)},{**frame,'fromUid':'4364','chatType':4,'deliveryId':str(5000+number)}])
   def recv(self):
    if kind=='timeout' and len(socketMessages)==2:raise TimeoutError('synthetic-unknown-commit')
    return json.dumps(frames.pop(0))
   def close(self):pass
  def mysql(sql,connection=None):
   assert sql.startswith('SET SESSION TRANSACTION READ ONLY; START TRANSACTION READ ONLY;') and sql.rstrip().endswith('ROLLBACK;')
   assert not any(v in sql.upper() for v in ['INSERT ','UPDATE ','DELETE ','ALTER '])
   if 'w_mixun_chat_request' in sql:return '0'
   if 'w_user_wallet_balance' in sql:return '38\t0\t0\t0.00\n0\n6'
   if 'w_user WHERE' in sql or 'w_chat_circle WHERE' in sql:return '1'
   if 'SELECT msg_id' in sql:return ''
   if 'CAST(id AS CHAR)' in sql:
    return '\t'.join([str(9000+len(socketMessages)),'4364','4','66713',str(current['msgType']),current.get('quoteMsgId',''),hashlib.sha256(current['msgContent'].encode()).hexdigest()])
   raise AssertionError('unexpected SQL')
  def api(path,body,token):
   assert token=='SYNTHETIC_CIRCLE_TOKEN'
   if path=='user/info/me':return 200,{'code':0,'data':{'user':{'uid':'4364'}}}
   assert path=='chatCircle/inOut' and body['id']=='66713' and m.STATE.exists();apiWrites.append(body['type']);return 200,{'code':0,'data':None}
  m.mysql=mysql;m.call=api;m.connect=lambda token:Socket();output=io.StringIO()
  argv=['prepare_circle_uat.py']+([] if kind=='plan' else ['--execute-reviewed-plan','--image-url',IMAGE])
  with patch.object(sys,'argv',argv),contextlib.redirect_stdout(output):
   if kind=='timeout':
    try:m.main()
    except RuntimeError:pass
    else:raise AssertionError('timeout reported success')
    state=json.loads(m.STATE.read_text(encoding='utf8'));assert state['status']=='stopped-verify-before-resume';assert state['pendingAction'].endswith('-image');assert len(socketMessages)==2
   else:m.main()
   if kind=='plan':assert not apiWrites and not socketMessages and not m.STATE.exists()
   else:
    assert apiWrites==[1,2]
    before=len(socketMessages)
    try:m.main()
    except RuntimeError:pass
    else:raise AssertionError('reentry accepted')
    assert len(socketMessages)==before
   if kind=='success':
    state=json.loads(m.STATE.read_text(encoding='utf8'));assert state['status']=='api-and-ws-readback-completed';assert len(state['accepted'])==len(socketMessages)==len(deliveryAcks)==3
    assert socketMessages[2]['quoteMsgId']==socketMessages[1]['msgId'];assert all(x['costPoints']==0 for x in state['accepted'])
  assert 'SYNTHETIC_CIRCLE_TOKEN' not in output.getvalue()
  if m.STATE.exists():assert 'SYNTHETIC_CIRCLE_TOKEN' not in m.STATE.read_text(encoding='utf8')
  return {'case':kind,'result':'PASS','socketMessageCount':len(socketMessages),'entryExit':apiWrites,'realDbHttpWs':False}
if __name__=='__main__':print(json.dumps([scenario(k) for k in ['plan','success','timeout']],ensure_ascii=False))
