<!-- 
	智慧医疗小程序 - 医师讲台页面
	功能：在线视频播放、点赞、评论、分享
	设计：现代化视频播放器界面
-->
<template>
    <view class="video-container">
        <!-- ==================== 视频播放区域 ==================== -->
        <swiper class="video-swiper" :vertical="true" :current="currentVideoIndex" @change="onVideoChange"
            :duration="300">
            <swiper-item v-for="(item, index) in video_data" :key="item.id" class="video-item">
                <!-- 视频播放器 -->
                <view class="video-wrapper">
                    <video :id="`video-${index}`" class="video-player" :src="item.url" :poster="item.poster || ''"
                        :autoplay="false" :loop="false" :muted="false" :show-center-play-btn="true"
                        :show-play-btn="true" :show-fullscreen-btn="true" :show-progress="true" :show-loading="true"
                        :controls="true" object-fit="cover" :enable-progress-gesture="true" :enable-play-gesture="true"
                        :page-gesture="false" :direction="0" @error="videoErrorCallback" @play="onVideoPlay(index)"
                        @pause="onVideoPause(index)" @ended="onVideoEnded(index)" @waiting="onVideoWaiting(index)"
                        @canplay="onVideoCanPlay(index)" @loadstart="onVideoLoadStart(index)"></video>

                    <!-- 视频加载状态 -->
                    <view v-if="item.loading" class="video-loading">
                        <view class="loading-spinner"></view>
                        <text class="loading-text">加载中...</text>
                    </view>

                    <!-- 视频错误状态 -->
                    <view v-if="item.hasError" class="video-error" @click="retryVideo(item, index)">
                        <view class="error-icon">⚠️</view>
                        <text class="error-text">视频加载失败</text>
                        <text class="error-retry">点击重试</text>
                    </view>
                </view>

                <!-- ==================== 视频信息覆盖层 ==================== -->
                <view class="video-overlay">
                    <!-- 右侧操作栏 -->
                    <view class="action-sidebar">
                        <!-- 点赞按钮 -->
                        <view class="action-item" @click="toggleLike(item, index)">
                            <view class="action-icon like-icon" :class="{ 'liked': item.isLiked }">
                                <text class="icon-text">{{ item.isLiked ? '❤️' : '🤍' }}</text>
                            </view>
                            <text class="action-count">{{ formatCount(item.likeCount || 0) }}</text>
                        </view>

                        <!-- 评论按钮 -->
                        <view class="action-item" @click="showComments(item, index)">
                            <view class="action-icon comment-icon">
                                <text class="icon-text">💬</text>
                            </view>
                            <text class="action-count">{{ formatCount(item.commentCount || 0) }}</text>
                        </view>

                        <!-- 分享按钮 -->
                        <view class="action-item" @click="shareVideo(item, index)">
                            <view class="action-icon share-icon">
                                <text class="icon-text">📤</text>
                            </view>
                            <text class="action-count">分享</text>
                        </view>

                        <!-- 收藏按钮 -->
                        <view class="action-item" @click="toggleFavorite(item, index)">
                            <view class="action-icon favorite-icon" :class="{ 'favorited': item.isFavorited }">
                                <text class="icon-text">{{ item.isFavorited ? '⭐' : '☆' }}</text>
                            </view>
                            <text class="action-count">收藏</text>
                        </view>
                    </view>

                    <!-- 底部信息区 -->
                    <view class="video-info">
                        <!-- 作者信息 -->
                        <view class="author-info">
                            <image class="author-avatar"
                                :src="(item.author && item.author.avatar) || '/static/other/touxiang.svg.png'"
                                mode="aspectFill"></image>
                            <view class="author-details">
                                <text class="author-name">{{ (item.author && item.author.name) || '医师讲台' }}</text>
                                <text class="author-title">{{ (item.author && item.author.title) || '主任医师' }}</text>
                            </view>
                            <view class="follow-btn" :class="{ 'followed': item.author && item.author.isFollowed }"
                                @click="toggleFollow(item, index)">
                                <text class="follow-text">{{ (item.author && item.author.isFollowed) ? '已关注' : '关注'
                                    }}</text>
                            </view>
                        </view>

                        <!-- 视频描述 -->
                        <view class="video-description">
                            <text class="description-text" :class="{ 'expanded': item.showFullDesc }">
                                {{ item.description || '医学知识分享，专业医师讲解' }}
                            </text>
                            <text v-if="item.description && item.description.length > 50" class="expand-btn"
                                @click="toggleDescription(item, index)">
                                {{ item.showFullDesc ? '收起' : '展开' }}
                            </text>
                        </view>

                        <!-- 视频标签 -->
                        <view class="video-tags" v-if="item.tags && item.tags.length">
                            <text class="tag-item" v-for="tag in item.tags" :key="tag">
                                #{{ tag }}
                            </text>
                        </view>

                        <!-- 播放统计 -->
                        <view class="video-stats">
                            <text class="stat-item">👁️ {{ formatCount(item.viewCount || 0) }}次观看</text>
                            <text class="stat-item">📅 {{ formatTime(item.createTime) }}</text>
                        </view>
                    </view>
                </view>
            </swiper-item>
        </swiper>

        <!-- ==================== 评论弹窗 ==================== -->
        <view v-if="showCommentModal" class="comment-modal" @click="hideComments">
            <view class="comment-content" @click.stop>
                <!-- 评论头部 -->
                <view class="comment-header">
                    <text class="comment-title">评论 ({{ (currentVideo && currentVideo.commentCount) || 0 }})</text>
                    <view class="close-btn" @click="hideComments">
                        <text class="close-text">✕</text>
                    </view>
                </view>

                <!-- 评论列表 -->
                <scroll-view class="comment-list" scroll-y="true">
                    <view class="comment-item" v-for="comment in comments" :key="comment.id">
                        <image class="comment-avatar"
                            :src="(comment.user && comment.user.avatar) || '/static/other/touxiang.svg.png'"
                            mode="aspectFill"></image>
                        <view class="comment-content-wrapper">
                            <view class="comment-user-info">
                                <text class="comment-user-name">{{ (comment.user && comment.user.name) || '匿名用户'
                                    }}</text>
                                <text class="comment-time">{{ formatTime(comment.createTime) }}</text>
                            </view>
                            <text class="comment-text">{{ comment.content }}</text>
                            <view class="comment-actions">
                                <view class="comment-like" @click="toggleCommentLike(comment)">
                                    <text class="like-icon">{{ comment.isLiked ? '❤️' : '🤍' }}</text>
                                    <text class="like-count">{{ comment.likeCount || 0 }}</text>
                                </view>
                                <text class="reply-btn" @click="replyComment(comment)">回复</text>
                            </view>
                        </view>
                    </view>

                    <!-- 空状态 -->
                    <view v-if="!comments.length" class="empty-comments">
                        <text class="empty-text">暂无评论，快来抢沙发吧~</text>
                    </view>
                </scroll-view>

                <!-- 评论输入框 -->
                <view class="comment-input-section">
                    <input class="comment-input" v-model="commentText" placeholder="说点什么..." :focus="commentInputFocus"
                        @confirm="submitComment" />
                    <view class="submit-btn" @click="submitComment">
                        <text class="submit-text">发送</text>
                    </view>
                </view>
            </view>
        </view>

        <!-- ==================== 加载状态 ==================== -->
        <view v-if="loading" class="page-loading">
            <view class="loading-spinner large"></view>
            <text class="loading-text">加载视频中...</text>
        </view>
    </view>
