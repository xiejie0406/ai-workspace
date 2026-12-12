<template>
  <div>
    <KfPageHeader
      eyebrow="系统配置"
      title="编码规则"
      description="统一维护 ERP 单据编号规则，确保报价、订单、采购、库存和质量单据具备可追溯的编码口径。"
    >
      <el-button :icon="Refresh" @click="resetRules">重置</el-button>
      <el-button type="primary" :icon="Plus" @click="openEditor()">新增规则</el-button>
    </KfPageHeader>

    <section class="rule-panel">
      <KfListFilterBar @reset="resetFilters">
        <el-input v-model="keyword" placeholder="搜索单据类型或编码前缀" :prefix-icon="Search" clearable />
        <el-select v-model="statusFilter" placeholder="状态">
          <el-option label="全部状态" value="all" />
          <el-option label="启用" value="enabled" />
          <el-option label="停用" value="disabled" />
        </el-select>
      </KfListFilterBar>

      <KfPaginatedTable :data="filteredRules" size="large" empty-text="暂无编码规则">
        <el-table-column prop="documentType" label="单据类型" min-width="170" fixed />
        <el-table-column prop="prefix" label="编码前缀" width="130" />
        <el-table-column prop="dateFormat" label="日期格式" width="140" />
        <el-table-column prop="serialDigits" label="流水位数" width="110" />
        <el-table-column prop="currentSerial" label="当前流水号" width="120" />
        <el-table-column label="编码预览" min-width="190">
          <template #default="{ row }">
            <code>{{ buildPreview(row) }}</code>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.status === 'enabled' ? 'success' : 'info'" effect="light">
              {{ row.status === 'enabled' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEditor(row)">编辑</el-button>
            <el-button link :type="row.status === 'enabled' ? 'warning' : 'success'" @click="toggleStatus(row)">
              {{ row.status === 'enabled' ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>

      <div class="business-note">
        <strong>编码原则</strong>
        <span>规则停用后不影响历史单据编号；新建单据只读取启用规则，并按当前流水号递增。</span>
      </div>
    </section>

    <el-dialog v-model="editorVisible" :title="editingRule ? '编辑编码规则' : '新增编码规则'" width="520px">
      <el-form label-width="104px">
        <el-form-item label="单据类型">
          <el-input v-model.trim="form.documentType" placeholder="例如 销售订单" />
        </el-form-item>
        <el-form-item label="编码前缀">
          <el-input v-model.trim="form.prefix" placeholder="例如 SO" />
        </el-form-item>
        <el-form-item label="日期格式">
          <el-select v-model="form.dateFormat" style="width: 100%">
            <el-option label="yyyyMMdd" value="yyyyMMdd" />
            <el-option label="yyyyMM" value="yyyyMM" />
            <el-option label="yyyy" value="yyyy" />
            <el-option label="无日期" value="none" />
          </el-select>
        </el-form-item>
        <el-form-item label="流水位数">
          <el-input-number v-model="form.serialDigits" :min="3" :max="8" controls-position="right" />
        </el-form-item>
        <el-form-item label="当前流水号">
          <el-input-number v-model="form.currentSerial" :min="0" :max="99999999" controls-position="right" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio-button label="enabled">启用</el-radio-button>
            <el-radio-button label="disabled">停用</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="预览">
          <code>{{ buildPreview(form) }}</code>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editorVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRule">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'

const initialRules = [
  { id: 1, documentType: 'RFQ 询价', prefix: 'RFQ', dateFormat: 'yyyyMMdd', serialDigits: 4, currentSerial: 126, status: 'enabled' },
  { id: 2, documentType: '报价单', prefix: 'QT', dateFormat: 'yyyyMMdd', serialDigits: 4, currentSerial: 284, status: 'enabled' },
  { id: 3, documentType: '销售订单', prefix: 'SO', dateFormat: 'yyyyMM', serialDigits: 5, currentSerial: 93, status: 'enabled' },
  { id: 4, documentType: '采购订单', prefix: 'PO', dateFormat: 'yyyyMM', serialDigits: 5, currentSerial: 47, status: 'enabled' },
  { id: 5, documentType: '库存调整单', prefix: 'IA', dateFormat: 'yyyyMMdd', serialDigits: 4, currentSerial: 18, status: 'enabled' },
  { id: 6, documentType: '质量异常单', prefix: 'QN', dateFormat: 'yyyyMMdd', serialDigits: 4, currentSerial: 9, status: 'disabled' }
]

const clone = value => JSON.parse(JSON.stringify(value))

const rules = reactive(clone(initialRules))
const keyword = ref('')
const statusFilter = ref('all')
const editorVisible = ref(false)
const editingRule = ref(null)

const form = reactive({
  documentType: '',
  prefix: '',
  dateFormat: 'yyyyMMdd',
  serialDigits: 4,
  currentSerial: 0,
  status: 'enabled'
})

const filteredRules = computed(() => {
  const text = keyword.value.trim().toLowerCase()
  return rules
    .filter(item => statusFilter.value === 'all' || item.status === statusFilter.value)
    .filter(item => !text || `${item.documentType}${item.prefix}`.toLowerCase().includes(text))
})

function resetFilters() {
  keyword.value = ''
  statusFilter.value = 'all'
}

const summaryCards = computed(() => {
  const enabledCount = rules.filter(item => item.status === 'enabled').length
  const disabledCount = rules.length - enabledCount
  const maxSerialRule = [...rules].sort((a, b) => b.currentSerial - a.currentSerial)[0]

  return [
    { label: '规则总数', value: rules.length, note: '覆盖主要 ERP 单据' },
    { label: '启用规则', value: enabledCount, note: '新建单据可使用' },
    { label: '停用规则', value: disabledCount, note: '仅保留历史口径' },
    { label: '最高流水', value: maxSerialRule?.currentSerial || 0, note: maxSerialRule?.documentType || '暂无规则' }
  ]
})

function getDateSegment(format) {
  if (format === 'yyyyMMdd') return '20260504'
  if (format === 'yyyyMM') return '202605'
  if (format === 'yyyy') return '2026'
  return ''
}

function buildPreview(rule) {
  const nextSerial = String((rule.currentSerial || 0) + 1).padStart(rule.serialDigits || 4, '0')
  const dateSegment = getDateSegment(rule.dateFormat)
  return [rule.prefix || 'DOC', dateSegment, nextSerial].filter(Boolean).join('-')
}

function openEditor(row) {
  editingRule.value = row || null
  form.documentType = row?.documentType || ''
  form.prefix = row?.prefix || ''
  form.dateFormat = row?.dateFormat || 'yyyyMMdd'
  form.serialDigits = row?.serialDigits || 4
  form.currentSerial = row?.currentSerial || 0
  form.status = row?.status || 'enabled'
  editorVisible.value = true
}

function saveRule() {
  if (!form.documentType || !form.prefix) {
    ElMessage.warning('请填写单据类型和编码前缀')
    return
  }

  if (editingRule.value) {
    Object.assign(editingRule.value, { ...form, prefix: form.prefix.toUpperCase() })
  } else {
    rules.unshift({
      id: Date.now(),
      ...clone(form),
      prefix: form.prefix.toUpperCase()
    })
  }

  editorVisible.value = false
  ElMessage.success('编码规则已保存')
}

function toggleStatus(row) {
  row.status = row.status === 'enabled' ? 'disabled' : 'enabled'
  ElMessage.success(`${row.documentType} 已${row.status === 'enabled' ? '启用' : '停用'}`)
}

function resetRules() {
  rules.splice(0, rules.length, ...clone(initialRules))
  ElMessage.success('编码规则已恢复')
}
</script>

<style scoped>
.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 14px;
}

.summary-grid article,
.rule-panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.summary-grid article {
  padding: 14px 16px;
}

.summary-grid span,
.summary-grid small,
.business-note span {
  color: #64748b;
  font-size: 13px;
}

.summary-grid strong {
  display: block;
  margin: 6px 0 4px;
  color: #172033;
  font-size: 24px;
}

.rule-panel {
  padding: 16px;
}

.panel-toolbar {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 180px;
  gap: 12px;
  margin-bottom: 14px;
}

code {
  display: inline-flex;
  padding: 4px 8px;
  color: #0f766e;
  font-family: Consolas, Monaco, monospace;
  background: #ecfeff;
  border: 1px solid #ccfbf1;
  border-radius: 6px;
}

.business-note {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-top: 14px;
  padding: 12px 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.business-note strong {
  color: #172033;
}

@media (max-width: 980px) {
  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 680px) {
  .summary-grid,
  .panel-toolbar {
    grid-template-columns: 1fr;
  }

  .business-note {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
