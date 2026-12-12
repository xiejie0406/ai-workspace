"""一次性离线迁移工具：保留逐文件来源与转换记录；不加载原运行配置。"""
from pathlib import Path
import hashlib,json,re
ROOT=Path(__file__).resolve().parents[2]
DEST=Path(__file__).resolve().parent
SRC=Path(r'D:\mixun\app10-15\app')
if (DEST/'import-manifest.json').exists():
 raise SystemExit('该目录已经完成导入。禁止重跑覆盖已适配源码；请使用只读来源清单核对。')
entries=[]
sha=lambda b:hashlib.sha256(b).hexdigest()
modules=['mixun-entity','mixun-api','mixun-admin-service','mixun-common']
shared=ROOT/'ruoyi-backend/ruoyi-common/src/main/java'
shared_names={str(p.relative_to(shared)).replace('\\','/').removesuffix('.java').replace('/','.') for p in shared.rglob('*.java')}
# 既有平台契约继续引用平台；其余原业务差异保持私有，禁止覆盖共享类。
platform_simple={'BaseController','AjaxResult','TableDataInfo','Log','BusinessType','Excel','Excels','DataScope','RepeatSubmit','Anonymous','HttpStatus','UserConstants','SecurityUtils','ServletUtils','PageUtils','SqlUtil'}
reused={n for n in shared_names if n.rsplit('.',1)[-1] in platform_simple}
renames={'UserInfoDTO':'ApiUserInfoDTO','UserInfoDto':'AdminUserInfoDto','RechargeOrderDto':'ApiRechargeOrderDto','RechargeOrderDTO':'AdminRechargeOrderDTO'}
def transform(s):
 s=s.replace('com.qipa','com.ruoyi.mixun.chat').replace('com.ruoyi.','com.ruoyi.mixun.')
 s=s.replace('com.ruoyi.mixun.mixun.chat','com.ruoyi.mixun.chat')
 s=s.replace('com.ruoyi.mixun.domain','com.ruoyi.mixun.model')
 for n in sorted(reused,key=len,reverse=True):s=s.replace(n.replace('com.ruoyi.','com.ruoyi.mixun.'),n)
 for p in ['framework','system','quartz']:s=s.replace('com.ruoyi.mixun.'+p+'.','com.ruoyi.'+p+'.')
 for a,b in renames.items():s=re.sub(r'\b'+a+r'\b',b,s)
 for a in ['servlet','validation','annotation']:s=s.replace('javax.'+a,'jakarta.'+a)
 s=s.replace('"app:', '"mixun:')
 s=s.replace('"/v1/api/', '"/mixun/api/')
 s=s.replace('"/app/', '"/mixun/admin/')
 s=s.replace('"/business/', '"/mixun/admin/')
 # 旧字符串密钥不能随源代码进入新仓库，保留接口但强制外部配置。
 s=re.sub(r'(?i)((?:private|public|protected)\s+(?:static\s+)?(?:final\s+)?String\s+\w*(?:secret|password|privatekey|accesskey|appkey|aeskey|apikey)\w*\s*=\s*)"[^"\r\n]*"',r'\1""',s)
 s=re.sub(r'(?i)(\.set(?:AccessKeyId|AccessKeySecret|Password|Secret|AppKey|MasterSecret)\()"[^"\r\n]*"',r'\1""',s)
 s=re.sub(r'(?i)(AKIA[0-9A-Z]{16}|LTAI[0-9A-Za-z]{12,})','REDACTED_SOURCE_CREDENTIAL',s)
 return s
def record(p,target,status,reason):
 entries.append({'source':p.relative_to(SRC).as_posix(),'target':target.relative_to(ROOT).as_posix() if target else None,'sourceSha256':sha(p.read_bytes()),'targetSha256':sha(target.read_bytes()) if target and target.exists() else None,'status':status,'reason':reason})
