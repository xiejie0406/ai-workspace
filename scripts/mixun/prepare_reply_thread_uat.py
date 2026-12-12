"""274 多级回复样本：默认只读计划；根执行者审阅后仅 B 顶层、C 回复各调用一次真实评论 API。"""
from __future__ import annotations
import argparse
import hashlib
import json
from pathlib import Path
from db_bridge import ROOT, platform_connection, mysql
from probe_member_login import call

TALK, ORIGINAL_COMMENT = 274, 258
ACTORS = {'A': 4363, 'B': 4364, 'C': 4365}
MARKERS = {'B': 'MXUAT-THREAD-274-B-01', 'C': 'MXUAT-THREAD-274-C-02'}
CONTENT = {actor: marker + '【本地验收样本】未接入内容审核；不代表真实用户。'
           for actor, marker in MARKERS.items()}
STATE = ROOT / '.runtime/mixun-verification/reply-thread-274-uat.json'
PUBLIC = ROOT / '文档/项目/密询社交项目/证据/本地验收样本.json'
SOURCES = [
    'ruoyi-backend/ruoyi-mixun/src/main/java/com/ruoyi/mixun/api/NearbyTalkApi.java',
    'ruoyi-backend/ruoyi-mixun/src/main/java/com/ruoyi/mixun/integration/MixunNearbyPublishingPolicy.java',
]


def literal(value):
    return "'" + str(value).replace('\\', '\\\\').replace("'", "\\'") + "'"


def digest(value):
    return hashlib.sha256(json.dumps(value, ensure_ascii=False, sort_keys=True,
                                     separators=(',', ':')).encode()).hexdigest()


def read_snapshot(read, public):
    """仅读三名已登记合成会员、公开274、原258的全行SHA及本批marker计数。"""
    registered = public['members']
    for actor, uid in ACTORS.items():
        member = registered[actor]
        if str(member['uid']) != str(uid) or not member['mixunId'].startswith('MXUAT_'):
            raise RuntimeError('只允许登记的 A/B/C 合成会员')
    members = []
    for actor, uid in ACTORS.items():
        rows = read(f"""SELECT JSON_OBJECT('uid',CAST(u.uid AS CHAR),'status',u.status,
          'initialized',i.initialized,'memberLevel',i.member_level,
          'walletMemberLevel',w.member_level,'rechargePoints',w.recharge_points,
          'freePoints',w.free_points,'revenuePoints',w.revenue_points,
          'secretMoney',CAST(w.secret_money AS CHAR),'unlockTime',u.unlock_time,
          'walletLogCount',(SELECT COUNT(*) FROM w_user_wallet_log l WHERE l.uid=u.uid))
          FROM w_user u JOIN w_user_info i ON i.uid=u.uid JOIN w_user_wallet_balance w ON w.uid=u.uid
          WHERE u.uid={uid} AND u.mixun_id={literal(registered[actor]['mixunId'])};""")
        if len(rows) != 1:
            raise RuntimeError('合成会员归属或钱包资料不唯一')
        member = json.loads(rows[0])
        if member['status'] != 0 or member['initialized'] != 0:
            raise RuntimeError('会员不是正常未实名状态，不修改前提')
        members.append(member)
    post = read(f"""SELECT comment_num FROM w_nearby_talk WHERE id={TALK} AND uid=4363
      AND status=1 AND deleted=0 AND COALESCE(only_oneself,0)=0 AND COALESCE(only_fans,0)=0
      AND COALESCE(member_level,0)=0 AND COALESCE(TRIM(only_circle),'') IN ('','0')
      AND COALESCE(TRIM(anyone_see),'') IN ('','[]') AND COALESCE(TRIM(not_anyone_see),'') IN ('','[]')
      AND forward_id IS NULL;""")
    if len(post) != 1 or not post[0].isdigit():
        raise RuntimeError('274并非A可公开访问的已发布原说说')
    original = read(f"""SELECT SHA2(CAST(JSON_OBJECT('id',id,'talk_id',talk_id,'comment_id',comment_id,
      'comment_content',comment_content,'uid',uid,'type',type,'like_num',like_num,'create_time',create_time) AS CHAR),256)
      FROM w_nearby_talk_comment WHERE id={ORIGINAL_COMMENT} AND talk_id={TALK} AND uid=4363 AND comment_id=0 AND type=2;""")
    if len(original) != 1 or len(original[0]) != 64:
        raise RuntimeError('原258评论关联不符，不修改原评论')
    ids = read(f'SELECT CAST(id AS CHAR) FROM w_nearby_talk_comment WHERE talk_id={TALK} AND type=2 ORDER BY id;')
    marker_count = read('SELECT COUNT(*) FROM w_nearby_talk_comment WHERE ' + ' OR '.join(
        'comment_content LIKE ' + literal(marker + '%') for marker in MARKERS.values()) + ';')
    if len(marker_count) != 1 or not marker_count[0].isdigit():
        raise RuntimeError('本批marker计数不可判定')
    return {'members': members, 'commentNum': int(post[0]), 'commentIds': ids,
            'original258Sha256': original[0], 'existingMarkerCount': int(marker_count[0])}


