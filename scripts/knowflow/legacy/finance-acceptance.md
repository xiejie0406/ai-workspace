# AI 财务助手第三阶段一键验收脚本

入口脚本：

```powershell
.\scripts\finance-acceptance.ps1
```

可选参数：

```powershell
.\scripts\finance-acceptance.ps1 -SkipFrontend
.\scripts\finance-acceptance.ps1 -SkipBackendTests
.\scripts\finance-acceptance.ps1 -SkipBuild
```

验收前建议设置：

```powershell
$env:ERP_MYSQL_URL="jdbc:mysql://127.0.0.1:3306/yu_ai_agent?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false"
$env:ERP_MYSQL_USERNAME="root"
$env:ERP_MYSQL_PASSWORD="REDACTED_KNOWFLOW_SOURCE"
$env:ERP_FINANCE_SCHEMA_INIT="true"
$env:ERP_FINANCE_SEED_DATA_ENABLED="true"
```

生产验收必须设置：

```powershell
$env:ERP_FINANCE_SCHEMA_INIT="false"
$env:ERP_FINANCE_SEED_DATA_ENABLED="false"
$env:ERP_FINANCE_REQUIRE_USER_CONTEXT="true"
$env:ERP_FINANCE_DEV_USER_FALLBACK_ENABLED="false"
```

验收完成后填写：

```text
docs/04-财务助手/第三阶段验收报告.md
```
