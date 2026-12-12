"""本地合成会员登录/本人信息技术联机检查；不记录密码、token或完整会员响应。"""
from __future__ import annotations
import json
import argparse
from datetime import datetime, timezone
from urllib.request import Request, urlopen
from urllib.error import HTTPError
from db_bridge import ROOT


def call(path, data, token=None):
    headers = {'Content-Type':'application/json','x-app-common':json.dumps({'platType':3,'miniAppId':'local-mixun-uat'})}
    if token:
        headers['X-App-Token'] = token
        headers['Authorization'] = 'Bearer ' + token
    request = Request('http://127.0.0.1:8096/mixun/api/' + path, data=json.dumps(data).encode(), headers=headers)
    try:
        with urlopen(request, timeout=30) as response:
            return response.status, json.load(response)
    except HTTPError as error:
        try:
            body = json.loads(error.read())
        except (ValueError, UnicodeError):
            body = {'code': error.code, 'msg':'非JSON响应，未保存正文'}
        return error.code, body


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--actor', choices=('A','B','C'), default='B')
    parser.add_argument('--keep-private-session', action='store_true')
    args = parser.parse_args()
    public = json.loads((ROOT / '文档/项目/密询社交项目/证据/本地验收样本.json').read_text(encoding='utf-8'))
    private = (ROOT / public['privateCredentialFile']).resolve()
    if not private.is_relative_to((ROOT / '.runtime/mixun-migration').resolve()):
        raise RuntimeError('不接受本次私有迁移目录外的凭据')
    member = json.loads(private.read_text(encoding='utf-8'))['members'][args.actor]
    events = []
    for label, password in [('错误密码','UAT_WRONG_PASSWORD'),('正确密码',member['password'])]:
        status, result = call('user/loginByUserPassword', {'mixunId':member['mixunId'],'password':password})
        token = (result.get('data') or {}).get('token') if isinstance(result.get('data'),dict) else None
        events.append({'check':label,'httpStatus':status,'code':result.get('code'),'tokenReturned':bool(token),
                       'expected':'拒绝且无token' if label=='错误密码' else '成功且有token'})
        if label == '正确密码' and token:
            if args.keep_private_session:
                (private.parent / ('member-session-' + args.actor + '.json')).write_text(json.dumps({'uid':member['uid'],'token':token,'createdAt':datetime.now(timezone.utc).isoformat()},ensure_ascii=False),encoding='utf-8')
            status, info = call('user/info/me', {}, token)
            data = info.get('data') or {}
            user = data.get('user') or {}
            events.append({'check':'同一会话读取本人信息','httpStatus':status,'code':info.get('code'),
                           'returnedUid':str(user.get('uid')) if user.get('uid') is not None else None,
                           'expectedUid':member['uid'],'passwordFieldPresent':'password' in user,
                           'sessionKeyFieldPresent':'sessionKey' in user,
                           'scope':'仅记录字段是否泄露，不保存值或完整个人响应'})
    report = {'time':datetime.now(timezone.utc).isoformat(),'actorUid':member['uid'],'events':events,
              'scope':'技术联机，不替代H5表单/页面/截图业务验收；仅本次合成会员'+args.actor+'，无旧账号操作'}
    target = ROOT / '文档/项目/密询社交项目/证据/后端兼容检查/会员登录技术联机.json'
    history = json.loads(target.read_text(encoding='utf-8')) if target.exists() else None
    attempts = (history.get('attempts', [history]) if history else []) + [report]
    target.write_text(json.dumps({'attempts':attempts},ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(report,ensure_ascii=False))


if __name__ == '__main__':
    main()