</template>

<script>
export default {
    // ==================== 页面数据定义 ====================
    data() {
        return {
            // 视频数据
            video_data: [],
            currentVideoIndex: 0,
            loading: true,

            // 评论相关
            showCommentModal: false,
            comments: [],
            commentText: '',
            commentInputFocus: false,
            currentVideo: null,
            currentVideoIndexForComment: -1,

            // 播放状态
            playingVideos: new Set(),
        }
    },

    // ==================== 页面生命周期 ====================
    async onLoad() {
        await this.loadVideoData();
    },

    onReady() {
        // 初始化视频上下文
        this.initVideoContexts();
    },

    onUnload() {
        // 清理资源
        this.cleanupVideos();
    },

    // ==================== 页面方法定义 ====================
    methods: {
        /**
         * ==================== 数据加载方法 ====================
         */

        /**
         * 加载视频数据
         */
        async loadVideoData() {
            try {
                this.loading = true;
                let res = await this.$u.api.getVideo();

                if (res && res.code === 200 && res.data && res.data.length > 0) {
                    // 处理视频数据，添加默认属性
                    this.video_data = (res.data || []).map((item, index) => {

                        // 获取视频URL，支持多种字段名
                        let videoUrl = item.url || item.videoUrl || item.src || item.video_url || '';
                        let posterUrl = item.poster || item.coverImage || item.cover || item.thumbnail || '';

                        return {
                            ...item,
                            id: item.id || index,
                            isLiked: false,
                            isFavorited: false,
                            likeCount: item.likeCount || item.like_count || Math.floor(Math.random() * 1000),
                            commentCount: item.commentCount || item.comment_count || Math.floor(Math.random() * 100),
                            viewCount: item.viewCount || item.view_count || Math.floor(Math.random() * 10000),
                            showFullDesc: false,
                            loading: false,
                            hasError: false,
                            tags: item.tags || item.tag_list || ['医学科普', '健康知识'],
                            author: {
                                name: (item.author && item.author.name) || item.authorName || item.author_name || '医师讲台',
                                title: (item.author && item.author.title) || item.authorTitle || item.author_title || '主任医师',
                                avatar: (item.author && item.author.avatar) || item.authorAvatar || item.author_avatar || '/static/other/touxiang.svg.png',
                                isFollowed: false
                            },
                            createTime: item.createTime || item.create_time || new Date().toISOString(),
                            // 确保视频URL格式正确
                            url: videoUrl,
                            poster: posterUrl,
                            // 添加描述信息
                            description: item.description || item.desc || item.content || '医学知识分享，专业医师讲解'
                        };
                    });

                    // 检查是否有有效的视频URL
                    const validVideos = this.video_data.filter(item => item.url && item.url.trim());
                    if (validVideos.length === 0) {

                        this.loadSampleData();
                        uni.showToast({
                            title: '视频数据异常，已加载示例',
                            icon: 'none'
                        });
                    }
                } else {

                    uni.showToast({
                        title: (res && res.message) || '暂无视频数据',
                        icon: 'none'
                    });
                    // 使用示例数据
                    this.loadSampleData();
                }
            } catch (error) {

                uni.showToast({
                    title: '网络错误，请重试',
                    icon: 'none'
                });
                // 使用示例数据
                this.loadSampleData();
            } finally {
                this.loading = false;
            }
        },

        /**
         * 加载示例数据
         */
        loadSampleData() {
            this.video_data = [
                {
                    id: 1,
                    url: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4',
                    poster: 'https://img.yzcdn.cn/vant/cat.jpeg',
                    description: '医学基础知识讲解，帮助大家了解人体结构和基本医学常识。这是一个详细的医学科普视频，适合医学爱好者和专业人士观看学习。',
                    isLiked: false,
                    isFavorited: false,
                    likeCount: 1234,
                    commentCount: 56,
                    viewCount: 12580,
                    showFullDesc: false,
                    loading: false,
                    hasError: false,
                    tags: ['医学基础', '科普教育', '人体结构'],
                    author: {
                        name: '张医师',
                        title: '主任医师',
                        avatar: '/static/other/touxiang.svg.png',
                        isFollowed: false
                    },
                    createTime: new Date(Date.now() - 86400000).toISOString()
                },
                {
                    id: 2,
                    url: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4',
                    poster: 'https://img.yzcdn.cn/vant/cat.jpeg',
                    description: '心血管疾病预防与治疗方法详解，专业医师为您讲解心脏健康知识。',
                    isLiked: false,
                    isFavorited: false,
                    likeCount: 2580,
                    commentCount: 89,
                    viewCount: 25600,
                    showFullDesc: false,
                    loading: false,
                    hasError: false,
                    tags: ['心血管', '疾病预防', '健康知识'],
                    author: {
                        name: '李医师',
                        title: '心内科主任',
                        avatar: '/static/other/touxiang.svg.png',
                        isFollowed: false
                    },
                    createTime: new Date(Date.now() - 172800000).toISOString()
                }
            ];
        },

        /**
         * ==================== 视频播放控制 ====================
         */

        /**
         * 初始化视频上下文
         */
        initVideoContexts() {
            this.video_data.forEach((item, index) => {
                try {
                    const videoContext = uni.createVideoContext(`video-${index}`, this);
                    item.videoContext = videoContext;
                } catch (error) {

                }
            });
        },

        /**
         * 视频切换事件
         */
        onVideoChange(e) {
            const newIndex = e.detail.current;
            const oldIndex = this.currentVideoIndex;

            // 暂停上一个视频
            if (oldIndex !== newIndex && this.video_data[oldIndex] && this.video_data[oldIndex].videoContext) {
                this.video_data[oldIndex].videoContext.pause();
                this.playingVideos.delete(oldIndex);
            }

            this.currentVideoIndex = newIndex;
        },

        /**
         * 视频播放事件
         */
        onVideoPlay(index) {
            this.playingVideos.add(index);

        },

        /**
         * 视频暂停事件
         */
        onVideoPause(index) {
            this.playingVideos.delete(index);

        },

        /**
         * 视频结束事件
         */
        onVideoEnded(index) {
            this.playingVideos.delete(index);

        },

        /**
         * 视频等待事件
         */
        onVideoWaiting(index) {

        },

        /**
         * 视频可以播放事件
         */
        onVideoCanPlay(index) {

        },

        /**
         * 视频加载开始事件
         */
        onVideoLoadStart(index) {

        },

        /**
         * 视频错误回调
         */
        videoErrorCallback(e) {

            // 从事件中获取视频索引
            const videoId = e.target.id;
            const index = videoId ? parseInt(videoId.replace('video-', '')) : -1;

            if (index >= 0 && this.video_data[index]) {
                this.video_data[index].hasError = true;
                this.video_data[index].loading = false;
            }

            uni.showModal({
                title: '播放错误',
                content: (e.target && e.target.errMsg) || '视频播放失败，请检查网络连接或视频链接是否有效',
                showCancel: false,
                confirmText: '知道了'
            });
        },

        /**
         * 清理视频资源
         */
        cleanupVideos() {
            this.playingVideos.clear();
            this.video_data.forEach(item => {
                if (item.videoContext) {
                    try {
                        item.videoContext.pause();
                    } catch (error) {

                    }
                }
            });
        },

        /**
         * 重试视频播放
         */
        retryVideo(item, index) {

            // 重置错误状态
            item.hasError = false;
            item.loading = true;

            // 如果有视频上下文，尝试重新播放
            if (item.videoContext) {
                try {
                    item.videoContext.play();
                } catch (error) {

                    item.hasError = true;
                    item.loading = false;
                }
            } else {
                // 重新初始化视频上下文
                setTimeout(() => {
                    try {
                        const videoContext = uni.createVideoContext(`video-${index}`, this);
                        item.videoContext = videoContext;
                        videoContext.play();
                    } catch (error) {

                        item.hasError = true;
                        item.loading = false;
                    }
                }, 100);
            }
        },

        /**
         * ==================== 交互功能方法 ====================
         */

        /**
         * 切换点赞状态
         */
        toggleLike(item, index) {
            item.isLiked = !item.isLiked;
            item.likeCount += item.isLiked ? 1 : -1;

            // 点赞动画效果
            uni.showToast({
                title: item.isLiked ? '点赞成功' : '取消点赞',
                icon: 'none',
                duration: 1000
            });

            // 这里可以调用API同步到服务器
            this.syncLikeStatus(item);
        },

        /**
         * 切换收藏状态
         */
        toggleFavorite(item, index) {
            item.isFavorited = !item.isFavorited;

            uni.showToast({
                title: item.isFavorited ? '收藏成功' : '取消收藏',
                icon: 'none',
                duration: 1000
            });

            // 同步收藏状态到服务器
            this.syncFavoriteStatus(item);
        },

        /**
         * 切换关注状态
         */
        toggleFollow(item, index) {
            item.author.isFollowed = !item.author.isFollowed;

            uni.showToast({
                title: item.author.isFollowed ? '关注成功' : '取消关注',
                icon: 'none',
                duration: 1000
            });
        },

        /**
         * 切换描述展开状态
         */
        toggleDescription(item, index) {
            item.showFullDesc = !item.showFullDesc;
        },

        /**
         * 分享视频
         */
        shareVideo(item, index) {
            uni.showActionSheet({
                itemList: ['分享到微信', '分享到朋友圈', '复制链接'],
                success: (res) => {
                    switch (res.tapIndex) {
                        case 0:
                            uni.showToast({ title: '分享到微信', icon: 'none' });
                            break;
                        case 1:
                            uni.showToast({ title: '分享到朋友圈', icon: 'none' });
                            break;
                        case 2:
                            uni.setClipboardData({
                                data: item.url,
                                success: () => {
                                    uni.showToast({ title: '链接已复制', icon: 'none' });
                                }
                            });
                            break;
                    }
                }
            });
        },

        /**
         * ==================== 评论功能方法 ====================
         */

        /**
         * 显示评论
         */
        async showComments(item, index) {
            this.currentVideo = item;
            this.currentVideoIndexForComment = index;
            this.showCommentModal = true;

            // 加载评论数据
            await this.loadComments(item);
        },

        /**
         * 隐藏评论
         */
        hideComments() {
            this.showCommentModal = false;
            this.commentText = '';
            this.commentInputFocus = false;
        },

        /**
         * 加载评论数据
         */
        async loadComments(item) {
            try {
                // 这里应该调用API获取评论数据
                // 暂时使用示例数据
                this.comments = [
                    {
                        id: 1,
                        content: '讲解得很详细，学到了很多医学知识！',
                        user: {
                            name: '医学爱好者',
                            avatar: '/static/other/touxiang.svg.png'
                        },
                        likeCount: 12,
                        isLiked: false,
                        createTime: new Date(Date.now() - 3600000).toISOString()
                    },
                    {
                        id: 2,
                        content: '希望能多分享一些这样的科普视频，对我们很有帮助',
                        user: {
                            name: '健康小助手',
                            avatar: '/static/other/touxiang.svg.png'
                        },
                        likeCount: 8,
                        isLiked: false,
                        createTime: new Date(Date.now() - 7200000).toISOString()
                    },
                    {
                        id: 3,
                        content: '医师讲解得非常专业，点赞👍',
                        user: {
                            name: '学医的小白',
                            avatar: '/static/other/touxiang.svg.png'
                        },
                        likeCount: 15,
                        isLiked: false,
                        createTime: new Date(Date.now() - 10800000).toISOString()
                    }
                ];
            } catch (error) {

                this.comments = [];
            }
        },

        /**
         * 提交评论
         */
        async submitComment() {
            if (!this.commentText.trim()) {
                uni.showToast({
                    title: '请输入评论内容',
                    icon: 'none'
                });
                return;
            }

            try {
                // 这里应该调用API提交评论
                const newComment = {
                    id: Date.now(),
                    content: this.commentText.trim(),
                    user: {
                        name: '我',
                        avatar: '/static/other/touxiang.svg.png'
                    },
                    likeCount: 0,
                    isLiked: false,
                    createTime: new Date().toISOString()
                };

                this.comments.unshift(newComment);
                this.currentVideo.commentCount++;
                this.commentText = '';

                uni.showToast({
                    title: '评论成功',
                    icon: 'none'
                });
            } catch (error) {

                uni.showToast({
                    title: '评论失败，请重试',
                    icon: 'none'
                });
            }
        },

        /**
         * 切换评论点赞
         */
        toggleCommentLike(comment) {
            comment.isLiked = !comment.isLiked;
            comment.likeCount += comment.isLiked ? 1 : -1;
        },

        /**
         * 回复评论
         */
        replyComment(comment) {
            this.commentText = `@${comment.user.name} `;
            this.commentInputFocus = true;
        },

        /**
         * ==================== 工具方法 ====================
         */

        /**
         * 格式化数字
         */
        formatCount(count) {
            if (count < 1000) return count.toString();
            if (count < 10000) return (count / 1000).toFixed(1) + 'k';
            return (count / 10000).toFixed(1) + 'w';
        },

        /**
         * 格式化时间
         */
        formatTime(timeString) {
            if (!timeString) return '';

            const time = new Date(timeString);
            const now = new Date();
            const diff = now - time;

            const minutes = Math.floor(diff / 60000);
            const hours = Math.floor(diff / 3600000);
            const days = Math.floor(diff / 86400000);

            if (minutes < 1) return '刚刚';
            if (minutes < 60) return `${minutes}分钟前`;
            if (hours < 24) return `${hours}小时前`;
            if (days < 7) return `${days}天前`;

            return time.toLocaleDateString();
        },

        /**
         * 同步点赞状态到服务器
         */
        async syncLikeStatus(item) {
            try {
                // 这里调用API同步点赞状态

            } catch (error) {

            }
        },

        /**
         * 同步收藏状态到服务器
         */
        async syncFavoriteStatus(item) {
            try {
                // 这里调用API同步收藏状态

            } catch (error) {

            }
        }
    }
}
</script>

