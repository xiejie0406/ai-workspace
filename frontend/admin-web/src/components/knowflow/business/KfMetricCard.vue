<template>
  <div class="metric-card">
    <div class="metric-header">
      <span>{{ label }}</span>
      <el-icon class="metric-icon" :class="trendClass">
        <component :is="iconComponent" />
      </el-icon>
    </div>
    <div class="metric-value">{{ value }}</div>
    <div class="metric-change" :class="trendClass">{{ change }}</div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { DataLine, Warning, TrendCharts } from '@element-plus/icons-vue'

const props = defineProps({
  label: String,
  value: String,
  change: String,
  trend: {
    type: String,
    default: 'up'
  }
})

const trendClass = computed(() => `trend-${props.trend}`)
const iconComponent = computed(() => props.trend === 'warn' ? Warning : props.trend === 'up' ? TrendCharts : DataLine)
</script>

<style scoped>
.metric-card {
  min-height: 132px;
  padding: 18px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.metric-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #64748b;
  font-size: 13px;
  font-weight: 600;
}

.metric-icon {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: #ecfeff;
  color: #0f766e;
}

.metric-value {
  margin-top: 16px;
  color: #172033;
  font-size: 30px;
  font-weight: 760;
  letter-spacing: 0;
}

.metric-change {
  margin-top: 8px;
  font-size: 12px;
  font-weight: 600;
}

.trend-up {
  color: #059669;
}

.trend-warn {
  color: #d97706;
}
</style>
