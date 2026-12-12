// 仅验证既有位置数据，不请求定位、不保存位置、不推导未知坐标。
export function hasValidCoordinates(latitude, longitude) {
  const valid = value => (typeof value === 'number' || typeof value === 'string') && String(value).trim() !== '' && Number.isFinite(Number(value))
  if (!valid(latitude) || !valid(longitude)) return false
  const lat = Number(latitude), lng = Number(longitude)
  return Math.abs(lat) <= 90 && Math.abs(lng) <= 180 && (lat !== 0 || lng !== 0)
}
export function canShowDistance(authorized, latitude, longitude, targetLatitude, targetLongitude) {
  return (authorized === true || authorized === 1 || authorized === '1') && hasValidCoordinates(latitude, longitude) && hasValidCoordinates(targetLatitude, targetLongitude)
}
