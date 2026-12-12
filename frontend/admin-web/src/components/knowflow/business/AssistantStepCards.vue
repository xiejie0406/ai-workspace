<template>
  <section class="assistant-step-cards" aria-label="业务步骤">
    <component
      :is="readonly ? 'div' : 'button'"
      v-for="(step, index) in steps"
      :key="step.key || index"
      class="assistant-step-card"
      :class="{
        active: index === activeIndex,
        done: index < activeIndex,
        pending: index > activeIndex,
        warning: step.state === 'warning' && index >= activeIndex,
        readonly
      }"
      v-bind="readonly ? {} : { type: 'button' }"
      @click="handleSelect(index)"
    >
      <span class="step-index">
        <span v-if="index < activeIndex">✓</span>
        <span v-else>{{ String(index + 1).padStart(2, '0') }}</span>
      </span>
      <span class="step-text">
        <strong>{{ step.title }}</strong>
        <small>{{ step.subtitle }}</small>
        <em class="step-status">{{ getStepStatus(step, index) }}</em>
      </span>
    </component>
  </section>
</template>

<script setup>
const props = defineProps({
  steps: { type: Array, default: () => [] },
  activeIndex: { type: Number, default: 0 },
  readonly: { type: Boolean, default: false }
})

const emit = defineEmits(['select'])

function handleSelect(index) {
  if (props.readonly) return
  emit('select', index)
}

function getStepStatus(step, index) {
  if (index < props.activeIndex) return '已完成'
  if (index === props.activeIndex) {
    return step.state === 'warning' ? '当前需确认' : '当前步骤'
  }
  return step.state === 'warning' ? '待确认' : '未开始'
}
</script>

<style scoped>
.assistant-step-cards {
  display: flex;
  gap: 10px;
  align-items: stretch;
  padding: 14px 18px;
  background: rgba(248, 250, 252, 0.88);
  border-bottom: 1px solid #e6edf5;
}

.assistant-step-card {
  position: relative;
  display: flex;
  flex: 1 1 0;
  min-width: 0;
  gap: 8px;
  align-items: center;
  justify-content: flex-start;
  min-height: 70px;
  padding: 10px 12px 10px 14px;
  text-align: left;
  background: #fff;
  border: 1px solid #e5edf6;
  border-radius: 10px;
  box-shadow: none;
  overflow: hidden;
  transition: background 0.2s, border-color 0.2s, box-shadow 0.2s, opacity 0.2s;
  cursor: pointer;
}

.assistant-step-cards.is-purchase-flow {
  overflow-x: auto;
  scrollbar-width: thin;
}

.assistant-step-cards.is-purchase-flow .assistant-step-card {
  flex: 0 0 142px;
  min-width: 142px;
}

.assistant-step-card::before {
  content: '';
  position: absolute;
  inset: 0 auto 0 0;
  width: 4px;
  background: transparent;
}

.assistant-step-card.readonly {
  cursor: default;
}

.assistant-step-card:not(.readonly):hover {
  background: #f8fbff;
  border-color: #cfe0f5;
}

.assistant-step-card.active {
  background: #eff6ff;
  border-color: #60a5fa;
  box-shadow: 0 8px 18px rgba(37, 99, 235, 0.12), inset 0 0 0 1px rgba(59, 130, 246, 0.18);
}

.assistant-step-card.active::before {
  background: #2563eb;
}

.assistant-step-card.done {
  background: #ecfdf5;
  border-color: #86efac;
}

.assistant-step-card.done::before {
  background: #10b981;
}

.assistant-step-card.pending {
  background: #f8fafc;
  border-color: #e2e8f0;
  opacity: 0.78;
}

.assistant-step-card.warning {
  background: #fff7ed;
  border-color: #fdba74;
}

.assistant-step-card.warning::before {
  background: #f59e0b;
}

.step-index {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  color: #0f172a;
  font-size: 12px;
  font-weight: 600;
  background: #e2e8f0;
  border-radius: 50%;
}

.assistant-step-card.active .step-index {
  background: #3b82f6;
  color: #fff;
}

.assistant-step-card.done .step-index {
  background: #10b981;
  color: #fff;
}

.assistant-step-card.warning .step-index {
  background: #f59e0b;
  color: #fff;
}

.step-text {
  flex: 0 1 auto;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
  line-height: 1.25;
}

.step-text strong {
  display: block;
  color: #0f172a;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.step-text small {
  display: block;
  color: #64748b;
  font-size: 10px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.assistant-step-card.active .step-text strong {
  color: #1d4ed8;
}

.assistant-step-card.done .step-text strong {
  color: #065f46;
}

.assistant-step-card.warning .step-text strong {
  color: #92400e;
}

.step-status {
  display: inline-flex;
  align-self: flex-start;
  padding: 2px 7px;
  color: #64748b;
  font-size: 10px;
  font-style: normal;
  font-weight: 600;
  line-height: 1.2;
  background: #e2e8f0;
  border-radius: 999px;
}

.assistant-step-card.active .step-status {
  color: #1d4ed8;
  background: #dbeafe;
}

.assistant-step-card.done .step-status {
  color: #047857;
  background: #d1fae5;
}

.assistant-step-card.warning .step-status {
  color: #b45309;
  background: #ffedd5;
}

.assistant-step-card.pending .step-status {
  color: #64748b;
  background: #e2e8f0;
}

@media (max-width: 1280px) {
  .assistant-step-cards {
    display: grid;
    grid-template-columns: 1fr;
  }
}
</style>