def copyjava(p,origin):
 rel=p.relative_to(origin).as_posix()
 text=p.read_text('utf-8-sig',errors='replace')
 m=re.search(r'^package\s+([\w.]+)\s*;',text,re.M)
 if not m:return record(p,None,'excluded','非有效Java编译单元')
 fq=m[1]+'.'+p.stem
 if fq in reused:return record(p,shared/Path(*fq.split('.')).with_suffix('.java'),'platform-reused','复用若依平台既有公共契约；不导入旧平台实现')
 if ('/service/pay/impl/' in '/'+rel or p.name in {'WxPayCallbackApi.java','AlipayCallbackHandler.java','TikTokPayCallbackApi.java','ApplePayApi.java','AppleServiceImpl.java','AppleService.java'} or '/util/wechatpay/' in '/'+rel or '/util/alipay/' in '/'+rel or '/util/tiktok/pay/' in '/'+rel):
  return record(p,None,'excluded-real-payment','真实支付/出款SDK和回调不迁；由显式模拟支付合同替代')
 # 主容器、数据库/消息中间件/老Swagger/旧Web装配由目标业务配置负责。
 infra={'ApiApplication.java','NettyApplication.java','RuoYiApplication.java','MyBatisPlusConfig.java','Knife4jConfig.java','SwaggerConfig.java','TomcatNio2Config.java','FeignConfig.java','RedissonConfig.java','RedisConfig.java','CacheConfiguration.java','WebMvcConfig.java','FilterConfig.java','GlobalHttpResponseInterceptor.java','RabbitConfig.java','RabbitMqTopicConfig.java','RabbitMqWorkConfig.java','KafkaConfig.java','ChannelKafkaConfig.java','ExtKafkaConfig.java','Lock4jKeyBuilder.java','RedisAspect.java','WxMpConfig.java'}
 if p.name in infra:return record(p,None,'infrastructure-replaced','不复制旧容器及全局基础设施装配；在MixunModuleConfiguration集中受条件控制')
 out=transform(text)
 if re.search(r'^\s*@(?:Service|Component|Repository|RestController|Controller|Configuration|RestControllerAdvice|ControllerAdvice)\b',out,re.M):
  out=out.replace('public class ','public class ',1)
  out=re.sub(r'(?m)^(\s*)(@(?:Service|Component|Repository|RestController|Controller|Configuration|RestControllerAdvice|ControllerAdvice)\b)',r'\1@com.ruoyi.mixun.integration.MixunEnabled\n\1\2',out,count=1)
  newfq=transform(m[1])+'.'+renames.get(p.stem,p.stem)
  out=re.sub(r'(?m)^(\s*)@(Service|Component|Repository|RestController|Controller)\s*$',lambda x:x[1]+'@'+x[2]+'("'+newfq+'")',out)
 # 不复制旧启动入口；不启动Netty独立服务器。
 if '@SpringBootApplication' in out:return record(p,None,'infrastructure-replaced','复用RuoYiApplication启动入口')
 newpackage=re.search(r'^package\s+([\w.]+)\s*;',out,re.M)[1]
 target=DEST/'src/main/java'/Path(*newpackage.split('.'))/(renames.get(p.stem,p.stem)+'.java')
 target.parent.mkdir(parents=True,exist_ok=True)
 if target.exists():raise RuntimeError('重复目标 '+str(target))
 target.write_text(out,'utf-8')
 record(p,target,'imported-adapted','业务源码完整导入；私有包、Jakarta、条件装配、接口前缀与敏感常量转换')
for mod in modules:
 origin=SRC/'mixun'/mod/'src/main/java'
 for p in sorted(origin.rglob('*.java')):copyjava(p,origin)
 for p in sorted(origin.rglob('*.xml')):
  out=transform(p.read_text('utf-8-sig',errors='replace'))
  target=DEST/'src/main/resources/mixun-mapper'/mod/p.name
  target.parent.mkdir(parents=True,exist_ok=True);target.write_text(out,'utf-8');record(p,target,'imported-adapted','保留Mapper SQL，重定位namespace/type包，隔离共享mapper扫描')
 origin=SRC/'mixun'/mod/'src/main/resources'
 for p in sorted(origin.rglob('*')):
  if not p.is_file():continue
  if p.suffix=='.xml' and ('mapper' in p.parts or 'Mapper' in p.name):
   target=DEST/'src/main/resources/mixun-mapper'/mod/p.name
   target.parent.mkdir(parents=True,exist_ok=True);target.write_text(transform(p.read_text('utf-8-sig',errors='replace')),'utf-8');record(p,target,'imported-adapted','保留Mapper SQL并隔离资源扫描')
  else:record(p,None,'configuration-not-imported','不复制原环境配置、凭据、日志和容器设置；目标使用现平台环境')
origin=SRC/'mixun/mixun-admin/src/main/java'
for p in sorted((origin/'com/ruoyi/web/controller/business').glob('*.java')):copyjava(p,origin)
origin=SRC/'netty-chat/src/main/java'
for p in sorted(origin.rglob('*.java')):copyjava(p,origin)
for p in sorted((SRC/'netty-chat/src/main/resources').rglob('*')):
 if p.is_file():record(p,None,'configuration-not-imported','Netty旧环境/日志配置不导入，随主容器条件装配')
(DEST/'import-manifest.json').write_text(json.dumps({'sourceRoot':str(SRC),'entries':entries},ensure_ascii=False,indent=2),'utf-8')
print(json.dumps({'entries':len(entries),'java':len(list((DEST/'src/main/java').rglob('*.java')))},ensure_ascii=False))
