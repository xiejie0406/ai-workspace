"""本机广告退休入口及现有账单的技术回读；只用专用B，不登录/轮换A或新建订单。"""
import json
from urllib.request import Request,urlopen
from urllib.error import HTTPError
from db_bridge import ROOT,platform_connection,mysql
from probe_member_login import call


def main():
    connection=platform_connection()
    cfg,_=connection
    if (cfg['host'],cfg['port'],cfg['database'])!=('localhost',3306,'ry-vue'):
        raise RuntimeError('只允许已批准本机库')
    public=json.loads((ROOT/'文档/项目/密询社交项目/证据/本地验收样本.json').read_text(encoding='utf-8'))
    private=(ROOT/public['privateCredentialFile']).resolve()
    if not private.is_relative_to((ROOT/'.runtime/mixun-migration').resolve()):
        raise RuntimeError('凭据路径不在本次私有目录')
    session=json.loads(private.with_name('member-session-B.json').read_text(encoding='utf-8'))
    actor=str(public['members']['B']['uid'])
    if str(session['uid'])!=actor:
        raise RuntimeError('不是专用B会话')
    token=session['token']
    status,me=call('user/info/me',{},token)
    if status!=200 or me.get('code')!=0 or str((me.get('data') or {}).get('user',{}).get('uid'))!=actor:
        raise RuntimeError('B会话未就绪；不重复登录或借用A')
    query="SELECT topic,COUNT(*) FROM mixun_local_event WHERE topic IN ('topic_channel_ad_click','topic_channel_ad_feedback') GROUP BY topic ORDER BY topic;"
    before=mysql(query,connection=connection).splitlines()
    results=[]
    for endpoint in ('adList','adFeedback','adClick','adConnect'):
        for label,body in [('合成旧请求',b'{"adId":"MXUAT_REMOVED_AD","name":"LOCAL_UAT_ONLY"}'),('畸形旧JSON',b'{not-json')]:
            request=Request('http://127.0.0.1:8096/mixun/api/ad/'+endpoint,data=body,
                headers={'Content-Type':'application/json','X-App-Token':token,
                         'x-app-common':json.dumps({'platType':3,'miniAppId':'local-mixun-uat'})})
            try: response=urlopen(request,timeout=15)
            except HTTPError as error: response=error
            with response:
                result=json.load(response)
                passed=response.code==200 and result.get('code') not in (None,0,200) and result.get('msg')=='广告功能已移除'
                results.append({'endpoint':endpoint,'inputClass':label,'http':response.code,
                    'code':result.get('code'),'removedMessageMatched':result.get('msg')=='广告功能已移除','passed':passed})
    after=mysql(query,connection=connection).splitlines()
    status,ledger=call('wallet/consume/list',{'page':1,'size':20},token)
    rows=(ledger.get('data') or {}).get('consumeInfos') or []
    recharge_amounts=[r.get('consumeAmount') for r in rows if str(r.get('consumeName','')).startswith('模拟充值')]
    report={'scope':'实际HTTP技术联机，不代替A同订单GUI、广告页面或后台权限验收',
            'actorUid':actor,'adChecks':results,'adTopicCountsBefore':before,'adTopicCountsAfter':after,
            'adEventCountsUnchanged':before==after,
            'existingBRechargeDisplay':{'http':status,'code':ledger.get('code'),'rechargeAmounts':recharge_amounts,
                'expected':['100密币'],'passed':status==200 and ledger.get('code')==0 and recharge_amounts==['100密币']}}
    report['allPassed']=all(r['passed'] for r in results) and before==after and report['existingBRechargeDisplay']['passed']
    target=ROOT/'文档/项目/密询社交项目/证据/后端兼容检查/广告移除实际联机.json'
    old=json.loads(target.read_text(encoding='utf-8')) if target.exists() else None
    attempts=old.get('attempts',[old]) if old else []
    target.write_text(json.dumps({'attempts':attempts+[report]},ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(report,ensure_ascii=False))
    if not report['allPassed']:raise SystemExit(1)


if __name__=='__main__':main()
