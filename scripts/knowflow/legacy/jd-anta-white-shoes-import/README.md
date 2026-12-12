# JD Anta White Shoes Import

这个目录用于把京东安踏白色鞋子商品采集成 ERP 商品资料，并把主图下载到本地静态资源目录。

## 输出位置

默认图片目录：

```text
yu-ai-agent-frontend/public/uploads/products/jd-anta-white-shoes/
```

数据库和 CSV 中保存的是相对访问路径，例如：

```text
/uploads/products/jd-anta-white-shoes/KF-JD-ANTA-0001.jpg
```

本地前端启动后可访问：

```text
http://localhost:3000/uploads/products/jd-anta-white-shoes/KF-JD-ANTA-0001.jpg
```

上线后只需要把前端域名或 IP 换成线上地址，数据库里的相对路径不用改。

## 安装依赖

```powershell
cd D:\编程导航项目\00AI超级智能体\yu-ai-agent
python -m pip install -r scripts\jd-anta-white-shoes-import\requirements.txt
```

## 运行采集

```powershell
python scripts\jd-anta-white-shoes-import\import_jd_anta_white_shoes.py --limit 100
```

脚本会生成：

```text
scripts/jd-anta-white-shoes-import/output/products.csv
scripts/jd-anta-white-shoes-import/output/products.json
scripts/jd-anta-white-shoes-import/output/import_products.sql
scripts/jd-anta-white-shoes-import/output/failures.csv
```

## 导入 MySQL

先确认 `output/import_products.sql` 内容，再执行：

```powershell
mysql -h 127.0.0.1 -P 3306 -u root yu_ai_agent < scripts\jd-anta-white-shoes-import\output\import_products.sql
```

## 说明

- 脚本不会绕验证码、不会使用代理池、不会强行突破访问限制。
- 如果京东搜索页限流，脚本会把失败原因写入 `failures.csv`。
- 图片不存数据库二进制，只保存本地静态路径到 `product_attachment.storage_path`。
- 商品主数据写入 `product` 表，主图写入 `product_attachment` 表，附件类型为 `main_image`。

