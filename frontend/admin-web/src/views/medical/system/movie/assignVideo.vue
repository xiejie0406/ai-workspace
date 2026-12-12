<template>
  <div class="app-container">
    <el-alert v-if="error" :title="error" type="warning" :closable="false" />
    <div id="medical-prism-player" class="prism-player" />
  </div>
</template>

<script>
import api from '@/api/medical/movie/movie'

export default {
  name: 'MedicalVideoPlayer',
  data() { return { error: '', player: null } },
  mounted() { this.loadPlayer() },
  beforeUnmount() { this.player?.dispose() },
  methods: {
    async loadPlayer() {
      if (typeof window.Aliplayer !== 'function') {
        this.error = '视频播放组件尚未配置，请先完成播放器 SDK 接入。'
        return
      }
      try {
        const { data } = await api.getPlayAuthById(this.$route.query.id)
        this.player = new window.Aliplayer({
          id: 'medical-prism-player', width: '100%', height: '500px', autoplay: false,
          controlBarVisibility: 'hover', isLive: false, cover: data.image,
          vid: data.playId, playauth: data.playAuth, encryptType: 1
        })
      } catch (error) {
        this.error = '播放凭证获取失败，请检查医疗服务与视频服务配置。'
      }
    }
  }
}
</script>
