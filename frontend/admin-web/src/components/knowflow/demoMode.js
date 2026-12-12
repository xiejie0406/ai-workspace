import { ref } from 'vue'
// 正式API失败时不得自动模拟业务写入成功。
export const demoMode = ref(false)
export const requireDemoMode = error => { if (!demoMode.value) throw error }
