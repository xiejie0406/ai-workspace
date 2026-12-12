/** 执行记录的 JSON 字符串与实时对象使用同一展示语义。 */
export function normalizeExecutionValue(value: unknown): any {
  if (typeof value !== 'string') return value
  const trimmed = value.trim()
  if (!trimmed.startsWith('{') && !trimmed.startsWith('[') && !trimmed.startsWith('"')) return value
  try { return JSON.parse(trimmed) } catch { return value }
}

export function restoreExecutionInput(value: unknown): string {
  if (typeof value === 'string') {
    const original = value
    try {
      const parsed = JSON.parse(value)
      if (parsed === null || typeof parsed === 'number' || typeof parsed === 'boolean') return original
      value = parsed
    } catch { return original }
  }
  if (typeof value === 'string') return value
  if (value && typeof value === 'object') {
    const record = value as Record<string, unknown>
    if (typeof record.input === 'string') return record.input
    if (typeof record.user_input === 'string') return record.user_input
    return JSON.stringify(value)
  }
  return value === undefined ? '' : String(value)
}

export function outputMedia(value: unknown, field = ''): { url: string; kind: 'image'|'audio'|'video'|'link' } | undefined {
  if (typeof value !== 'string' || !/^(https?:\/\/|\/)/i.test(value)) return
  const kind = /audio|tts/i.test(field) || /\.(mp3|wav|ogg|m4a)(\?|#|$)/i.test(value) ? 'audio'
    : /video/i.test(field) || /\.(mp4|webm|mov)(\?|#|$)/i.test(value) ? 'video'
    : /image|cover/i.test(field) || /\.(png|jpe?g|webp|gif)(\?|#|$)/i.test(value) ? 'image' : 'link'
  return { url: value, kind }
}
