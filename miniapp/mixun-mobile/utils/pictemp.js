import { cachedPicture, cachePicture, removePicture } from './platform-media.js'
const imageReference = /^(?:https?:\/\/|\/|blob:|file:|wxfile:|_doc\/|_www\/)/i
export function normalizeChatImage(value) {
    const content = String(value ?? '').trim()
    if (!content) return ''
    // 修复旧缓存曾把完整URL误当裸base64的情况，不清空其他聊天记录。
    const polluted = /^data:image\/[^;,]+;base64,(https?:\/\/.*)$/i.exec(content)
    if (polluted) return polluted[1]
    if (/^(?:https?:\/\/|\/\/|blob:|file:|wxfile:|_doc\/|_www\/|data:image\/)/i.test(content)) return content
    const bare = content.replace(/\s/g, '')
    return /^[A-Za-z0-9+/]+={0,2}$/.test(bare) ? 'data:image/png;base64,' + bare : content
}
export function chatImageSource(content, group, id) {
    const normalized = normalizeChatImage(content)
    // 历史HTTP/本地URL优先，防止旧的污染缓存盖住服务端真实图片地址。
    if (imageReference.test(normalized)) return normalized
    return getChatPicUrl(group, id) || normalized
}
export const getChatPicUrl = (gkey, mid) => {
    if (typeof plus === "undefined") return cachedPicture(gkey, mid)
	const filePathUrl = plus.io.convertLocalFileSystemURL(`_doc/temp_chatPic/${gkey}/mpic_${mid}.png`)
	return filePathUrl
}
export const delChatPicTemp = (gkey, mid) => {
    if (typeof plus === "undefined") return removePicture(gkey, mid)
	const delPathUrl = plus.io.convertLocalFileSystemURL(`_doc/temp_chatPic/${gkey}/mpic_${mid}.png`)
	plus.io.resolveLocalFileSystemURL(delPathUrl, function(entry) {
		entry.removeRecursively((e) => {

		}, (e) => {

		})
	}, function(e) {

	});

}
export const catchBase64Img = (base64Data, gkey, mid) => {
    if (typeof plus === "undefined") return cachePicture(base64Data, gkey, mid)
		var basePath = '_doc'
		var dirPath = `temp_chatPic/${gkey}`
		var fileName = `mpic_${mid}.png`
		var filePath = basePath + '/' + dirPath + '/' + fileName
		var isurl = getChatPicUrl(gkey, mid)
		if(isurl){
			return false
		}
	    plus.io.resolveLocalFileSystemURL(basePath, function(entry) {
	        entry.getDirectory(dirPath, {
	            create: true,
	            exclusive: false
	        }, function(dir) {
				dir.getFile(fileName,{
					create: true,
					exclusive: false
				},function(file) {
					file.createWriter(function(writer) {
						writer.onwrite = function() {

						}
						writer.onerror = (e) => {

						}
						writer.seek(0)
						writer.writeAsBinary(base64Data.replace(/^data:\S+\/\S+;base64,/, ''))
					}, function(e) {

					});
				}, function(e) {

				})
	           
	        }, function(e) {

	        });
	    }, function(e) {

	    });
}
