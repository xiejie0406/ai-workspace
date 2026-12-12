"""只读核对本机密询跨域边界；不发送凭据、业务写入或原线上请求。"""
import json
import time
from urllib.request import Request, urlopen
from urllib.error import HTTPError, URLError
from db_bridge import ROOT


def probe(path, method='OPTIONS', origin='http://127.0.0.1:9096', requested_method='POST', requested_headers='content-type,x-app-common,x-app-token,authorization'):
    headers = {'Origin': origin}
    if method == 'OPTIONS':
        headers.update({'Access-Control-Request-Method': requested_method,
                        'Access-Control-Request-Headers': requested_headers})
    request = Request('http://127.0.0.1:8096' + path, method=method,
                      data=b'{}' if method == 'POST' else None, headers=headers)
    try:
        response = urlopen(request, timeout=5)
    except HTTPError as error:
        response = error
    with response:
        raw=response.read(100000)
        try:
            parsed=json.loads(raw)
            business_code=parsed.get('code') if isinstance(parsed,dict) else None
        except (ValueError,UnicodeError):
            business_code=None
        return {'path':path, 'method':method, 'origin':origin, 'requestedMethod':requested_method,
                'httpStatus':response.code,
                'businessCode':business_code,
                'allowedOrigin':response.headers.get('Access-Control-Allow-Origin'),
                'allowedMethods':response.headers.get('Access-Control-Allow-Methods'),
                'allowedHeaders':response.headers.get('Access-Control-Allow-Headers')}


def main():
    deadline = time.monotonic() + 55
    while True:
        try:
            initial = probe('/mixun/api/qa/list')
            break
        except (URLError, TimeoutError, ConnectionError):
            if time.monotonic() >= deadline:
                raise RuntimeError('本机服务尚未就绪，不记预检通过') from None
            time.sleep(2)
    checks = [
        ('本地预检', initial, 200, 'http://127.0.0.1:9096'),
        ('拒绝未知来源', probe('/mixun/api/qa/list', origin='http://unapproved.invalid'), 403, None),
        ('拒绝额外方法', probe('/mixun/api/qa/list', requested_method='DELETE'), 403, None),
        ('拒绝额外请求头', probe('/mixun/api/qa/list', requested_headers='x-unapproved-header'), 403, None),
        ('实际业务仍需会员', probe('/mixun/api/user/info/me', method='POST'), 401, 'http://127.0.0.1:9096'),
        # 平台现有AuthenticationEntryPointImpl以AjaxResult.code=401返回，HTTP仍200。
        ('后台实际业务仍需平台身份', probe('/mixun/admin/userinfo/list', method='POST'), 200, 'http://127.0.0.1:9096'),
    ]
    records = [{'check':label, **result, 'expectedStatus':status, 'expectedOrigin':origin,
                'passed':result['httpStatus']==status and result['allowedOrigin']==origin}
               for label,result,status,origin in checks]
    records[-1]['expectedBusinessCode']=401
    records[-1]['passed']=records[-1]['passed'] and records[-1]['businessCode']==401
    report = {'scope':'本机HTTP技术边界，不代替H5同会话、真实WS升级或后台授权验收',
              'platformPreflightObservation':probe('/mixun/admin/userinfo/list'),
              'expectationCorrection':'平台已有独立CorsFilter，admin预检可200；现有AuthenticationEntryPointImpl的拒绝以HTTP200+业务code401返回。核对真实业务码，不能把预检或HTTP200当后台已授权。密询私有规则仅匹配API和WS，未改平台安全；前两次期望不当的记录保留。',
              'checks':records, 'allPassed':all(item['passed'] for item in records)}
    target=ROOT/'文档/项目/密询社交项目/证据/后端兼容检查/本地跨域联机.json'
    old = json.loads(target.read_text(encoding='utf-8')) if target.exists() else None
    attempts = old.get('attempts',[old]) if old else []
    target.write_text(json.dumps({'attempts':attempts+[report]},ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(report,ensure_ascii=False))
    if not report['allPassed']:
        raise SystemExit(1)


if __name__ == '__main__':
    main()
