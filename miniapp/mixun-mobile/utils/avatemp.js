import { saveAvatar } from './platform-media.js'
import { changeData, getJsonData } from '@/utils/files.js';
import { deleteFile } from '@/utils/file.js';

// 缓存的工具函数
export const saveAvatarTemp = (url,gid,uid) => {
    if (typeof plus === "undefined") return saveAvatar(url,gid,uid)
	let fname = url.substring(url.lastIndexOf('/') + 1); // 从最后一个'/'开始截取到结尾部分作为文件名
	let ext = fname.split('.').pop(); // 将文件名按'.'进行切片并返回最后一个元素（即后缀）

	let filesDir = `_doc/temp/chatAva/${gid}/`
	const pathUrl = plus.io.convertLocalFileSystemURL(filesDir)+ gid + '.json'
	return new Promise((res,rej) => {


		let dtask = plus.downloader.createDownload(url, {
				filename: filesDir+`ava_${uid}.${ext}` //利用保存路径，实现下载文件的重命名
			},
			function(d, status) {
				//d为下载的文件对象
				if (status == 200) {
					//下载成功,d.filename是文件在保存在本地的相对路径，使用下面的API可转为平台绝对路径
					let fontUrl = plus.io.convertLocalFileSystemURL(d.filename);
					getJsonData(pathUrl).then((pathRes) => {
						let arr = []
						if(pathRes){
							arr = JSON.parse(pathRes)
						}

						arr.push(fontUrl)
						changeData(pathUrl, 0, arr);
						res(fontUrl)
					})
				} else {

					plus.downloader.clear(); //下载失败,清除下载任务
					rej(0)
				}
			})
		dtask.start();
	})
}
export const getAllAvaList = (gid) => {
    if (typeof plus === "undefined") return Promise.resolve((uni.getStorageSync(`mixun:avatars:${gid}`) || []).map(item => item.url))
	return new Promise((res,rej) => {
		const pathUrl = plus.io.convertLocalFileSystemURL(`_doc/temp/chatAva/${gid}/`)+ gid + '.json'
		getJsonData(pathUrl).then((pathRes) => {
			let arr = []
			if(pathRes){
				arr = JSON.parse(pathRes)
			}
			res(arr)
		}).catch(() => {
			rej(0)
		})
	})
}
export const delAvaTemp = (gid) => {
    if (typeof plus === "undefined") { uni.removeStorageSync(`mixun:avatars:${gid}`); return }
	// const pathUrl = plus.io.convertLocalFileSystemURL(`_doc/temp/chatAva/${gid}/`)+ gid + '.json'
	// deleteFile(pathUrl)
	const delPathUrl = plus.io.convertLocalFileSystemURL(`_doc/temp/chatAva/${gid}/`)
	plus.io.resolveLocalFileSystemURL(delPathUrl, function(entry) {
		entry.removeRecursively((e) => {

		}, (e) => {

		})
	}, function(e) {

	});

}
