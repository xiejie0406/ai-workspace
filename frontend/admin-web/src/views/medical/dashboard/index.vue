<template>
  <div class="dashboard-container">
    <div class="dashboard-text">name: {{ name }}</div>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import useUserStore from '@/store/modules/user'

export default {
  name: 'Dashboard',
  computed: {
    name() { return useUserStore().name }
  }
}
</script>

<style lang="scss" scoped>
    .dashboard {
      &-container {
        margin: 30px;
      }
  
      &-text {
        font-size: 16px;
        line-height: 46px;
      }
    }
</style>
