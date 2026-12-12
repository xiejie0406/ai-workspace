<template>
  <div>
    <KfPageHeader
      eyebrow="系统配置"
      title="审批规则"
      description="维护 ERP MVP 的关键人工审批入口，覆盖低毛利报价、库存调整和商品关键资料变更。"
    >
      <el-button :icon="Refresh" @click="resetRules">重置</el-button>
      <el-button type="primary" :icon="Check" @click="saveActiveRule">保存规则</el-button>
    </KfPageHeader>

    <section class="rules-layout">
      <div class="rule-list">
        <article
          v-for="rule in rules"
          :key="rule.id"
          :class="{ active: activeRuleId === rule.id }"
          @click="activeRuleId = rule.id"
        >
          <div>
            <strong>{{ rule.name }}</strong>
            <span>{{ buildCondition(rule) }}</span>
          </div>
          <el-tag :type="rule.enabled ? 'success' : 'info'" effect="light">
            {{ rule.enabled ? '启用' : '停用' }}
          </el-tag>
        </article>
      </div>

      <section class="rule-editor">
        <div class="panel-heading">
          <div>
            <h2>{{ activeRule.name }}</h2>
            <p>{{ activeRule.description }}</p>
          </div>
          <el-switch
            v-model="activeRule.enabled"
            active-text="启用"
            inactive-text="停用"
            inline-prompt
          />
        </div>

        <el-form label-width="110px" class="rule-form">
          <el-form-item label="阈值">
            <div class="threshold-row">
              <el-input-number
                v-model="activeRule.threshold"
                :min="0"
                :max="getMaxThreshold(activeRule)"
                :step="1"
                controls-position="right"
              />
              <span>{{ activeRule.thresholdUnit }}</span>
            </div>
          </el-form-item>
          <el-form-item label="审批角色">
            <el-select
              v-model="activeRule.approverRoles"
              multiple
              collapse-tags
              collapse-tags-tooltip
              style="width: 100%"
            >
              <el-option v-for="role in approverRoleOptions" :key="role" :label="role" :value="role" />
            </el-select>
          </el-form-item>
          <el-form-item label="命中条件">
            <el-alert :title="buildCondition(activeRule)" type="warning" :closable="false" show-icon />
          </el-form-item>
        </el-form>

        <div class="preview-panel">
          <div class="preview-heading">
            <h3>命中预览</h3>
            <span>{{ activeRule.enabled ? '规则启用时生效' : '规则停用时仅保留配置' }}</span>
          </div>
          <div class="preview-list">
            <article v-for="sample in activeSamples" :key="sample.id">
              <div>
                <strong>{{ sample.title }}</strong>
                <span>{{ sample.description }}</span>
              </div>
              <el-tag :type="sample.hit && activeRule.enabled ? 'danger' : 'success'" effect="light">
                {{ sample.hit && activeRule.enabled ? '命中审批' : '可继续' }}
              </el-tag>
            </article>
          </div>
        </div>

        <div class="business-note">
          <strong>业务说明</strong>
          <span>{{ buildBusinessPreview(activeRule) }}</span>
        </div>
      </section>
    </section>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Check, Refresh } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import { erpApprovalRules } from '@/components/knowflow/mock/knowflow.js'

const clone = value => JSON.parse(JSON.stringify(value))

const rules = reactive(clone(erpApprovalRules))
const activeRuleId = ref(rules[0]?.id || 'lowGrossMargin')

const approverRoleOptions = ['管理员', '业务经理', '财务主管', '仓库主管', '主数据管理员']

const activeRule = computed(() => rules.find(item => item.id === activeRuleId.value) || rules[0])

