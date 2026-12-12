"""用现有99模拟支付/圈子/聊天业务生成B->A展示数据；不登录或轮换A，不直改资金/认证。"""
from __future__ import annotations
import argparse
import json
import time
from datetime import datetime, timezone
from urllib.request import urlopen
import websocket
from db_bridge import ROOT, platform_connection, mysql
from probe_member_login import call
from prepare_uat_members import literal

PRODUCT = 'PRD-2023040300001-000010'
STATE = ROOT / '.runtime/mixun-verification/demo-activity.json'
REPORT = ROOT / '文档/项目/密询社交项目/证据/展示业务数据生成.json'


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--execute-reviewed-plan',action='store_true')
    args = parser.parse_args()
    connection = platform_connection()
    config, _ = connection
    if (config['host'],config['port'],config['database']) != ('localhost',3306,'ry-vue'):
        raise RuntimeError('目标不是本次本机库')
    public = json.loads((ROOT/'文档/项目/密询社交项目/证据/本地验收样本.json').read_text(encoding='utf-8'))
    a,b = public['members']['A'],public['members']['B']
    uid_a,uid_b = int(a['uid']),int(b['uid'])
    for member in (a,b):
        if not member['mixunId'].startswith('MXUAT_') or mysql(f'SELECT COUNT(*) FROM w_user WHERE uid={int(member["uid"])} AND mixun_id={literal(member["mixunId"])};',connection=connection).strip()!='1':
            raise RuntimeError('展示会员所有权不符')
    product = mysql(f'SELECT product_price,coin_amount,COALESCE(cashback_coin_amount,0),product_type,status FROM w_product WHERE product_id={literal(PRODUCT)};',connection=connection).strip().split('\t')
    if product != ['1000','100','0','1','1']:
        raise RuntimeError('商品规则与事前独立预期不一致，停止')
    private = (ROOT/public['privateCredentialFile']).resolve()
    if not private.is_relative_to((ROOT/'.runtime/mixun-migration').resolve()):
        raise RuntimeError('会话目录不符合私有边界')
    session = json.loads(private.with_name('member-session-B.json').read_text(encoding='utf-8'))
    if session['uid'] != b['uid']:
        raise RuntimeError('只可使用专用会员B已有会话')
    token = session['token']
    image='http://127.0.0.1:9096/static/mixun-uat/post-cover.svg'
    cover='http://127.0.0.1:9096/static/mixun-uat/circle-cover.svg'
    for url in (image,cover):
        with urlopen(url,timeout=10) as response:
            if response.status!=200: raise RuntimeError('展示素材未就绪')
    report = {'status':'计划，未写业务数据','actorUid':str(uid_b),'recipientUid':str(uid_a),
              'independentPaymentExpectation':{'productId':PRODUCT,'amountFen':1000,'displayYuan':'10.00','creditPoints':100,'giftPoints':0,'expectedLevel':1},
              'messageCount':6,'scope':'B通过现有业务生成模拟订单/圈子/消息；认证不变；不是H5功能全部通过'}
    if not args.execute_reviewed_plan:
        print(json.dumps(report,ensure_ascii=False));return
    if STATE.exists():
        raise RuntimeError('本次已有活动数据执行标记；先核对同一订单/消息结果，不重复创建')
    before = mysql(f'SELECT recharge_points,free_points,revenue_points,member_level FROM w_user_wallet_balance WHERE uid={uid_b}; SELECT initialized,member_level FROM w_user_info WHERE uid={uid_b};',connection=connection).splitlines()
    if before != ['0\t0\t0\t0','0\t0']:
        raise RuntimeError('会员B零余额/未认证前提不符，不修改已有状态')
    report['status']='进行中'
    with STATE.open('x',encoding='utf-8') as output: json.dump(report,output,ensure_ascii=False)
    def save():
        STATE.write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
        REPORT.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    def api(path,payload):
        status,result=call(path,payload,token)
        if status!=200 or result.get('code')!=0:
            report['status']='接口未完成，停止并核对已发生数据'
            report['failedEndpoint']=path;report['httpStatus']=status;report['businessCode']=result.get('code');save()
            raise RuntimeError('展示业务接口失败：'+path+'；不输出响应正文或凭据')
        return result.get('data')
    report['pendingAction']='创建模拟订单';save()
    order=api('wallet/recharge',{'rechargeProductId':PRODUCT,'rechargeChannel':99,'rechargeOsType':1,'paySource':'UAT-DEMO-B-'+public['samplePrefix']})
    if not isinstance(order,dict) or order.get('paymentMode')!='MOCK' or not order.get('orderId'):
        raise RuntimeError('订单响应不是明确模拟订单；停止')
    report['orderId']=order['orderId'];report['pendingAction']='确认同一模拟订单';save()
    api('wallet/mock-confirm',{'orderId':order['orderId']})
    amount=mysql(f'SELECT uid,recharge_amount,coin_amount,cashback_coin_amount,recharge_status,recharge_channel FROM w_recharge_order WHERE recharge_id={literal(order["orderId"])};',connection=connection).strip().split('\t')
    wallet=mysql(f'SELECT recharge_points,free_points FROM w_user_wallet_balance WHERE uid={uid_b}; SELECT initialized,member_level FROM w_user_info WHERE uid={uid_b};',connection=connection).splitlines()
    if amount != [str(uid_b),'1000','100','0','1','99'] or wallet != ['100\t0','0\t1']:
        report['status']='模拟充值独立回读不符';save();raise RuntimeError('模拟充值金额/积分/等级/认证不符合事前预期')
    report['paymentReadback']='1000分=10元，100积分，赠送0，等级1，未实名0';report['pendingAction']='创建本地演示圈';save()
    name='【验收】B的本地交流圈-'+public['samplePrefix'][-4:]
    if mysql(f'SELECT COUNT(*) FROM w_chat_circle WHERE uid={uid_b} AND name={literal(name)};',connection=connection).strip()!='0':
        raise RuntimeError('同名演示圈已存在，不覆盖')
    api('chatCircle/save',{'name':name,'icon':cover,'description':'本地验收样本，不代表实名认证或内容审核通过'})
    circles=mysql(f'SELECT id FROM w_chat_circle WHERE uid={uid_b} AND name={literal(name)} AND status=0;',connection=connection).splitlines()
    if len(circles)!=1: raise RuntimeError('圈创建回读不唯一，停止')
    report['circleId']=circles[0];report['pendingAction']='进入本人演示圈';save()
    api('chatCircle/inOut',{'id':circles[0],'type':1})
    report['pendingAction']='发送6条展示消息';report['acknowledgedMessages']=[];save()
    ws=websocket.create_connection('ws://127.0.0.1:8096/mixun/ws',header=['X-App-Token: '+token],origin='http://127.0.0.1:9096',timeout=15,http_proxy_host=None)
    messages=[(1,'【本地验收】你好，我是演示会员B。'),(1,'这些是本次生成的测试消息，不是真实用户聊天。'),(2,image),(1,'可以查看消息详情、图片预览及未读状态。'),(1,'供应商认证和真实支付暂未启用。'),(2,cover)]
    try:
        for index,(kind,content) in enumerate(messages,1):
            msgid=public['samplePrefix']+'-B-A-'+str(index)
            ws.send(json.dumps({'type':'privateChat','toUid':str(uid_a),'clientMsgId':msgid,'msgId':msgid,'msgType':kind,'opType':1,'msgContent':content},ensure_ascii=False))
            deadline=time.monotonic()+20
            while time.monotonic()<deadline:
                frame=json.loads(ws.recv())
                if frame.get('deliveryId'):
                    ws.send(json.dumps({'type':'ack','deliveryId':frame['deliveryId']}))
                if frame.get('type')=='error' and frame.get('msgId')==msgid:
                    report['status']='消息服务拒绝，保留已发生记录';save();raise RuntimeError('展示消息业务拒绝，不输出消息/凭据正文')
                if frame.get('type')=='ack' and frame.get('msgId')==msgid and frame.get('id'):
                    report['acknowledgedMessages'].append({'msgId':msgid,'id':str(frame['id']),'msgType':kind});save();break
            else:
                raise RuntimeError('消息回执超时，不重发；按相同msgId核对')
    finally:
        ws.close()
    report['walletAfterChat']=mysql(f'SELECT recharge_points,free_points,revenue_points FROM w_user_wallet_balance WHERE uid={uid_b};',connection=connection).strip().split('\t')
    report['status']='模拟订单、会员等级、圈子及6条消息已通过业务接口生成，待H5同记录查看'
    report.pop('pendingAction',None);report['completedAt']=datetime.now(timezone.utc).isoformat();save()
    print(json.dumps({key:value for key,value in report.items() if key!='acknowledgedMessages'},ensure_ascii=False))


if __name__=='__main__':main()