def plan(snapshot, state_exists=False):
    return {'mode': '只读计划', 'talkId': str(TALK), 'actors': {a: str(u) for a, u in ACTORS.items()},
            'notice': 'LOCAL_DIRECT 本地直接评论，未接入内容审核；不等于审核通过',
            'requiredPublishingMode': 'LOCAL_DIRECT', 'baseline': snapshot, 'stateExists': state_exists,
            'sourceSha256': {name: hashlib.sha256((ROOT/name).read_bytes()).hexdigest() for name in SOURCES},
            'actions': [{'actor': 'B', 'api': 'nearbyTalk/comment', 'talkId': str(TALK), 'commentId': '0',
                         'commentContent': CONTENT['B'], 'notification': {'uid': '4363', 'relatedUid': '4364'}},
                        {'actor': 'C', 'api': 'nearbyTalk/comment', 'talkId': str(TALK), 'commentId': '$B_COMMENT_ID',
                         'commentContent': CONTENT['C'], 'notification': {'uid': '4364', 'relatedUid': '4365'}}],
            'expected': {'commentNumDelta': 2, 'newCommentRows': 2, 'walletChanges': 0,
                         'identityChanges': 0, 'original258Changes': 0,
                         'nextRootUiStep': 'A真实UI回复C的新评论，通知应归C4365；脚本不执行第三层'},
            'reentry': '任何state或marker既存即拒绝；pending先落盘，超时不重发，不自动清理或恢复',
            'excluded': ['不登录/轮换token', '不直接SQL写评论或计数', '不改钱/等级/认证/审核状态',
                         '不调用供应商', '不改原258', '不将API回读当成UI验收通过']}


def session_tokens(public):
    base = (ROOT / public['privateCredentialFile']).resolve()
    allowed = (ROOT / '.runtime/mixun-migration').resolve()
    if not base.is_relative_to(allowed):
        raise RuntimeError('私有会话目录不符')
    tokens = {}
    for actor in ('B', 'C'):
        file = base.with_name('member-session-' + actor + '.json').resolve()
        if not file.is_relative_to(allowed):
            raise RuntimeError('私有会话文件不在批准目录')
        value = json.loads(file.read_text(encoding='utf-8'))
        if str(value['uid']) != str(ACTORS[actor]) or not isinstance(value.get('token'), str) or not value['token'].strip():
            raise RuntimeError('仅允许B/C既有会话，缺失时不登录修补')
        tokens[actor] = value['token']
    return tokens


def api(actor, path, body, tokens):
    status, result = call(path, body, tokens[actor])
    if status != 200 or not isinstance(result, dict) or result.get('code') != 0:
        raise RuntimeError('接口未成功，不输出响应正文、不重试')
    return result.get('data')


def verify_step(read, actor, parent):
    rows = read(f"""SELECT CAST(id AS CHAR),uid,talk_id,comment_id,type,SHA2(comment_content,256)
      FROM w_nearby_talk_comment WHERE comment_content LIKE {literal(MARKERS[actor]+'%')};""")
    expected = [str(ACTORS[actor]), str(TALK), str(parent), '2', hashlib.sha256(CONTENT[actor].encode()).hexdigest()]
    if len(rows) != 1:
        raise RuntimeError('marker评论不唯一；停止且不重发')
    values = rows[0].split('\t')
    if len(values) != 6 or not values[0].isdigit() or values[1:] != expected:
        raise RuntimeError('评论作者/说说/父评论/类型/内容不符')
    comment_id = values[0]
    receiver = ACTORS['A'] if actor == 'B' else ACTORS['B']
    notices = read(f"""SELECT CAST(id AS CHAR),uid,related_uid,talk_id,comment_id,msg_type,unread_num,status
      FROM w_nearby_talk_msg WHERE comment_id={int(comment_id)} AND msg_type=2;""")
    if len(notices) != 1:
        raise RuntimeError('同评论通知不唯一')
    fields = notices[0].split('\t')
    if len(fields) != 8 or not fields[0].isdigit() or fields[1:] != [str(receiver), str(ACTORS[actor]), str(TALK), comment_id, '2', '1', '0']:
        raise RuntimeError('通知收发人/评论关联/初始未读状态不符')
    return {'actor': actor, 'commentId': comment_id, 'parentCommentId': str(parent),
            'notificationId': fields[0], 'notificationRecipientUid': str(receiver)}


