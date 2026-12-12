"""将已保全的医疗业务源码机械转换为若依隔离业务包；不处理密钥或数据库。"""
from pathlib import Path
import re, json

SOURCE = Path(r'D:\1粤嵌毕设\2第三阶段项目\02项目2\uni-app\上线版本h5\medical-v1')
MODULE = Path(__file__).resolve().parent
JAVA = MODULE / 'src/main/java'
PKG = 'com.ruoyi.medical.legacy'
mapping = []

def output(relative, content):
    target = MODULE / relative
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(content, encoding='utf-8')

for group in ['gec-service-systemdemo', 'gec-model', 'gec-common']:
    for source in (SOURCE / group).rglob('*'):
        if not source.is_file() or any(p in ('target', '.idea') for p in source.parts):
            continue
        rel = source.relative_to(SOURCE).as_posix()
        dest = '参考项目/智慧医疗原始工程/medical-v1/' + rel
        reason = '保全原始实现；旧系统账号、认证、安全配置、外部集成和生成器不接管若依运行时'
        active = (group == 'gec-service-systemdemo' and '/src/main/java/com/gec/' in rel and
                  any('/com/gec/'+p+'/' in rel for p in ('medical','uniapp','echarts')))
        active = active or (group == 'gec-model' and '/src/main/java/' in rel)
        if group == 'gec-model' and '/model/system/' in rel:
            active = False
        if source.name == 'SysLoginLogMapper.java':
            active = False
        if active:
            text = source.read_text(encoding='utf-8-sig')
            text = text.replace('com.gec', PKG).replace('javax.annotation.', 'jakarta.annotation.').replace('javax.servlet.', 'jakarta.servlet.')
            text = text.replace('com.alibaba.fastjson.', 'com.alibaba.fastjson2.').replace('org.apache.commons.lang.StringUtils', 'org.apache.commons.lang3.StringUtils')
            # Excel 导出改用若依现有 POI，不再引入已过时的 EasyExcel 注解依赖。
            text = re.sub(r'^import com.alibaba.excel.annotation.ExcelProperty;\s*', '', text, flags=re.M)
            text = re.sub(r'^\s*@ExcelProperty\([^\n]*\)\s*', '\n', text, flags=re.M)
            # 不继承旧权限表达式，所有管理接口复用若依权限服务。
            text = re.sub(r'^\s*@PreAuthorize\([^\n]*\)\s*', '\n', text, flags=re.M)
            text = re.sub(r'^\s*System\.out\.println\([^\n]*\);\s*', '\n', text, flags=re.M)
            if '/controller/' in rel:
                text = text.replace('@RestController', '@RestController\n@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi(\'medical:legacy:manage\')")')
                text = re.sub(r'(@RequestMapping\(")(.*?)("\))', lambda m:m[1]+'/medical/legacy'+m[2]+m[3], text, count=1)
            package = re.search(r'^package ([^;]+);', text, re.M).group(1)
            dest = 'src/main/java/' + package.replace('.', '/') + '/' + source.name
            output(dest, text)
            reason = '业务源码迁入；Jakarta/Fastjson2/包名适配；管理接口加医疗前缀及若依权限'
        elif group == 'gec-service-systemdemo' and '/src/main/resources/' in rel and source.suffix == '.xml':
            text = source.read_text(encoding='utf-8-sig').replace('com.gec', PKG)
            # 系统账号/菜单 SQL 不进入医疗专用会话工厂。
            if not source.name.startswith('Sys'):
                suffix = rel.split('/src/main/resources/',1)[1]
                dest = 'src/main/resources/medical-legacy/' + suffix
                output(dest, text)
                reason = '业务Mapper迁入独立医疗SqlSessionFactory；不由平台Mapper扫描加载'
        mapping.append({'source':rel,'target':dest,'reason':reason})

# 公共返回协议保持旧客户端 code/message/data 形态，不导入旧账号模型运行设施。
for name in ['Result.java', 'ResultCodeEnum.java']:
    f = next((SOURCE/'gec-common').rglob(name))
    text = f.read_text(encoding='utf-8-sig').replace('com.gec', PKG)
    target = 'src/main/java/' + PKG.replace('.', '/') + '/system/common/' + name
    output(target, text)
    for row in mapping:
        if row['source'] == f.relative_to(SOURCE).as_posix():
            row.update(target=target, reason='保留旧客户端响应结构，身份与权限由若依管理')

def replace_method(text, marker, replacement):
    start = text.index(marker)
    begin = text.index('{', start)
    depth, pos = 1, begin + 1
    while depth:
        depth += (text[pos] == '{') - (text[pos] == '}')
        pos += 1
    return text[:begin] + '{\n' + replacement + '\n    }' + text[pos:]

