<template>
  <div class="master-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 基础资料</span>
        <h1>供应商资料</h1>
        <p>维护采购与入库所需的供应商主体、供应品类、付款条件、交期等级和质量等级。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="resetRows">恢复示例数据</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增供应商</el-button>
      </div>
    </header>

    <KfListFilterBar @reset="resetFilters">
      <el-input
        v-model="query.keyword"
        clearable
        placeholder="供应商编码 / 名称 / 联系人"
      />
      <el-select v-model="query.category" clearable placeholder="供应品类">
        <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="query.deliveryLevel" clearable placeholder="交期等级">
        <el-option v-for="item in deliveryLevels" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="query.qualityLevel" clearable placeholder="质量等级">
        <el-option v-for="item in qualityLevels" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="query.status" clearable placeholder="状态">
        <el-option label="启用" value="active" />
        <el-option label="停用" value="disabled" />
      </el-select>
    </KfListFilterBar>

    <section class="table-card">
      <KfPaginatedTable :data="filteredRows" height="520" border size="small">
        <el-table-column prop="supplierCode" label="供应商编码" min-width="130" fixed show-overflow-tooltip />
        <el-table-column prop="supplierName" label="名称" min-width="190" show-overflow-tooltip>
          <template #default="{ row }">
            <button class="name-button" @click="openEdit(row)">{{ row.supplierName }}</button>
          </template>
        </el-table-column>
        <el-table-column label="供应品类" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.supplyCategories.join('、') }}</template>
        </el-table-column>
        <el-table-column prop="paymentTerms" label="付款条件" min-width="130" show-overflow-tooltip />
        <el-table-column prop="deliveryLevel" label="交期等级" width="110">
          <template #default="{ row }">
            <el-tag :type="levelTag(row.deliveryLevel)" effect="light">{{ row.deliveryLevel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="qualityLevel" label="质量等级" width="110">
          <template #default="{ row }">
            <el-tag :type="levelTag(row.qualityLevel)" effect="light">{{ row.qualityLevel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="contactName" label="联系人" width="110" />
        <el-table-column prop="contactPhone" label="联系电话" min-width="130" />
        <el-table-column prop="updatedAt" label="更新时间" min-width="150" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 'active' ? 'success' : 'info'" size="small">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button
              link
              :type="row.status === 'active' ? 'warning' : 'success'"
              @click="toggleStatus(row)"
            >
              {{ row.status === 'active' ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="620px">
      <el-form :model="form" label-width="104px" class="master-form">
        <div class="form-grid">
          <el-form-item label="供应商编码">
            <el-input v-model="form.supplierCode" placeholder="为空自动生成" />
          </el-form-item>
          <el-form-item label="供应商名称" required>
            <el-input v-model="form.supplierName" placeholder="请输入供应商名称" />
          </el-form-item>
          <el-form-item label="供应品类" required>
            <el-select v-model="form.supplyCategories" multiple collapse-tags collapse-tags-tooltip>
              <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
            </el-select>
          </el-form-item>
          <el-form-item label="付款条件">
            <el-select v-model="form.paymentTerms" allow-create filterable default-first-option>
              <el-option v-for="item in paymentTermsOptions" :key="item" :label="item" :value="item" />
            </el-select>
          </el-form-item>
          <el-form-item label="交期等级">
            <el-select v-model="form.deliveryLevel">
              <el-option v-for="item in deliveryLevels" :key="item" :label="item" :value="item" />
            </el-select>
          </el-form-item>
          <el-form-item label="质量等级">
            <el-select v-model="form.qualityLevel">
              <el-option v-for="item in qualityLevels" :key="item" :label="item" :value="item" />
            </el-select>
          </el-form-item>
          <el-form-item label="联系人">
            <el-input v-model="form.contactName" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input v-model="form.contactPhone" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status">
              <el-option label="启用" value="active" />
              <el-option label="停用" value="disabled" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="备注">
          <el-input v-model="form.note" type="textarea" :rows="3" placeholder="记录准入、供货范围或风险说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRow">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'

const seedRows = [
  {
    id: 1,
    supplierCode: 'SUP-0001',
    supplierName: '华南精密五金有限公司',
    supplyCategories: ['五金件', '机加工件'],
    paymentTerms: '月结 30 天',
    deliveryLevel: 'A',
    qualityLevel: 'A',
    contactName: '林经理',
    contactPhone: '138-0000-6101',
    status: 'active',
    updatedAt: '2026-05-01 10:30',
    note: '常用结构件供应商，交付稳定。'
  },
  {
    id: 2,
    supplierCode: 'SUP-0002',
    supplierName: '东莞电子材料供应链',
    supplyCategories: ['电子料', '包材'],
    paymentTerms: '预付 30%',
    deliveryLevel: 'B',
    qualityLevel: 'A',
    contactName: '周主管',
    contactPhone: '137-0000-6202',
    status: 'active',
    updatedAt: '2026-04-29 15:12',
    note: '电子料需关注批次一致性。'
  },
  {
    id: 3,
    supplierCode: 'SUP-0003',
    supplierName: '苏州塑胶模具厂',
    supplyCategories: ['塑胶件', '模具'],
    paymentTerms: '月结 45 天',
    deliveryLevel: 'C',
    qualityLevel: 'B',
    contactName: '陈工',
    contactPhone: '136-0000-6303',
    status: 'disabled',
    updatedAt: '2026-04-18 09:40',
    note: '近期交期波动，暂停新采购。'
  }
]

const categoryOptions = ['五金件', '机加工件', '电子料', '塑胶件', '包材', '模具', '表面处理', '辅料']
const paymentTermsOptions = ['月结 30 天', '月结 45 天', '预付 30%', '货到付款', '票到 15 天']
const deliveryLevels = ['A', 'B', 'C']
const qualityLevels = ['A', 'B', 'C']

const rows = ref(clone(seedRows))
const dialogVisible = ref(false)
const dialogMode = ref('create')
const editingId = ref(null)
const query = reactive({
  keyword: '',
  category: '',
  deliveryLevel: '',
  qualityLevel: '',
  status: ''
})
const form = reactive(defaultForm())

const activeCount = computed(() => rows.value.filter(row => row.status === 'active').length)
const qualityACount = computed(() => rows.value.filter(row => row.qualityLevel === 'A').length)
const fastDeliveryCount = computed(() => rows.value.filter(row => row.deliveryLevel === 'A').length)
const dialogTitle = computed(() => `${dialogMode.value === 'create' ? '新增' : '编辑'}供应商`)
const filteredRows = computed(() => {
  const keyword = query.keyword.trim().toLowerCase()
  return rows.value.filter(row => {
    const text = [row.supplierCode, row.supplierName, row.contactName, row.contactPhone].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!query.category || row.supplyCategories.includes(query.category)) &&
      (!query.deliveryLevel || row.deliveryLevel === query.deliveryLevel) &&
      (!query.qualityLevel || row.qualityLevel === query.qualityLevel) &&
      (!query.status || row.status === query.status)
  })
})

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function defaultForm() {
  return {
    supplierCode: '',
    supplierName: '',
    supplyCategories: [],
    paymentTerms: '月结 30 天',
    deliveryLevel: 'B',
    qualityLevel: 'B',
    contactName: '',
    contactPhone: '',
    status: 'active',
    note: ''
  }
}

function openCreate() {
  dialogMode.value = 'create'
  editingId.value = null
  Object.assign(form, defaultForm())
  dialogVisible.value = true
}

function openEdit(row) {
  dialogMode.value = 'edit'
  editingId.value = row.id
  Object.assign(form, clone(row))
  dialogVisible.value = true
}

function saveRow() {
  if (!form.supplierName.trim()) {
    ElMessage.warning('供应商名称不能为空')
    return
  }
  if (!form.supplyCategories.length) {
    ElMessage.warning('请至少选择一个供应品类')
    return
  }

  const payload = {
    ...clone(form),
    supplierCode: form.supplierCode.trim() || nextCode(),
    updatedAt: currentTime()
  }

  if (dialogMode.value === 'create') {
    rows.value = [{ ...payload, id: nextId() }, ...rows.value]
    ElMessage.success('供应商已新增')
  } else {
    rows.value = rows.value.map(row => row.id === editingId.value ? { ...row, ...payload } : row)
    ElMessage.success('供应商已保存')
  }
  dialogVisible.value = false
}

async function toggleStatus(row) {
  const nextStatus = row.status === 'active' ? 'disabled' : 'active'
  const action = nextStatus === 'active' ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(`确认${action}供应商 ${row.supplierName}？`, `${action}供应商`, { type: 'warning' })
    rows.value = rows.value.map(item => item.id === row.id ? { ...item, status: nextStatus, updatedAt: currentTime() } : item)
    ElMessage.success(`供应商已${action}`)
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(`${action}失败`)
    }
  }
}

function resetFilters() {
  query.keyword = ''
  query.category = ''
  query.deliveryLevel = ''
  query.qualityLevel = ''
  query.status = ''
}

function resetRows() {
  rows.value = clone(seedRows)
  resetFilters()
  ElMessage.success('示例数据已恢复')
}

function nextId() {
  return Math.max(0, ...rows.value.map(row => row.id)) + 1
}

function nextCode() {
  const next = Math.max(0, ...rows.value.map(row => Number(String(row.supplierCode).replace(/\D/g, '')) || 0)) + 1
  return `SUP-${String(next).padStart(4, '0')}`
}

function currentTime() {
  const date = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function statusText(status) {
  return status === 'active' ? '启用' : '停用'
}

function levelTag(level) {
  if (level === 'A') return 'success'
  if (level === 'B') return 'warning'
  return 'info'
}
</script>

<style scoped>
.master-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  justify-content: space-between;
}

.eyebrow {
  color: #0f766e;
  font-size: 12px;
  font-weight: 800;
}

.page-header h1 {
  margin: 4px 0 6px;
  color: #0f172a;
  font-size: 28px;
}

.page-header p {
  max-width: 760px;
  color: #64748b;
  line-height: 1.6;
}

.header-actions {
  display: flex;
  flex-shrink: 0;
  gap: 10px;
}

.metric-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.metric-card,
.filter-bar,
.table-card {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.metric-card {
  padding: 14px;
}

.metric-card span {
  display: block;
  color: #64748b;
  font-size: 13px;
}

.metric-card strong {
  display: block;
  margin-top: 6px;
  color: #0f172a;
  font-size: 24px;
}

.filter-bar {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 150px 130px 130px 120px auto;
  gap: 10px;
  padding: 14px;
}

.table-card {
  padding: 14px;
}

.name-button {
  padding: 0;
  color: #2563eb;
  font-weight: 700;
  background: transparent;
  border: 0;
  cursor: pointer;
}

.master-form :deep(.el-select),
.master-form :deep(.el-input-number) {
  width: 100%;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 12px;
}

@media (max-width: 1100px) {
  .page-header {
    flex-direction: column;
  }

  .header-actions {
    flex-wrap: wrap;
  }

  .metric-row,
  .filter-bar,
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
