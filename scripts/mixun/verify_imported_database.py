"""导入后的独立连接聚合回读；不输出个人行、消息正文或凭据。"""
from __future__ import annotations
import json
from db_bridge import ROOT, mysql, platform_connection


def main():
    directory = ROOT / '文档/项目/密询社交项目/证据/数据库迁移'
    plan = json.loads((directory / '导入预检.json').read_text(encoding='utf-8'))
    connection = platform_connection()
    config, _ = connection
    if plan['target'] != {key: config[key] for key in ('host', 'port', 'database')}:
        raise RuntimeError('回读目标与原计划不符')
    count_sql = ' UNION ALL '.join(f"SELECT '{name}',COUNT(*) FROM `{name}`" for name in plan['schemaTables'])
    rows = {row[0]: int(row[1]) for line in mysql(count_sql + ';', connection=connection).splitlines() if (row := line.split('\t'))}
    checks = {
        'historicalSessionCredentialsRemaining': 'SELECT COUNT(*) FROM w_user WHERE session_key IS NOT NULL',
        'miniAppConfigRows': 'SELECT COUNT(*) FROM w_mini_app_info',
        'tiktokMerchantConfigRows': 'SELECT COUNT(*) FROM w_tiktok_pay_mch_config',
        'wechatMerchantConfigRows': 'SELECT COUNT(*) FROM w_wx_pay_mch_config',
        'duplicateProfileUidGroups': 'SELECT COUNT(*) FROM (SELECT uid FROM w_user_info GROUP BY uid HAVING COUNT(*)>1) a',
        'duplicateWalletUidGroups': 'SELECT COUNT(*) FROM (SELECT uid FROM w_user_wallet_balance GROUP BY uid HAVING COUNT(*)>1) a',
        'profileOrphanUid': 'SELECT COUNT(*) FROM w_user_info a LEFT JOIN w_user u ON u.uid=a.uid WHERE u.uid IS NULL',
        'walletOrphanUid': 'SELECT COUNT(*) FROM w_user_wallet_balance a LEFT JOIN w_user u ON u.uid=a.uid WHERE u.uid IS NULL',
        'rechargeOrphanUid': 'SELECT COUNT(*) FROM w_recharge_order a LEFT JOIN w_user u ON u.uid=a.uid WHERE u.uid IS NULL',
        'duplicateGroupMemberPairs': 'SELECT COUNT(*) FROM (SELECT group_id,uid FROM w_chat_group_user GROUP BY group_id,uid HAVING COUNT(*)>1) a',
        'groupMemberOrphanGroup': 'SELECT COUNT(*) FROM w_chat_group_user a LEFT JOIN w_chat_group g ON g.id=a.group_id WHERE g.id IS NULL',
        'groupMemberOrphanUid': 'SELECT COUNT(*) FROM w_chat_group_user a LEFT JOIN w_user u ON u.uid=a.uid WHERE u.uid IS NULL',
        'groupMessageOrphanGroup': 'SELECT COUNT(*) FROM w_chat_group_message a LEFT JOIN w_chat_group g ON g.id=a.group_id WHERE g.id IS NULL',
        'groupMessageOrphanSender': 'SELECT COUNT(*) FROM w_chat_group_message a LEFT JOIN w_user u ON u.uid=a.from_uid WHERE u.uid IS NULL',
        'historicalLedgerRechargeArithmeticMismatch': 'SELECT COUNT(*) FROM w_user_wallet_log WHERE before_coin_amount IS NOT NULL AND coin_amount IS NOT NULL AND after_coin_amount IS NOT NULL AND before_coin_amount+coin_amount<>after_coin_amount',
        'historicalLedgerFreeArithmeticMismatch': 'SELECT COUNT(*) FROM w_user_wallet_log WHERE before_free_coin_amount IS NOT NULL AND free_coin_amount IS NOT NULL AND after_free_coin_amount IS NOT NULL AND before_free_coin_amount+free_coin_amount<>after_free_coin_amount',
        'historicalLedgerRevenueArithmeticMismatch': 'SELECT COUNT(*) FROM w_user_wallet_log WHERE before_revenue_coin_amount IS NOT NULL AND revenue_coin_amount IS NOT NULL AND after_revenue_coin_amount IS NOT NULL AND before_revenue_coin_amount+revenue_coin_amount<>after_revenue_coin_amount',
    }
    combined = ' UNION ALL '.join(f"SELECT '{name}',({sql})" for name, sql in checks.items())
    aggregates = {row[0]: int(row[1]) for line in mysql(combined + ';', connection=connection).splitlines() if (row := line.split('\t'))}
    mismatches = [name for name in rows if rows[name] != plan['expectedRows'][name]]
    report = {'scope': '业务样本创建前的原始迁入基线，历史异常只计数、不自动改写原记录；不是业务通过',
              'target': plan['target'], 'actualRows': rows, 'rowCountMismatches': mismatches,
              'credentialIsolationChecks': {name: aggregates.pop(name) for name in list(aggregates)[:4]},
              'historicalRelationshipAndLedgerBaseline': aggregates}
    (directory / '导入后独立回读.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps({key: value for key, value in report.items() if key != 'actualRows'}, ensure_ascii=False))
    if mismatches or any(report['credentialIsolationChecks'].values()):
        raise RuntimeError('行数或凭据隔离不符合计划，停止')


if __name__ == '__main__':
    main()