<!-- ==================== 页面样式定义 ==================== -->
<style scoped>
/* ==================== 全局样式 ==================== */
page {
    background-color: #000;
    height: 100vh;
    overflow: hidden;
}

.video-container {
    width: 100%;
    height: 100vh;
    background-color: #000;
    position: relative;
}

/* ==================== 视频播放区域 ==================== */
.video-swiper {
    width: 100%;
    height: 100vh;
}

.video-item {
    width: 100%;
    height: 100vh;
    position: relative;
}

.video-wrapper {
    width: 100%;
    height: 100vh;
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
}

.video-player {
    width: 100%;
    height: 100vh;
    object-fit: cover;
}

.video-loading {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    display: flex;
    flex-direction: column;
    align-items: center;
    color: #fff;
    z-index: 20;
}

.loading-spinner {
    width: 40rpx;
    height: 40rpx;
    border: 4rpx solid rgba(255, 255, 255, 0.3);
    border-top: 4rpx solid #fff;
    border-radius: 50%;
    animation: spin 1s linear infinite;
    margin-bottom: 20rpx;
}

.loading-spinner.large {
    width: 80rpx;
    height: 80rpx;
    border-width: 6rpx;
}

@keyframes spin {
    0% {
        transform: rotate(0deg);
    }

    100% {
        transform: rotate(360deg);
    }
}