for row in mapping:
    if not row['target'].startswith('src/main/java/'):
        continue
    target = MODULE / row['target']
    text = target.read_text(encoding='utf-8')
    for annotation in ['@RestController', '@Service', '@Component']:
        if annotation in text:
            text = text.replace(annotation, annotation+'\n@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")')
    text = re.sub(r'^import com\.ruoyi\.medical\.legacy\.aop\.[^;]+;\s*', '', text, flags=re.M)
    text = re.sub(r'^\s*@(ClearAndReloadCache|Limiting)(\([^\n]*\))?\s*', '\n', text, flags=re.M)
    if target.name == 'ArticleController.java':
        text = re.sub(r'^import cn\.hutool[^;]+;\s*', '', text, flags=re.M)
        text = replace_method(text, 'public Result All()', '        return Result.ok(articleService.list());')
        text = replace_method(text, 'private Boolean getLock(', '        return Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(key, "1", 10L, TimeUnit.MINUTES));')
        text = text.replace('"AllArticle"', '"medical:article:all"')
    if target.name == 'MovieController.java':
        text = re.sub(r'^import .*VodTemplate;\s*', '', text, flags=re.M)
        text = re.sub(r'@Autowired\s+private VodTemplate vodTemplate;', '', text)
        text = replace_method(text, 'public Result getPlayAuth(', '        return Result.fail().message("视频点播凭证尚未接入新的受管配置，未调用外部服务");')
    if target.name == 'ConsultationController.java':
        text = re.sub(r'^import .*MailController;\s*', '', text, flags=re.M)
        text = re.sub(r'@Autowired\s+private MailController mailController;', '', text)
        text = replace_method(text, 'public Result add(', '        return consultationService.save(consultation) ? Result.ok().message("问诊记录已保存，原邮件通道未接入，未发送邮件") : Result.fail();')
    if target.name == 'VoucherOrderController.java':
        text = re.sub(r'^import (org\.redisson\.[^;]+|.*RedisIdWorker);\s*', '', text, flags=re.M)
        text = re.sub(r'@(Autowired|Resource)\s+private (RedissonClient|RedisIdWorker) \w+;', '', text)
        text = replace_method(text, 'public Result getVoucherOrder(', '        return Result.fail().message("领取优惠券请使用带患者归属与数据库事务的 /medical/app/voucher-order/buyCoupon 接口");')
    if target.name == 'DoctorInfoController.java':
        text = re.sub(r'^import .*ExcelUtils1;\s*', '', text, flags=re.M)
        text = replace_method(text, 'public void getExcel1(', '''        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=doctors.xlsx");
        try (XSSFWorkbook book = new XSSFWorkbook()) {
            XSSFSheet sheet = book.createSheet("医生");
            String[] headers = {"姓名", "科室ID", "介绍", "科室", "详情", "图片"};
            XSSFRow heading = sheet.createRow(0);
            for (int c=0;c<headers.length;c++) heading.createCell(c).setCellValue(headers[c]);
            int r=1;
            for (DoctorInfo doctor:doctorInfoService.list()) {
                XSSFRow row=sheet.createRow(r++);
                String[] values={doctor.getName(),String.valueOf(doctor.getDeptId()),doctor.getIntroduction(),doctor.getDeptName(),doctor.getDetail(),doctor.getImage()};
                for (int c=0;c<values.length;c++) row.createCell(c).setCellValue(values[c] == null ? "" : values[c]);
            }
            book.write(response.getOutputStream());
        }''')
    text = text.replace('hpvVo.getGender() == "男"', '"男".equals(hpvVo.getGender())')
    target.write_text(text, encoding='utf-8')

for target in (MODULE/'src/main/resources/medical-legacy').rglob('Sys*.xml'):
    target.unlink()
for target in (JAVA/PKG.replace('.', '/')/'model/system').glob('*.java'):
    target.unlink()
old_audit_mapper=JAVA/PKG.replace('.', '/')/'medical/mapper/SysLoginLogMapper.java'
if old_audit_mapper.exists():
    old_audit_mapper.unlink()
for row in mapping:
    name=Path(row['source']).name
    if name in ('WebSecurityConfig.java','TokenLoginFilter.java','TokenAuthenticationFilter.java','SysLoginController.java'):
        row['runtimeReplacement']='若依既有 /login、/register、Bearer token 和权限服务；medical/app 对患者业务校验绑定'
    elif name == 'UploadController.java':
        row['runtimeReplacement']='src/main/java/com/ruoyi/medical/app/MedicalUploadController.java；图片复用本地平台设施，VOD 明确未接通'
    elif name == 'BaseContext.java':
        row['runtimeReplacement']='src/main/java/com/ruoyi/medical/legacy/system/util/BaseContext.java；读取若依当前身份'
    elif name in ('SysUserController.java','SysRoleController.java','SysMenuController.java','SysLoginLogController.java'):
        row['runtimeReplacement']='若依既有系统用户、角色、菜单、登录日志管理；不注册原 sys 接口'
    elif name in ('MsmApiController.java','AlipayController.java','MailController.java','QRCodeController.java'):
        row['runtimeReplacement']='外部集成原始代码保全；短信/支付/邮件实际发送/二维码未联机，未复制原密钥或匿名入口'
    elif name == 'ConsultationController.java':
        row['reason']+='；保存问诊记录与邮件发送分开，返回未发送状态'
    elif name == 'MovieController.java':
        row['reason']+='；视频目录可查询，VOD凭证明确未接通'
output('migration-source-map.json', json.dumps(mapping,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({'mapped':len(mapping),'activeJava':len(list(JAVA.rglob('*.java')))},ensure_ascii=False))
