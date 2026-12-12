// 沿用原说说列表的父子索引整理语义，供列表与详情共用；不维护第二份评论状态。
export function formatNearbyComments(data) {
  if (!Array.isArray(data)) return []
  const nodes = data.map(item => ({...item, replyList: []}))
  const nodeIds = new Map(nodes.map(item => [String(item.id), item]))
  const tree = []
  for (const item of nodes) {
    const parent = nodeIds.get(String(item.commentId))
    if (parent && parent !== item) {
      item.replyName = parent.userinfo && parent.userinfo.nickname || ''
      parent.replyList.push(item)
    } else tree.push(item)
  }
  return tree
}