.loading-text {
    font-size: 28rpx;
    color: #fff;
}

/* 视频错误状态 */
.video-error {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    display: flex;
    flex-direction: column;
    align-items: center;
    color: #fff;
    z-index: 20;
    cursor: pointer;
}

.error-icon {
    font-size: 80rpx;
    margin-bottom: 20rpx;
}

.error-text {
    font-size: 32rpx;
    color: #fff;
    margin-bottom: 10rpx;
    text-shadow: 0 2rpx 4rpx rgba(0, 0, 0, 0.8);
}

.error-retry {
    font-size: 24rpx;
    color: rgba(255, 255, 255, 0.8);
    padding: 10rpx 20rpx;
    border: 2rpx solid rgba(255, 255, 255, 0.5);
    border-radius: 20rpx;
    text-shadow: 0 2rpx 4rpx rgba(0, 0, 0, 0.8);
}

/* ==================== 视频覆盖层 ==================== */
.video-overlay {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    pointer-events: none;
    z-index: 15;
}

/* ==================== 右侧操作栏 ==================== */
.action-sidebar {
    position: absolute;
    right: 20rpx;
    bottom: 200rpx;
    display: flex;
    flex-direction: column;
    align-items: center;
    pointer-events: auto;
    z-index: 20;
}

.action-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    margin-bottom: 40rpx;
    cursor: pointer;
}

