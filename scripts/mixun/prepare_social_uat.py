"""小批说说样本：默认只读计划；执行仅使用B既有会话与真实业务API，不登录、不写SQL。"""
from __future__ import annotations
import argparse
import json
from pathlib import Path
from db_bridge import ROOT, platform_connection, mysql
from probe_member_login import call

UID = 4364
MARKER = 'MXUAT-SOCIAL-LOCAL-01'
STATE = ROOT / '.runtime/mixun-verification/social-uat-local-01.json'
IMAGE = 'http://127.0.0.1:9096/static/mixun-uat/post-cover.svg'


def quoted(value):
    return "'" + value.replace('\\', '\\\\').replace("'", "\\'") + "'"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--execute-reviewed-plan', action='store_true')
    args = parser.parse_args()
    connection = platform_connection()
    config, _ = connection
    if (config['host'], config['port'], config['database']) != ('localhost', 3306, 'ry-vue'):
        raise RuntimeError('只接受已批准本机ry-vue')

    def read(sql):
        return mysql('SET SESSION TRANSACTION READ ONLY; START TRANSACTION READ ONLY;\n'
                     + sql + '\nROLLBACK;', connection=connection).strip().splitlines()

    public = json.loads((ROOT/'文档/项目/密询社交项目/证据/本地验收样本.json').read_text(encoding='utf-8'))
    member = public['members']['B']
    if int(member['uid']) != UID or not member['mixunId'].startswith('MXUAT_'):
        raise RuntimeError('只允许已登记合成会员B')
    if read(f'SELECT COUNT(*) FROM w_user WHERE uid={UID} AND mixun_id={quoted(member["mixunId"])} AND status=0;') != ['1']:
        raise RuntimeError('合成会员归属或状态不符')
    existing = read(f'SELECT CAST(id AS CHAR) FROM w_nearby_talk WHERE uid={UID} AND content LIKE {quoted(MARKER+"%")} ORDER BY id;')
    plan = {'mode': '只读计划', 'actorUid': str(UID), 'requiredPublishingMode': 'LOCAL_DIRECT',
            'notice': '本地直接发布，未接入内容审核', 'marker': MARKER,
            'existingMatchingTalkIds': existing,
            'actions': ['B发布1条公开带本地图片说说', 'B发布1条仅本人可见文字说说', 'B为自己的公开说说添加1条评论'],
            'visibility': {'public': 'onlyOneself=0,onlyFans=0,memberLevel=0', 'private': 'onlyOneself=1'},
            'existingCircle': {'id': '66713', 'ownerUid': '4364', 'action': '沿用本地素材圈；本脚本不重复建圈或进圈记录'},
            'excluded': ['不登录或轮换会话', '不改认证/等级/余额', '不直接SQL写入', '不伪造审核通过',
                         '不点赞（他人点赞扣币/作者收益另走真实UI验收）', '不改GPS或房间算法'],
            'reentry': '任何执行标记存在即停止；超时不重发，由root按同marker/ID只读核对'}
    if not args.execute_reviewed_plan:
        print(json.dumps(plan, ensure_ascii=False)); return
    if STATE.exists() or existing:
        raise RuntimeError('已有执行标记或同批说说，不重复发布；先核对原记录')
    private = (ROOT/public['privateCredentialFile']).resolve()
    if not private.is_relative_to((ROOT/'.runtime/mixun-migration').resolve()):
        raise RuntimeError('私有会话目录不符')
    session = json.loads(private.with_name('member-session-B.json').read_text(encoding='utf-8'))
    if str(session['uid']) != str(UID):
        raise RuntimeError('必须使用B已有会话')
    token = session['token']

    def api(path, payload):
        status, result = call(path, payload, token)
        if status != 200 or result.get('code') != 0:
            raise RuntimeError('接口未完成：'+path+'；不输出响应正文/凭据，不重试')
        return result.get('data')

    identity = api('user/info/me', {})
    if str((identity.get('user') or {}).get('uid')) != str(UID):
        raise RuntimeError('服务端会话归属不是B，停止')
    policy = api('nearbyTalk/publishingPolicy', {})
    if policy.get('mode') != 'LOCAL_DIRECT' or policy.get('automaticAudit') is not False:
        raise RuntimeError('未明确启用本地直接发布，不执行样本')
    state = {'status': 'pending', 'actorUid': str(UID), 'marker': MARKER, 'created': []}
    STATE.parent.mkdir(parents=True, exist_ok=True)
    with STATE.open('x', encoding='utf-8') as stream: json.dump(state, stream, ensure_ascii=False)

    def save(): STATE.write_text(json.dumps(state, ensure_ascii=False, indent=2), encoding='utf-8')
    try:
        for kind, private_only in [('public', 0), ('private', 1)]:
            content = MARKER+'-'+kind+'【本地验收样本】未接入内容审核；不代表真实用户。'
            state['pendingAction'] = 'publish-'+kind; save()
            api('nearbyTalk/save', {'content': content, 'img': IMAGE if kind == 'public' else '',
                'open': 1, 'onlyOneself': private_only, 'onlyFans': 0, 'memberLevel': 0, 'turnOffRewards': 1})
            rows = read(f'SELECT CAST(id AS CHAR),status,only_oneself FROM w_nearby_talk WHERE uid={UID} AND content={quoted(content)};')
            if len(rows) != 1 or rows[0].split('\t')[1:] != ['1', str(private_only)]:
                raise RuntimeError('发布回读不唯一或原发布/可见性状态不符')
            state['created'].append({'kind': kind, 'talkId': rows[0].split('\t')[0]}); save()
        talk_id = state['created'][0]['talkId']
        state['pendingAction'] = 'comment-public'; save()
        comment = MARKER+'-comment【本地验收样本】本人评论，未接入内容审核。'
        api('nearbyTalk/comment', {'talkId': talk_id, 'commentId': '0', 'commentContent': comment})
        rows = read(f'SELECT CAST(id AS CHAR) FROM w_nearby_talk_comment WHERE uid={UID} AND talk_id={int(talk_id)} AND comment_content={quoted(comment)};')
        if len(rows) != 1: raise RuntimeError('评论回读不唯一')
        state.update(status='completed-api-and-readback-only', commentId=rows[0], pendingAction=None,
                     next='root用A/B真实UI核公开/仅本人可见、图片、评论、计数与后台按UID过滤；尚未业务验收通过')
        save(); print(json.dumps(state, ensure_ascii=False))
    except Exception:
        state['status'] = 'stopped-verify-before-resume'; save()
        raise RuntimeError('小批样本未全部完成；按受控state核已发生数据，禁止盲目重试；不输出凭据') from None


if __name__ == '__main__': main()
