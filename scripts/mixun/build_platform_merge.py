"""离线生成平台菜单/字典缺项合并；不连接DB、不分配角色、不修改已有树或navType。"""
from pathlib import Path
import hashlib,json,re
ROOT=Path(__file__).resolve().parents[2]
SOURCE=Path("D:/mixun/mixun.sql")
EVIDENCE=ROOT/"文档/项目/密询社交项目/证据"
def q(s):return "'"+str(s).replace("\\","\\\\").replace("'","''")+"'"
def fields(text):
 token=re.compile(r"\s*(NULL|-?\d+|'(?:\\.|''|[^'\\])*')\s*(?:,|$)",re.I)
 out=[];pos=0
 for m in token.finditer(text):
  if m.start()!=pos:raise ValueError("字典值格式未完整解析")
  out.append(m[1]);pos=m.end()
 if pos!=len(text):raise ValueError("字典值有残余")
 return out
def unquote(token):
 if token=="NULL":return ""
 return token[1:-1].replace("''","'").replace("\\'","'").replace("\\\\","\\") if token.startswith("'") else token

def build():
 tree=json.loads((EVIDENCE/"后台功能树.json").read_text(encoding="utf8"))
 types={d["type"] for d in tree["dictionaryDependencies"]};rows={t:[] for t in sorted(types)};names={}
 for line in SOURCE.open(encoding="utf8"):
  m=re.fullmatch(r"INSERT INTO `sys_dict_(type|data)` VALUES \((.*)\);\s*",line)
  if not m:continue
  f=fields(m[2]);kind=m[1];t=unquote(f[2] if kind=="type" else f[4])
  if t not in types:continue
  if kind=="type":names[t]=unquote(f[1])
  else:rows[t].append({"sort":int(f[1]),"label":unquote(f[2]),"value":unquote(f[3]),"status":unquote(f[8])})
 derived={
 "alipay_certify_audit_status":("认证审核状态",[("0","待审核"),("1","通过"),("2","不通过")]),
 "alipay_certify_audit_type":("实名认证类型",[("1","易盾认证"),("2","支付宝刷脸")]),
 "complain_info_reward_status":("举报奖励状态",[("0","不需奖励"),("1","待奖励水晶"),("2","已奖励")]),
 "settlement_status":("历史结算状态",[("0","待发放"),("1","发放成功"),("2","发放失败（中间状态）"),("3","终止发放"),("4","失败重发")]),
 "withdraw_channel":("提现渠道",[("99","模拟渠道")])}
 for t,(name,values) in derived.items():
  if rows[t]:raise ValueError("来源已有数据，不能以派生定义覆盖")
  names[t]=name;rows[t]=[{"sort":i,"value":v,"label":label,"status":"0"} for i,(v,label) in enumerate(values,1)]
 assert len(types)==22 and all(rows[t] and t in names for t in types)
 # 明确活跃：MockWithdrawService.cancel状态5；保留原字典所有标签和值。
 if not any(row["value"]=="5" for row in rows["withdraw_status"]):
  rows["withdraw_status"].append({"sort":5,"value":"5","label":"提现已撤回","status":"0"})
 sourcehash=hashlib.sha256(SOURCE.read_bytes()).hexdigest()
 assert sourcehash=="41d1b5d3211a8d6326c5b669f9f898e06d154cc41132c1eb77fa2f19dfb046ce"
 out=["-- 离线待审增量；不覆盖源sys_*、不授权角色、不更新现有菜单/字典、不改变navType。",
 "-- 必须在一条无--force的MySQL连接执行；任一guard失败立即断开且回滚；执行前备份及核对目标。",
 "-- 历史withdraw_channel=1/2语义冲突，未植入猜测标签；只明确99模拟。",
 "SET @mixun_old_sql_mode = @@SESSION.sql_mode;",
 "SET SESSION sql_mode='STRICT_ALL_TABLES,NO_AUTO_VALUE_ON_ZERO';",
 "CREATE TEMPORARY TABLE mixun_platform_merge_guard(ok TINYINT NOT NULL);","START TRANSACTION;"]
 def guard(condition):out.append("INSERT INTO mixun_platform_merge_guard(ok) SELECT IF(("+condition+"),1,NULL);")
 root="(SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='mixun')"
 guard("(SELECT COUNT(*) FROM sys_menu WHERE parent_id=0 AND path='mixun')<=1")
 guard("NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='mixun' AND (menu_type<>'M' OR COALESCE(component,'')<>''))")
 for module in tree["modules"]:
  resource=module["resource"];component=q(module["menuComponent"]);perm=q(module["listPermission"])
  guard(f"NOT EXISTS(SELECT 1 FROM sys_menu WHERE component={component} AND parent_id<>COALESCE({root},-1))")
  guard(f"(SELECT COUNT(*) FROM sys_menu WHERE parent_id={root} AND path={q(resource)})<=1")
  guard(f"NOT EXISTS(SELECT 1 FROM sys_menu WHERE parent_id={root} AND path={q(resource)} AND (COALESCE(component,'')<>{component} OR menu_type<>'C' OR COALESCE(perms,'')<>{perm}))")
  guard(f"(SELECT COUNT(*) FROM sys_menu WHERE component={component})<=1")
  guard(f"NOT EXISTS(SELECT 1 FROM sys_menu WHERE component={component} AND path<>{q(resource)})")
  for permission in sorted(set(module["activeUiPermissions"])|{module["listPermission"],f"mixun:{resource}:query"}):
   guard(f"(SELECT COUNT(*) FROM sys_menu WHERE perms={q(permission)})<=1")
   allowed=f"(SELECT menu_id FROM sys_menu WHERE component={component} AND parent_id={root})"
   if permission==module["listPermission"]:guard(f"NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms={q(permission)} AND (COALESCE(component,'')<>{component} OR parent_id<>COALESCE({root},-1)))")
   else:guard(f"NOT EXISTS(SELECT 1 FROM sys_menu WHERE perms={q(permission)} AND parent_id NOT IN {allowed})")
 for t in sorted(types):
  guard(f"NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type={q(t)} AND (dict_name<>{q(names[t])} OR status<>'0'))")
  for row in rows[t]:
   where=f"dict_type={q(t)} AND dict_value={q(row['value'])}"
   guard(f"(SELECT COUNT(*) FROM sys_dict_data WHERE {where})<=1")
   guard(f"NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE {where} AND (dict_label<>{q(row['label'])} OR status<>{q(row['status'])}))")
 menu=(ROOT/"contracts/mixun/database/ruoyi-menu.sql").read_text(encoding="utf8")
 out.append(menu.replace("START TRANSACTION;","").replace("COMMIT;",""))
 for t in sorted(types):
  out.append("INSERT INTO sys_dict_type(dict_name,dict_type,status,create_by,create_time,remark) SELECT "+q(names[t])+","+q(t)+",'0','admin',NOW(),'密询按原规则选择合并' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE dict_type="+q(t)+");")
  for row in rows[t]:
   out.append("INSERT INTO sys_dict_data(dict_sort,dict_label,dict_value,dict_type,is_default,status,create_by,create_time,remark) SELECT "+str(row["sort"])+","+q(row["label"])+","+q(row["value"])+","+q(t)+",'N',"+q(row["status"])+",'admin',NOW(),'密询来源核对；支付仅模拟' WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE dict_type="+q(t)+" AND dict_value="+q(row["value"])+");")
 out += ["COMMIT;","DROP TEMPORARY TABLE mixun_platform_merge_guard;","SET SESSION sql_mode=@mixun_old_sql_mode;"]
 target=ROOT/"contracts/mixun/database/ruoyi-platform-merge.sql";target.write_text("\n".join(out)+"\n",encoding="utf8")
 report={"source":"D:/mixun/mixun.sql","sourceSha256":sourcehash,"target":target.relative_to(ROOT).as_posix(),"targetSha256":hashlib.sha256(target.read_bytes()).hexdigest(),"menuPages":32,"dictionaryTypes":22,"dictionaryRows":sum(map(len,rows.values())),"dictionaryDefinitions":rows,"derivedTypes":list(derived),"supplementalDefinitions":[{"type":"withdraw_status","value":"5","label":"提现已撤回","source":"MockWithdrawService.cancel + views/mixun/audit/index.vue"}],"deferredProductTypes":"MockPaymentService明确只支持productType=1；VIP/全集/活动旧成功分支是注释，getProductTypeFilter未被调用，不把定义常量视为已支持购买。","basis":"证据/管理端兼容检查/字典值来源.json","executed":False,"roleAssignments":0,"existingUpdates":0,"navigation":"复用平台getRouters及前端settings.navType=1/2/3；不改配置/路由设施","conflictPolicy":"预检冲突失败，绝不静默覆盖；脚本仅在无force一条连接执行"}
 (EVIDENCE/"数据库迁移/菜单字典合并计划.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
 print(json.dumps({k:report[k] for k in ["menuPages","dictionaryTypes","dictionaryRows","executed","existingUpdates"]},ensure_ascii=False))
if __name__=="__main__":build()