.action-icon {
    width: 100rpx;
    height: 100rpx;
    background: rgba(0, 0, 0, 0.4);
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 10rpx;
    transition: all 0.3s ease;
    backdrop-filter: blur(10rpx);
    border: 2rpx solid rgba(255, 255, 255, 0.2);
}

.action-icon:active {
    transform: scale(0.9);
    background: rgba(0, 0, 0, 0.6);
}

.action-icon.liked {
    background: rgba(255, 20, 147, 0.4);
    border-color: rgba(255, 20, 147, 0.6);
}

.action-icon.favorited {
    background: rgba(255, 215, 0, 0.4);
    border-color: rgba(255, 215, 0, 0.6);
}

.icon-text {
    font-size: 48rpx;
}

.action-count {
    font-size: 22rpx;
    color: #fff;
    text-align: center;
    text-shadow: 0 2rpx 4rpx rgba(0, 0, 0, 0.8);
    font-weight: bold;
}

/* ==================== 底部信息区域 ==================== */
.video-info {
    position: absolute;
    bottom: 0;
    left: 0;
    right: 140rpx;
    padding: 40rpx 30rpx;
    background: linear-gradient(transparent, rgba(0, 0, 0, 0.8));
    pointer-events: auto;
    z-index: 20;
}

.author-info {
    display: flex;
    align-items: center;
    margin-bottom: 20rpx;
}

