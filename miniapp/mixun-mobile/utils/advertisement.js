// 只识别旧广告专属行；真实消息、动态和引用业务字段优先，不能因附带adId误删。
export function isLegacyAdEntry(item) {
  if (!item || !item.adId) return false
  const business = item.msgId != null || item.talkId != null || item.msgContent != null || item.content != null || item.userinfo != null || item.quoteMsgId != null
  return !business
}