const activeSamples = computed(() => {
  const rule = activeRule.value
  if (rule.id === 'lowGrossMargin') {
    return [
      { id: 'quote-a', title: '标准件批量报价', description: '毛利率 24%', hit: 24 < rule.threshold },
      { id: 'quote-b', title: '急单让利报价', description: '毛利率 12%', hit: 12 < rule.threshold },
      { id: 'quote-c', title: '新品试产报价', description: `毛利率 ${rule.threshold}%`, hit: rule.threshold < rule.threshold }
    ]
  }

  if (rule.id === 'inventoryAdjustment') {
    return [
      { id: 'inv-a', title: '盘点差异调整', description: `调整 32 ${rule.thresholdUnit}`, hit: 32 > rule.threshold },
      { id: 'inv-b', title: '批量报废调整', description: `调整 180 ${rule.thresholdUnit}`, hit: 180 > rule.threshold },
      { id: 'inv-c', title: '仓位合并修正', description: `调整 ${rule.threshold} ${rule.thresholdUnit}`, hit: rule.threshold > rule.threshold }
    ]
  }

  return [
    { id: 'product-a', title: '修改商品简称', description: '关键字段变更 0 项', hit: 0 >= rule.threshold },
    { id: 'product-b', title: '修改计量单位', description: '关键字段变更 1 项', hit: 1 >= rule.threshold },
    { id: 'product-c', title: '修改规格和成本', description: '关键字段变更 2 项', hit: 2 >= rule.threshold }
  ]
})

function buildCondition(rule) {
  const roles = rule.approverRoles.join('、') || '未配置审批角色'
  if (rule.id === 'lowGrossMargin') {
    return `报价毛利率 < ${rule.threshold}${rule.thresholdUnit} 时，提交给 ${roles} 审批。`
  }
  if (rule.id === 'inventoryAdjustment') {
    return `单次库存调整数量 > ${rule.threshold}${rule.thresholdUnit} 时，提交给 ${roles} 审批。`
  }
  return `商品关键字段变更 >= ${rule.threshold}${rule.thresholdUnit} 时，提交给 ${roles} 审批。`
}

function buildBusinessPreview(rule) {
  if (rule.id === 'lowGrossMargin') {
    return '命中后报价单保持待审批状态，审批通过前不能生成正式报价或销售订单草稿。'
  }
  if (rule.id === 'inventoryAdjustment') {
    return '命中后库存调整进入待审批队列，审批通过后才写入库存台账和库存流水。'
  }
  return '命中后商品资料变更进入待审批队列，审批通过后同步影响报价、BOM 和库存基础资料。'
}

function getMaxThreshold(rule) {
  return rule.id === 'lowGrossMargin' ? 80 : 9999
}

function saveActiveRule() {
  activeRule.value.updatedAt = '刚刚'
  ElMessage.success(`${activeRule.value.name} 已保存`)
}

function resetRules() {
  rules.splice(0, rules.length, ...clone(erpApprovalRules))
  activeRuleId.value = rules[0]?.id || 'lowGrossMargin'
  ElMessage.success('审批规则已恢复')
}
</script>

<style scoped>
.rules-layout {
  display: grid;
  grid-template-columns: 360px minmax(0, 1fr);
  gap: 14px;
}

.rule-list,
.rule-editor {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.rule-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px;
}

.rule-list article {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
}

.rule-list article.active {
  background: #ecfeff;
  border-color: #67e8f9;
}

.rule-list strong,
.rule-list span,
.preview-list strong,
.preview-list span {
  display: block;
}

.rule-list strong,
.preview-list strong,
.panel-heading h2,
.preview-heading h3,
.business-note strong {
  color: #172033;
}

.rule-list span,
.panel-heading p,
.preview-heading span,
.preview-list span,
.business-note span {
  color: #64748b;
  font-size: 13px;
}

.rule-list span {
  margin-top: 6px;
  line-height: 1.5;
}

.rule-editor {
  padding: 18px;
}

.panel-heading,
.preview-heading,
.preview-list article,
.business-note {
  display: flex;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
}

.panel-heading {
  margin-bottom: 20px;
}

.panel-heading h2,
.preview-heading h3 {
  margin: 0;
  font-size: 20px;
}

.panel-heading p {
  margin: 8px 0 0;
  line-height: 1.6;
}

.rule-form {
  max-width: 680px;
}

.threshold-row {
  display: flex;
  gap: 10px;
  align-items: center;
}

.threshold-row span {
  color: #64748b;
}

.preview-panel {
  margin-top: 18px;
  padding: 16px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.preview-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 12px;
}

.preview-list article {
  padding: 12px 14px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.preview-list span {
  margin-top: 5px;
}

.business-note {
  align-items: flex-start;
  justify-content: flex-start;
  margin-top: 14px;
  padding: 12px 14px;
  background: #fff7ed;
  border: 1px solid #fed7aa;
  border-radius: 8px;
}

.business-note strong {
  flex: 0 0 auto;
}

@media (max-width: 1060px) {
  .rules-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .panel-heading,
  .preview-heading,
  .preview-list article,
  .business-note {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