.author-avatar {
    width: 80rpx;
    height: 80rpx;
    border-radius: 50%;
    border: 2rpx solid #fff;
    margin-right: 20rpx;
}

.author-details {
    flex: 1;
    display: flex;
    flex-direction: column;
}

.author-name {
    font-size: 32rpx;
    color: #fff;
    font-weight: bold;
    margin-bottom: 4rpx;
    text-shadow: 0 2rpx 4rpx rgba(0, 0, 0, 0.8);
}

.author-title {
    font-size: 24rpx;
    color: rgba(255, 255, 255, 0.9);
    text-shadow: 0 2rpx 4rpx rgba(0, 0, 0, 0.8);
}

.follow-btn {
    padding: 12rpx 24rpx;
    background: #ff4757;
    border-radius: 40rpx;
    transition: all 0.3s ease;
}

.follow-btn.followed {
    background: rgba(255, 255, 255, 0.3);
}

.follow-text {
    font-size: 24rpx;
    color: #fff;
    font-weight: bold;
}

.video-description {
    margin-bottom: 20rpx;
}

.description-text {
    font-size: 28rpx;
    color: #fff;
    line-height: 1.4;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    text-shadow: 0 2rpx 4rpx rgba(0, 0, 0, 0.8);
}

.description-text.expanded {
    -webkit-line-clamp: unset;
}

