"""固定B→66713圈子的3条免费消息样本；默认仅只读计划，根执行者复核后才执行。"""
from __future__ import annotations
import argparse, hashlib, json, time, re
from urllib.parse import urlsplit
from db_bridge import ROOT, platform_connection, mysql
from probe_member_login import call

UID, CIRCLE = 4364, 66713
PREFIX = 'MXUAT-CIRCLE66713-01'
STATE = ROOT/'.runtime/mixun-verification/circle-66713-uat.json'
SOURCE_HASHES = {'ruoyi-backend/ruoyi-mixun/src/main/java/com/ruoyi/mixun/chat/websocket/ChatMessageService.java': '68060148c495984478d22165464631b264cb3f48e556d12f3dedd61d2f0104ff', 'ruoyi-backend/ruoyi-mixun/src/main/java/com/ruoyi/mixun/api/ChatMsgApi.java': '9e68a1b4c1d9f50b60ac1a1a44504cc329449d07067c90275d62ee89fdb70330', 'ruoyi-backend/ruoyi-mixun/src/main/java/com/ruoyi/mixun/chat/websocket/MixunSocketHandler.java': '56285ac5028c53a036fc5ca8861879a318ae1216ac3047ec6e34458efb063e28', 'ruoyi-backend/ruoyi-mixun/src/main/java/com/ruoyi/mixun/api/ChatCircleApi.java': 'bc7467dcbb115e54d011cea14d014f1ad3682f99b4513bcd7465e3cf21e07566'}  # 由准备脚本时的实际源码SHA固定，不由执行模式自动刷新。

def literal(value): return "'"+str(value).replace('\\','\\\\').replace("'","\\'")+"'"
def verify_sources():
    for path, expected in SOURCE_HASHES.items():
        if hashlib.sha256((ROOT/path).read_bytes()).hexdigest()!=expected:
            raise RuntimeError('费用/协议源码已变化，先重新复核，不自动沿用旧计划')
def image_url(value):
    if not value:return None
    parsed=urlsplit(value)
    if parsed.scheme!='http' or parsed.hostname not in ('localhost','127.0.0.1') or parsed.port!=8096 or parsed.username or parsed.password or parsed.query or parsed.fragment:
        raise RuntimeError('仅接受本机已实际上传图片URL')
    if not re.fullmatch(r'/profile/upload/mixun/4363/\d{4}/\d{2}/\d{2}/[a-f0-9]{32}\.(png|jpg|jpeg|gif|bmp)', parsed.path):
        raise RuntimeError('仅沿用已批准A本地上传图片，不上传新文件或使用外部图片')
    return value
def messages(image):
    ids=[PREFIX+'-'+suffix for suffix in ('text','image','quote')]
    return [
        {'type':'circleChat','groupId':str(CIRCLE),'msgId':ids[0],'clientMsgId':ids[0],'msgType':1,'opType':1,'msgContent':'【本地圈子验收】B的受控文字；本组3条发送各0积分，不代表实名认证。'},
        {'type':'circleChat','groupId':str(CIRCLE),'msgId':ids[1],'clientMsgId':ids[1],'msgType':2,'opType':1,'msgContent':image or '待root指定已上传本地图片URL'},
        {'type':'circleChat','groupId':str(CIRCLE),'msgId':ids[2],'clientMsgId':ids[2],'msgType':1,'opType':1,'msgContent':'【本地圈子验收】引用上一条受控图片；请按同一msgId核对。','quoteMsgId':ids[1]}
    ]
def connect(token):
    import websocket
    return websocket.create_connection('ws://127.0.0.1:8096/mixun/ws',header=['X-App-Token: '+token],origin='http://127.0.0.1:9096',timeout=10,http_proxy_host=None)
