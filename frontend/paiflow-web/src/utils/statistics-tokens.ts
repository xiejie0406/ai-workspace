/** 缺失可信Provider用量时保留未知；已报告的部分不能冒充全部。 */
export function totalReportedTokens(rows: unknown): number | null {
  if (!Array.isArray(rows)) return null;
  let sum = 0;
  for (const row of rows) {
    if (
      !row ||
      typeof row.count !== 'number' ||
      !Number.isFinite(row.count) ||
      row.count < 0
    )
      return null;
    sum += row.count;
  }
  return sum;
}
export function displayStatistic(value: unknown): string | number {
  return typeof value === 'number' && Number.isFinite(value) ? value : '待确认';
}
