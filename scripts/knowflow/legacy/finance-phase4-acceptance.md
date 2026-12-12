# AI 财务助手第四阶段验收脚本

## 1. 基础验证

```powershell
.\mvnw.cmd -q -Dtest="com.yupi.yuaiagent.knowflow.erp.finance.*Test" test
.\mvnw.cmd -q -DskipTests compile
cd yu-ai-agent-frontend
npm.cmd run build
```

## 2. 后端接口验收

启动后端后，使用带财务角色的请求头验收：

```text
X-User-Id: 1
X-User-Name: Finance Supervisor
X-User-Roles: admin,finance_supervisor,finance_cashier,ar_accountant,ap_accountant,finance_auditor
X-Request-Id: phase4-acceptance
Idempotency-Key: phase4-acceptance-001
```

必验接口：

- `POST /api/erp/finance/import-batches`
- `GET /api/erp/finance/import-batches/{batchId}/parse-results`
- `POST /api/erp/finance/import-batches/{batchId}/review`
- `POST /api/erp/finance/import-batches/{batchId}/import`
- `GET /api/erp/finance/rules`
- `POST /api/erp/finance/rules/preview`
- `POST /api/erp/finance/risks/{riskId}/process`
- `POST /api/erp/finance/reports/collection-list`
- `GET /api/erp/finance/exports/{taskId}/download`
- `POST /api/erp-ai/finance/chat-with-sources`

## 3. 样例文件

```text
docs/04-财务助手/验收样例数据/finance-phase4-bank-statement.csv
docs/04-财务助手/验收样例数据/finance-phase4-customer-statement.csv
```

## 4. 通过标准

1. 上传样例文件后生成导入批次和解析结果。
2. 复核后可以导入流水或应收数据。
3. 导入后的数据可以参与匹配建议。
4. 风险处理会写入处理记录和审计日志。
5. 报表任务生成后可以下载 CSV 文件。
6. AI 回答返回 `citations`，引用至少一条业务来源。
