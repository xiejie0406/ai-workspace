"""生成待执行的若依菜单脚本；不连接数据库、不分配真实角色。"""
from __future__ import annotations

import re
from pathlib import Path

from source_audit import ROOT, EVIDENCE, sha, write_json

LABELS = {
    'user': '用户账号', 'userinfo': '用户资料', 'userAuthInfo': '用户认证',
    'userSpouseConfig': '择偶条件', 'userLookRecord': '资料查看记录',
    'nearbyTalk': '社区动态', 'nearbyTalkComment': '动态评论', 'nearbyTalkLikeShare': '点赞分享',
    'chatCircle': '聊天圈子', 'chatUserList': '用户会话', 'userIntercept': '屏蔽记录',
    'userComplainInfo': '举报处理', 'punish': '用户处罚',
    'qaPaper': '问答试卷', 'qaQuestion': '问答题目', 'qaAnswer': '问答答案', 'qaAnswerSheet': '答题记录',
    'userEnroll': '用户报名', 'enrollRecord': '报名记录', 'taskDetail': '任务配置', 'rewards': '奖励配置',
    'product': '充值商品', 'rechargeOrder': '模拟充值订单', 'userWalletBalance': '用户钱包',
    'userAlipayBinding': '提现账户资料', 'audit': '模拟提现审核',
    'settleWithdrawDetail': '模拟出款记录', 'redPackGet': '红包领取',
    'msgNotify': '消息通知', 'appDictionary': '业务字典', 'eventTrackLog': '行为记录', 'smsTestMobile': '测试登录名单',
}
ACTIONS = {'list': '列表', 'query': '查看', 'add': '新增', 'edit': '修改', 'remove': '删除',
           'export': '导出', 'import': '导入'}


def quote(value: str) -> str:
    return "'" + value.replace("'", "''") + "'"


def main() -> None:
    views = ROOT / 'frontend/admin-web/src/views/mixun'
    pages = sorted(views.glob('*/index.vue'))
    if len(pages) != len(LABELS) or {p.parent.name for p in pages} != LABELS.keys():
        raise SystemExit('必须32个原业务页面齐全后生成菜单，拒绝静默漏页')
    sql = [
        '-- 密询菜单定义：仅待执行脚本，本次没有写真实数据库或分配角色。',
        '-- 复用若依 getRouters/权限树；不注册第二套前端主导航。',
        '-- 执行前核对目标sys_menu结构、mixun路径是否已有其他归属；不要在生产库直接执行。',
        'START TRANSACTION;',
        "INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)",
        "SELECT '密询社交',0,30,'mixun',NULL,1,0,'M','0','0','','peoples','admin',NOW(),'密询业务；支付仅模拟'",
        "WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='mixun');",
        "SET @mixun_root = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun');",
    ]
    entries = []
    for index, page in enumerate(pages, 1):
        resource = page.parent.name
        label = LABELS[resource]
        text = re.sub(r'<!--.*?-->', '', page.read_text(encoding='utf-8-sig'), flags=re.S)
        permissions = set(re.findall(r"mixun:[\w]+:[\w]+", text))
        permissions.add(f'mixun:{resource}:query')
        if resource in {'rechargeOrder', 'userWalletBalance'}:
            permissions -= {f'mixun:{resource}:{x}' for x in ('add', 'edit', 'remove')}
        if resource == 'audit':
            permissions -= {'mixun:audit:add', 'mixun:audit:remove'}
        list_permission = f'mixun:{resource}:list'
        sql.extend([
            'INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)',
            f"SELECT {quote(label)},@mixun_root,{index},{quote(resource)},{quote('mixun/' + resource + '/index')},1,0,'C','0','0',{quote(list_permission)},'list','admin',NOW(),'密询完整业务迁移'",
            f'WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_root AND path={quote(resource)});',
            f'SET @mixun_page = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=@mixun_root AND path={quote(resource)});',
        ])
        for order, permission in enumerate(sorted(permissions), 1):
            action = permission.rsplit(':', 1)[-1]
            action_label = ('模拟审核' if resource == 'audit' and action == 'edit'
                            else ACTIONS.get(action, action))
            sql.extend([
                'INSERT INTO sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)',
                f"SELECT {quote(label + action_label)},@mixun_page,{order},'#',1,0,'F','0','0',{quote(permission)},'#','admin',NOW(),'密询按钮权限；未自动授予角色'",
                f'WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@mixun_page AND perms={quote(permission)});',
            ])
        entries.append({'resource': resource, 'label': label, 'component': f'mixun/{resource}/index',
                        'listPermission': list_permission, 'buttons': sorted(permissions)})
    sql.append('COMMIT;')
    path = ROOT / 'contracts/mixun/database/ruoyi-menu.sql'
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text('\n'.join(sql) + '\n', encoding='utf-8')
    write_json(EVIDENCE / '菜单与页面映射.json', {'pages': entries, 'target': path.relative_to(ROOT).as_posix(),
                'targetSha256': sha(path.read_bytes()), 'executed': False, 'rolesAssigned': False})
    print(f'生成 {len(entries)} 页菜单及权限脚本；未执行、未分配真实角色')


if __name__ == '__main__':
    main()
