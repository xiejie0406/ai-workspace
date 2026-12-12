<template>
  <div class="master-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 基础资料</span>
        <h1>仓库与库位</h1>
        <p>维护库存单据可引用的仓库、库区和库位，明确容量、质检区、冻结区和启停状态。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="resetRows">恢复示例数据</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增库位</el-button>
      </div>
    </header>

    <KfListFilterBar @reset="resetFilters">
      <el-input
        v-model="query.keyword"
        clearable
        placeholder="仓库编码 / 仓库名称 / 库区 / 库位"
      />
      <el-select v-model="query.warehouseName" clearable placeholder="仓库">
        <el-option v-for="item in warehouseOptions" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="query.area" clearable placeholder="库区">
        <el-option v-for="item in areaOptions" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="query.zoneType" clearable placeholder="区域属性">
        <el-option label="质检区" value="qc" />
        <el-option label="冻结区" value="frozen" />
        <el-option label="普通区" value="normal" />
      </el-select>
      <el-select v-model="query.status" clearable placeholder="状态">
        <el-option label="启用" value="active" />
        <el-option label="停用" value="disabled" />
      </el-select>
    </KfListFilterBar>

    <section class="table-card">
      <KfPaginatedTable :data="filteredRows" height="520" border size="small">
        <el-table-column prop="warehouseCode" label="仓库编码" min-width="120" fixed show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="仓库名称" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <button class="name-button" @click="openEdit(row)">{{ row.warehouseName }}</button>
          </template>
        </el-table-column>
        <el-table-column prop="area" label="库区" min-width="110" show-overflow-tooltip />
        <el-table-column prop="locationCode" label="库位" min-width="120" show-overflow-tooltip />
        <el-table-column prop="capacity" label="容量" width="110" />
        <el-table-column label="质检区" width="90">
          <template #default="{ row }">
            <el-tag :type="row.qcArea ? 'warning' : 'info'" size="small">{{ row.qcArea ? '是' : '否' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="冻结区" width="90">
          <template #default="{ row }">
            <el-tag :type="row.frozenArea ? 'danger' : 'info'" size="small">{{ row.frozenArea ? '是' : '否' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="manager" label="负责人" width="110" />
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
          <el-form-item label="仓库编码">
            <el-input v-model="form.warehouseCode" placeholder="为空自动生成" />
          </el-form-item>
          <el-form-item label="仓库名称" required>
            <el-input v-model="form.warehouseName" placeholder="请输入仓库名称" />
          </el-form-item>
          <el-form-item label="库区" required>
            <el-input v-model="form.area" placeholder="例如：A 区" />
          </el-form-item>
          <el-form-item label="库位" required>
            <el-input v-model="form.locationCode" placeholder="例如：A-01-01" />
          </el-form-item>
          <el-form-item label="容量">
            <el-input-number v-model="form.capacity" :min="0" :controls="false" />
          </el-form-item>
          <el-form-item label="负责人">
            <el-input v-model="form.manager" />
          </el-form-item>
          <el-form-item label="质检区">
            <el-switch v-model="form.qcArea" active-text="是" inactive-text="否" />
          </el-form-item>
          <el-form-item label="冻结区">
            <el-switch v-model="form.frozenArea" active-text="是" inactive-text="否" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status">
              <el-option label="启用" value="active" />
              <el-option label="停用" value="disabled" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="备注">
          <el-input v-model="form.note" type="textarea" :rows="3" placeholder="记录库位用途、容量口径或管理要求" />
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
    warehouseCode: 'WH-01',
    warehouseName: '华南成品仓',
    area: 'A 区',
    locationCode: 'A-01-01',
    capacity: 1200,
    qcArea: false,
    frozenArea: false,
    manager: '王仓管',
    status: 'active',
    updatedAt: '2026-05-01 09:20',
    note: '成品常规发货库位。'
  },
  {
    id: 2,
    warehouseCode: 'WH-01',
    warehouseName: '华南成品仓',
    area: 'QC 区',
    locationCode: 'QC-01',
    capacity: 300,
    qcArea: true,
    frozenArea: false,
    manager: '王仓管',
    status: 'active',
    updatedAt: '2026-04-30 16:35',
    note: '成品待检暂存。'
  },
  {
    id: 3,
    warehouseCode: 'WH-02',
    warehouseName: '原材料仓',
    area: 'B 区',
    locationCode: 'B-02-03',
    capacity: 900,
    qcArea: false,
    frozenArea: false,
    manager: '李主管',
    status: 'active',
    updatedAt: '2026-04-27 13:15',
    note: '电子料与辅料分层摆放。'
  },
  {
    id: 4,
    warehouseCode: 'WH-03',
    warehouseName: '异常品仓',
    area: '冻结区',
    locationCode: 'FZ-01',
    capacity: 180,
    qcArea: false,
    frozenArea: true,
    manager: '赵质检',
    status: 'disabled',
    updatedAt: '2026-04-18 11:02',
    note: '异常隔离库位，出入库需审批。'
  }
]

const rows = ref(clone(seedRows))
const dialogVisible = ref(false)
const dialogMode = ref('create')
const editingId = ref(null)
const query = reactive({
  keyword: '',
  warehouseName: '',
  area: '',
  zoneType: '',
  status: ''
})
const form = reactive(defaultForm())

const warehouseOptions = computed(() => unique(rows.value.map(row => row.warehouseName)))
const areaOptions = computed(() => unique(rows.value.map(row => row.area)))
const warehouseCount = computed(() => unique(rows.value.map(row => row.warehouseCode)).length)
const totalCapacity = computed(() => rows.value.reduce((sum, row) => sum + Number(row.capacity || 0), 0))
const activeCount = computed(() => rows.value.filter(row => row.status === 'active').length)
const dialogTitle = computed(() => `${dialogMode.value === 'create' ? '新增' : '编辑'}仓库库位`)
const filteredRows = computed(() => {
  const keyword = query.keyword.trim().toLowerCase()
  return rows.value.filter(row => {
    const text = [row.warehouseCode, row.warehouseName, row.area, row.locationCode, row.manager].join(' ').toLowerCase()
    return (!keyword || text.includes(keyword)) &&
      (!query.warehouseName || row.warehouseName === query.warehouseName) &&
      (!query.area || row.area === query.area) &&
      (!query.zoneType || matchesZoneType(row, query.zoneType)) &&
      (!query.status || row.status === query.status)
  })
})

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function unique(values) {
  return [...new Set(values.filter(Boolean))]
}

function defaultForm() {
  return {
    warehouseCode: '',
    warehouseName: '',
    area: '',
    locationCode: '',
    capacity: 0,
    qcArea: false,
    frozenArea: false,
    manager: '',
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
  if (!form.warehouseName.trim()) {
    ElMessage.warning('仓库名称不能为空')
    return
  }
  if (!form.area.trim() || !form.locationCode.trim()) {
    ElMessage.warning('库区和库位不能为空')
    return
  }

  const payload = {
    ...clone(form),
    warehouseCode: form.warehouseCode.trim() || nextWarehouseCode(),
    updatedAt: currentTime()
  }

  if (dialogMode.value === 'create') {
    rows.value = [{ ...payload, id: nextId() }, ...rows.value]
    ElMessage.success('库位已新增')
  } else {
    rows.value = rows.value.map(row => row.id === editingId.value ? { ...row, ...payload } : row)
    ElMessage.success('库位已保存')
  }
  dialogVisible.value = false
}

async function toggleStatus(row) {
  const nextStatus = row.status === 'active' ? 'disabled' : 'active'
  const action = nextStatus === 'active' ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(`确认${action}库位 ${row.locationCode}？`, `${action}库位`, { type: 'warning' })
    rows.value = rows.value.map(item => item.id === row.id ? { ...item, status: nextStatus, updatedAt: currentTime() } : item)
    ElMessage.success(`库位已${action}`)
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(`${action}失败`)
    }
  }
}

function resetFilters() {
  query.keyword = ''
  query.warehouseName = ''
  query.area = ''
  query.zoneType = ''
  query.status = ''
}

function resetRows() {
  rows.value = clone(seedRows)
  resetFilters()
  ElMessage.success('示例数据已恢复')
}

function matchesZoneType(row, zoneType) {
  if (zoneType === 'qc') return row.qcArea
  if (zoneType === 'frozen') return row.frozenArea
  return !row.qcArea && !row.frozenArea
}

function nextId() {
  return Math.max(0, ...rows.value.map(row => row.id)) + 1
}

function nextWarehouseCode() {
  const next = Math.max(0, ...rows.value.map(row => Number(String(row.warehouseCode).replace(/\D/g, '')) || 0)) + 1
  return `WH-${String(next).padStart(2, '0')}`
}

function currentTime() {
  const date = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function statusText(status) {
  return status === 'active' ? '启用' : '停用'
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
