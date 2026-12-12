# ERP Quote Image RPA

This folder contains two scripts:

1. `prepare_rpa_input.py`  
   Convert raw export excel into a clean task list.

2. `rpa_download_jd_images.py`  
   Conservative browser RPA: open item page, extract up to 5 images (1 main + 4 extra), download locally, and write result sheet.

## 1) Prepare Task Input

Input default:

`scripts/erp-quote-image-rpa/input/ExportBill_20260424011545.xls`

Output default:

`scripts/erp-quote-image-rpa/output/rpa_source_links.xlsx`

Run:

```powershell
cd D:\编程导航项目\00AI超级智能体\yu-ai-agent

& "C:\Users\admin\.cache\codex-runtimes\codex-primary-runtime\dependencies\python\python.exe" `
  scripts\erp-quote-image-rpa\prepare_rpa_input.py
```

## 2) Conservative Production Mode (RPA)

Install dependencies:

```powershell
cd D:\编程导航项目\00AI超级智能体\yu-ai-agent

& "C:\Users\admin\.cache\codex-runtimes\codex-primary-runtime\dependencies\python\python.exe" -m pip install -r scripts\erp-quote-image-rpa\requirements.txt
& "C:\Users\admin\.cache\codex-runtimes\codex-primary-runtime\dependencies\python\python.exe" -m playwright install chromium
```

Run small batch first:

```powershell
& "C:\Users\admin\.cache\codex-runtimes\codex-primary-runtime\dependencies\python\python.exe" `
  scripts\erp-quote-image-rpa\rpa_download_jd_images.py `
  --max-count 30 `
  --headed
```

Run full batch:

```powershell
& "C:\Users\admin\.cache\codex-runtimes\codex-primary-runtime\dependencies\python\python.exe" `
  scripts\erp-quote-image-rpa\rpa_download_jd_images.py `
  --headed
```

## Key safety controls

- `--stop-on-captcha` (default on): stop whole run when captcha/verify detected
- `--skip-completed` (default on): resume mode, skip already successful rows
- `--retry-per-item 1`: small retry only
- `--batch-size 30`
- `--batch-pause-min 120 --batch-pause-max 240`
- `--item-gap-min 2 --item-gap-max 5`
- `--max-consecutive-failures 8`
- `--min-side 220` to filter tiny non-product images
- default behavior clears old images of same item (clean rerun)

## Outputs

- Images: `scripts/erp-quote-image-rpa/output/images/`
- Result xlsx: `scripts/erp-quote-image-rpa/output/rpa_download_result.xlsx`
- Result csv: `scripts/erp-quote-image-rpa/output/rpa_download_result.csv`
- Progress checkpoint: `scripts/erp-quote-image-rpa/output/rpa_download_result.progress.csv`
- Completed list: `scripts/erp-quote-image-rpa/output/rpa_download_result_completed.xlsx`
- Retry queue: `scripts/erp-quote-image-rpa/output/rpa_download_result_retry_queue.xlsx`

Important result columns:

- `task_key`: unique key for resume / dedupe
- `status`: `success` / `partial_success` / `failed` / `skipped_completed`
- `need_retry`: `1` means not completed and should retry
- `attempt_count`: attempts used in current run
- `main_image_url..extra4_url` and matching local paths

## Throughput estimation

Use this formula:

`ETA(hours) ~= total_rows / rows_per_min / 60`

Typical conservative speed:

- around `2 ~ 4 rows/min` when running with batch pauses
- for `2377` rows: about `10 ~ 20` hours (network and captcha affect this heavily)