def ensure_progress(before, after, accepted):
    expected_ids = sorted(before['commentIds'] + [s['commentId'] for s in accepted], key=int)
    if (after['members'] != before['members'] or after['original258Sha256'] != before['original258Sha256']
            or after['commentNum'] != before['commentNum'] + len(accepted)
            or after['commentIds'] != expected_ids or after['existingMarkerCount'] != len(accepted)):
        raise RuntimeError('身份/钱包/原258/评论计数或集合非预期变化；禁止补写修正')


def execute(reviewed, current, read, public):
    if STATE.exists() or current['baseline']['existingMarkerCount']:
        raise RuntimeError('既有state或marker，禁止重入')
    if reviewed != current:
        raise RuntimeError('审阅计划与当前前提/源SHA不一致，停止重新审阅')
    before = current['baseline']
    if before['commentIds'] != [str(ORIGINAL_COMMENT)] or before['commentNum'] != 1:
        raise RuntimeError('274不再只有原258，先独立核对，不扩大本批样本')
    tokens = session_tokens(public)
    state = {'status': 'pending', 'reviewedPlanSha256': digest(reviewed), 'talkId': str(TALK),
             'pendingAction': 'validate-existing-sessions-and-policy', 'accepted': [], 'baseline': before}
    STATE.parent.mkdir(parents=True, exist_ok=True)
    with STATE.open('x', encoding='utf-8') as stream:
        json.dump(state, stream, ensure_ascii=False, indent=2)
    def save():
        STATE.write_text(json.dumps(state, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
    try:
        for actor in ('B', 'C'):
            identity = api(actor, 'user/info/me', {}, tokens)
            if not isinstance(identity, dict) or str((identity.get('user') or {}).get('uid')) != str(ACTORS[actor]):
                raise RuntimeError('既有会话服务端归属不符')
            policy = api(actor, 'nearbyTalk/publishingPolicy', {}, tokens)
            if not isinstance(policy, dict) or policy.get('mode') != 'LOCAL_DIRECT' or policy.get('automaticAudit') is not False:
                raise RuntimeError('没有明确本地直发许可，不触发审核或评论')
        ensure_progress(before, read_snapshot(read, public), [])
        parent = '0'
        for actor in ('B', 'C'):
            state['pendingAction'] = 'comment-once-' + actor
            save()
            api(actor, 'nearbyTalk/comment', {'talkId': str(TALK), 'commentId': parent,
                                           'commentContent': CONTENT[actor]}, tokens)
            accepted = verify_step(read, actor, parent)
            state['accepted'].append(accepted)
            ensure_progress(before, read_snapshot(read, public), state['accepted'])
            parent = accepted['commentId']
            save()
        state.update(status='api-and-readback-completed-not-ui-accepted', pendingAction=None,
                     next='root用A真实UI回复C，形成第三层并核C通知；不重复执行本脚本')
        save()
        return state
    except Exception:
        state['status'] = 'stopped-verify-before-resume'
        save()
        raise RuntimeError('本批未全部完成；按pending/marker只读核对，超时不重发，不输出响应或凭据') from None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--execute-reviewed-plan', action='store_true')
    parser.add_argument('--reviewed-plan', type=Path, help='根执行者保存并审阅的默认只读plan JSON；执行必需')
    args = parser.parse_args()
    connection = platform_connection()
    config, _ = connection
    if (config['host'], config['port'], config['database']) != ('localhost', 3306, 'ry-vue'):
        raise RuntimeError('仅接受已批准本机ry-vue')
    def read(sql):
        return mysql('SET SESSION TRANSACTION READ ONLY; START TRANSACTION READ ONLY;\n'
                     + sql + '\nROLLBACK;', connection=connection).strip().splitlines()
    public = json.loads(PUBLIC.read_text(encoding='utf-8'))
    current = plan(read_snapshot(read, public), STATE.exists())
    if not args.execute_reviewed_plan:
        print(json.dumps(current, ensure_ascii=False, indent=2))
        return
    if args.reviewed_plan is None:
        raise RuntimeError('执行必须指定已保存并审阅的只读计划')
    reviewed = json.loads(args.reviewed_plan.read_text(encoding='utf-8-sig'))
    print(json.dumps(execute(reviewed, current, read, public), ensure_ascii=False, indent=2))


if __name__ == '__main__':
    try:
        main()
    except Exception:
        raise SystemExit('受控回复样本停止；不自动重试，不输出凭据/响应正文；如已有state先核对它及marker') from None