def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--execute-reviewed-plan',action='store_true')
    parser.add_argument('--image-url',help='root已核对可GET的A上传图片；不由本脚本上传或访问图片')
    args=parser.parse_args();verify_sources();image=image_url(args.image_url)
    connection=platform_connection();config,_=connection
    if (config['host'],config['port'],config['database'])!=('localhost',3306,'ry-vue'):raise RuntimeError('仅允许已批准本机ry-vue')
    def read(sql):return mysql('SET SESSION TRANSACTION READ ONLY; START TRANSACTION READ ONLY;\n'+sql+'\nROLLBACK;',connection=connection).strip().splitlines()
    public=json.loads((ROOT/'文档/项目/密询社交项目/证据/本地验收样本.json').read_text(encoding='utf8'))
    member=public['members']['B']
    if int(member['uid'])!=UID or not member['mixunId'].startswith('MXUAT_'):raise RuntimeError('只允许登记B')
    if read(f'SELECT COUNT(*) FROM w_user WHERE uid={UID} AND mixun_id={literal(member["mixunId"])} AND status=0;')!=['1']:raise RuntimeError('B身份前提不符')
    if read(f'SELECT COUNT(*) FROM w_chat_circle WHERE id={CIRCLE} AND uid={UID} AND status=0;')!=['1']:raise RuntimeError('66713必须是B现有可用圈子，不新建或冒用圈子')
    batch=messages(image);ids=','.join(literal(m['msgId']) for m in batch)
    existing=read(f'SELECT msg_id FROM w_chat_message_1 WHERE msg_id IN ({ids});')
    request_keys=','.join(literal(str(UID)+':'+m['msgId']) for m in batch)
    existing_requests=read(f'SELECT COUNT(*) FROM w_mixun_chat_request WHERE sender_uid={UID} AND message_key IN ({request_keys});')
    if existing_requests!=['0']:raise RuntimeError('同批幂等请求已存在，禁止重入或伪造新结果')
    wallet_sql=f'SELECT recharge_points,free_points,revenue_points,secret_money FROM w_user_wallet_balance WHERE uid={UID}; SELECT initialized FROM w_user_info WHERE uid={UID}; SELECT COUNT(*) FROM w_user_wallet_log WHERE uid={UID};'
    before=read(wallet_sql)
    if len(before)!=3 or before[1]!='0':raise RuntimeError('B钱包/未认证状态回读不完整，不修改前提')
    plan={'mode':'只读计划','actorUid':str(UID),'circleId':str(CIRCLE),'stableMsgIds':[m['msgId'] for m in batch],
      'eachMessageCostPoints':[0,0,0],'totalMessageCostPoints':0,'likeCostPoints':0,'likeAction':'脚本不点赞；root用A真实UI赞B一条，禁止自己赞/重复赞，like_num>=1后核高赞',
      'walletBefore':before,'existingMessages':existing,'stateExists':STATE.exists(),'imageReady':bool(image),
      'actions':['真实inOut进入B原圈（会记进圈记录）','3条WS消息依次等服务端业务ACK和本人收妥投递ACK，逐条只读DB同ID核对','关闭本脚本WS并真实inOut退出本脚本进入的圈'],
      'onlineBoundary':'旧HTTP30分钟在线map与新WS在线ZSET不同，人数不预设2或1，不直改online；本脚本短暂真实连接后会离线',
      'precondition':'root确认B没有同时运行的圈子/其他资金操作；不抢占B既有UI会话；仅准备展示数据，不算UI通过',
      'reentry':'任何state或同msgId既有即拒绝；超时不重发，按同ID只读核对；不登录、不轮换token、不改余额/认证/数据库'}
    if not args.execute_reviewed_plan:print(json.dumps(plan,ensure_ascii=False));return
    if STATE.exists() or existing:raise RuntimeError('已有状态或同批消息，禁止重入/重置；先核对已有结果')
    if not image:raise RuntimeError('必须由root提供已核对本地上传图片URL')
    private=(ROOT/public['privateCredentialFile']).resolve()
    if not private.is_relative_to((ROOT/'.runtime/mixun-migration').resolve()):raise RuntimeError('私有会话目录不符')
    session=json.loads(private.with_name('member-session-B.json').read_text(encoding='utf8'))
    if str(session['uid'])!=str(UID):raise RuntimeError('只复用B已有会话')
    token=session['token']
    def api(path,body):
        status,result=call(path,body,token)
        if status!=200 or result.get('code')!=0:raise RuntimeError('业务接口拒绝，不输出正文/凭据')
        return result.get('data')
    if str((api('user/info/me',{}).get('user')or{}).get('uid'))!=str(UID):raise RuntimeError('服务端会话不是B')
    if read(wallet_sql)!=before:raise RuntimeError('核对会话期间钱包/认证前提变化，停止并重新审阅计划')
    state={'status':'pending','actorUid':str(UID),'circleId':str(CIRCLE),'pendingAction':'enter','accepted':[],'received':[],'expectedCost':0}
    STATE.parent.mkdir(parents=True,exist_ok=True)
    with STATE.open('x',encoding='utf8') as out:json.dump(state,out,ensure_ascii=False)
    def save():STATE.write_text(json.dumps(state,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
    ws=None;entered=False
    try:
        api('chatCircle/inOut',{'id':str(CIRCLE),'type':1});entered=True
        state['pendingAction']='connect';save();ws=connect(token)
        for frame in batch:
            state['pendingAction']='send:'+frame['msgId'];save();ws.send(json.dumps(frame,ensure_ascii=False))
            accepted=None;received=False;deadline=time.monotonic()+25
            while time.monotonic()<deadline and (accepted is None or not received):
                packet=json.loads(ws.recv())
                if packet.get('type')=='error' and packet.get('msgId')==frame['msgId']:raise RuntimeError('圈子发送明确拒绝')
                if packet.get('type')=='ack' and packet.get('msgId')==frame['msgId'] and packet.get('id'):accepted=str(packet['id'])
                if packet.get('deliveryId') and packet.get('msgId')==frame['msgId']:
                    if str(packet.get('groupId'))!=str(CIRCLE) or str(packet.get('fromUid',packet.get('uid')))!=str(UID) or packet.get('msgContent')!=frame['msgContent'] or packet.get('msgType')!=frame['msgType'] or packet.get('quoteMsgId')!=frame.get('quoteMsgId'):raise RuntimeError('投递归属、类型、引用或内容不符')
                    state['received'].append({'msgId':frame['msgId'],'deliveryId':str(packet['deliveryId'])});save()
                    ws.send(json.dumps({'type':'ack','deliveryId':str(packet['deliveryId'])}));received=True
            if accepted is None or not received:raise RuntimeError('真实ACK超时，不重发')
            row=read(f'SELECT CAST(id AS CHAR),from_uid,chat_type,group_id,msg_type,COALESCE(quote_msg_id,\'\'),SHA2(msg_content,256) FROM w_chat_message_1 WHERE msg_id={literal(frame["msgId"])};')
            expected='\t'.join([accepted,str(UID),'4',str(CIRCLE),str(frame['msgType']),frame.get('quoteMsgId',''),hashlib.sha256(frame['msgContent'].encode()).hexdigest()])
            if row!=[expected]:raise RuntimeError('同msgId落库结果不符')
            if read(wallet_sql)!=before:raise RuntimeError('免费圈消息后的钱包/认证/流水非预期变化')
            state['accepted'].append({'msgId':frame['msgId'],'id':accepted,'costPoints':0});save()
        state['status']='api-and-ws-readback-completed';state['pendingAction']=None;save()
    except Exception:
        state['status']='stopped-verify-before-resume';save();raise RuntimeError('样本未全部完成，核对state及同msgId，禁止盲重发；不输出凭据') from None
    finally:
        if ws is not None:
            try:ws.close();state['socketClose']='completed';save()
            except Exception:state['socketClose']='unknown';save()
        if entered:
            try:api('chatCircle/inOut',{'id':str(CIRCLE),'type':2});state['exit']='completed';save()
            except Exception:state['exit']='unknown-do-not-retry';save()
    if state.get('socketClose')!='completed' or state.get('exit')!='completed':
        state['status']='messages-completed-cleanup-unconfirmed';save()
        raise RuntimeError('消息已保存但清理未确认，按state核对，禁止重发消息')
    print(json.dumps(state,ensure_ascii=False))

if __name__=='__main__':main()