.expand-btn {
    font-size: 24rpx;
    color: rgba(255, 255, 255, 0.8);
    margin-top: 10rpx;
    text-shadow: 0 2rpx 4rpx rgba(0, 0, 0, 0.8);
}

.video-tags {
    margin-bottom: 20rpx;
}

.tag-item {
    display: inline-block;
    padding: 8rpx 16rpx;
    background: rgba(255, 255, 255, 0.3);
    border-radius: 20rpx;
    font-size: 22rpx;
    color: #fff;
    margin-right: 16rpx;
    margin-bottom: 10rpx;
    text-shadow: 0 2rpx 4rpx rgba(0, 0, 0, 0.8);
}

.video-stats {
    display: flex;
    align-items: center;
}

.stat-item {
    font-size: 22rpx;
    color: rgba(255, 255, 255, 0.8);
    margin-right: 30rpx;
    text-shadow: 0 2rpx 4rpx rgba(0, 0, 0, 0.8);
}

/* ==================== 评论弹窗 ==================== */
.comment-modal {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba(0, 0, 0, 0.5);
    z-index: 1000;
    display: flex;
    align-items: flex-end;
}

.comment-content {
    width: 100%;
    max-height: 80vh;
    background: #fff;
    border-radius: 20rpx 20rpx 0 0;
    display: flex;
    flex-direction: column;
}

.comment-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 30rpx;
    border-bottom: 2rpx solid #f5f5f5;
}

.comment-title {
    font-size: 32rpx;
    font-weight: bold;
    color: #333;
}

.close-btn {
    width: 60rpx;
    height: 60rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 50%;
    background: #f5f5f5;
}

.close-text {
    font-size: 28rpx;
    color: #666;
}

.comment-list {
    flex: 1;
    padding: 20rpx 30rpx;
    max-height: 50vh;
}

.comment-item {
    display: flex;
    margin-bottom: 30rpx;
}

.comment-avatar {
    width: 80rpx;
    height: 80rpx;
    border-radius: 50%;
    margin-right: 20rpx;
}

.comment-content-wrapper {
    flex: 1;
}

.comment-user-info {
    display: flex;
    align-items: center;
    margin-bottom: 10rpx;
}

.comment-user-name {
    font-size: 26rpx;
    color: #333;
    font-weight: bold;
    margin-right: 20rpx;
}

.comment-time {
    font-size: 22rpx;
    color: #999;
}

.comment-text {
    font-size: 28rpx;
    color: #333;
    line-height: 1.4;
    margin-bottom: 15rpx;
}

.comment-actions {
    display: flex;
    align-items: center;
}

.comment-like {
    display: flex;
    align-items: center;
    margin-right: 30rpx;
    cursor: pointer;
}

.like-icon {
    margin-right: 8rpx;
    font-size: 24rpx;
}

.like-count {
    font-size: 22rpx;
    color: #666;
}

.reply-btn {
    font-size: 22rpx;
    color: #5677fc;
    cursor: pointer;
}

.empty-comments {
    text-align: center;
    padding: 100rpx 0;
}

.empty-text {
    font-size: 28rpx;
    color: #999;
}

.comment-input-section {
    display: flex;
    align-items: center;
    padding: 20rpx 30rpx;
    border-top: 2rpx solid #f5f5f5;
    background: #fff;
}

.comment-input {
    flex: 1;
    height: 80rpx;
    padding: 0 20rpx;
    background: #f5f5f5;
    border-radius: 40rpx;
    font-size: 28rpx;
    margin-right: 20rpx;
}

.submit-btn {
    padding: 12rpx 24rpx;
    background: #5677fc;
    border-radius: 40rpx;
}

.submit-text {
    font-size: 26rpx;
    color: #fff;
}

/* ==================== 页面加载状态 ==================== */
.page-loading {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: #000;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    z-index: 999;
}
</style>
