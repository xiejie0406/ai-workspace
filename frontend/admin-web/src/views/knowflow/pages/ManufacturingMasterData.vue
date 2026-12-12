<template>
  <div class="manufacturing-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 生产资料</span>
        <h1>生产资料</h1>
        <p>BOM、工艺路线、资源设备和设备日历统一维护，订单池齐套检查会读取这里的有效资料。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Calendar" @click="router.push('/knowflow/erp/planning')">订单池</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="loadOverview">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增{{ tabLabel }}</el-button>
      </div>
    </header>

    <section class="workspace-card">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索编码、商品、车间、设备" clearable />
        <el-select v-if="activeTab === 'bom'" v-model="bomStatus" placeholder="BOM 状态" clearable>
          <el-option label="有效" value="有效" />
          <el-option label="草稿" value="草稿" />
          <el-option label="需补齐" value="需补齐" />
        </el-select>
      </div>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="BOM" name="bom">
          <KfPaginatedTable :data="filteredBoms" size="small" border>
            <el-table-column type="expand">
              <template #default="{ row }">
                <el-table :data="row.items || []" size="small" border>
                  <el-table-column prop="materialCode" label="子件编码" min-width="130" />
                  <el-table-column prop="materialName" label="子件名称" min-width="150" />
                  <el-table-column prop="unit" label="单位" width="80" />
                  <el-table-column prop="qtyPer" label="单位用量" width="100" />
                  <el-table-column prop="lossRate" label="损耗率" width="100" />
                  <el-table-column prop="availableQty" label="可用量" width="100" />
                  <el-table-column prop="status" label="状态" width="100" />
                </el-table>
              </template>
            </el-table-column>
            <el-table-column prop="id" label="BOM 编码" min-width="170" />
            <el-table-column prop="productCode" label="成品编码" min-width="130" />
            <el-table-column prop="productName" label="成品名称" min-width="150" show-overflow-tooltip />
            <el-table-column prop="version" label="版本" width="100" />
            <el-table-column prop="materialCount" label="子件数" width="80" />
            <el-table-column prop="keyMaterials" label="关键物料" min-width="220" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="90">
              <template #default="{ row }"><el-tag :type="tagType(row.status)">{{ row.status }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="risk" label="齐套影响" min-width="190" show-overflow-tooltip />
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :icon="Edit" @click="openEdit('bom', row)">编辑</el-button>
                <el-button link type="success" :icon="Check" @click="publishBom(row)">发布</el-button>
              </template>
            </el-table-column>
          </KfPaginatedTable>
        </el-tab-pane>

        <el-tab-pane label="工艺路线" name="routing">
          <el-table :data="filteredRoutings" size="small" border>
            <el-table-column type="expand">
              <template #default="{ row }">
                <el-table :data="row.operations || []" size="small" border>
                  <el-table-column prop="no" label="序号" width="80" />
                  <el-table-column prop="name" label="工序" min-width="120" />
                  <el-table-column prop="workCenter" label="工作中心" min-width="180" />
                  <el-table-column prop="equipment" label="设备" min-width="160" />
                  <el-table-column prop="hours" label="工时" width="100" />
                  <el-table-column prop="changeover" label="换线" width="100" />
                  <el-table-column prop="quality" label="质检" width="120" />
                </el-table>
              </template>
            </el-table-column>
            <el-table-column prop="id" label="工艺编码" min-width="170" />
            <el-table-column prop="productCode" label="商品编码" min-width="130" />
            <el-table-column prop="productName" label="商品名称" min-width="150" />
            <el-table-column prop="version" label="版本" width="110" />
            <el-table-column prop="totalHours" label="总工时" width="120" />
            <el-table-column prop="status" label="状态" width="90">
              <template #default="{ row }"><el-tag :type="tagType(row.status)">{{ row.status }}</el-tag></template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }"><el-button link type="primary" :icon="Edit" @click="openEdit('routing', row)">编辑</el-button></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="资源 / 设备" name="resources">
          <el-table :data="filteredResources" size="small" border>
            <el-table-column prop="id" label="资源编码" min-width="150" />
            <el-table-column prop="workshop" label="车间" min-width="130" />
            <el-table-column prop="name" label="资源名称" min-width="160" show-overflow-tooltip />
            <el-table-column prop="equipmentCount" label="设备数" width="90" />
            <el-table-column prop="load" label="负荷" width="100" />
            <el-table-column prop="shift" label="班次" min-width="130" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="90">
              <template #default="{ row }"><el-tag :type="tagType(row.status)">{{ row.status }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="note" label="备注" min-width="220" show-overflow-tooltip />
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }"><el-button link type="primary" :icon="Edit" @click="openEdit('resources', row)">编辑</el-button></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="设备日历" name="calendar">
          <el-table :data="filteredCalendars" size="small" border>
            <el-table-column prop="id" label="日历编码" min-width="150" />
            <el-table-column prop="name" label="设备/产线" min-width="150" />
            <el-table-column prop="status" label="状态" width="90">
              <template #default="{ row }"><el-tag :type="tagType(row.status)">{{ row.status }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="load" label="负荷" width="100" />
            <el-table-column prop="impact" label="排产影响" min-width="260" show-overflow-tooltip />
            <el-table-column label="窗口" min-width="260">
              <template #default="{ row }">
                <el-tag v-for="slot in row.slots || []" :key="`${slot.day}-${slot.text}`" class="slot-tag" effect="plain">
                  {{ slot.day }} {{ slot.text }} {{ slot.time }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }"><el-button link type="primary" :icon="Edit" @click="openEdit('calendar', row)">编辑</el-button></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </section>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="860px">
      <el-form :model="form" label-width="110px">
        <template v-if="formType === 'bom'">
          <div class="form-grid">
            <el-form-item label="BOM 编码"><el-input v-model="form.id" placeholder="为空自动生成" /></el-form-item>
            <el-form-item label="成品编码"><el-input v-model="form.productCode" /></el-form-item>
            <el-form-item label="成品名称"><el-input v-model="form.productName" /></el-form-item>
            <el-form-item label="版本"><el-input v-model="form.version" /></el-form-item>
            <el-form-item label="损耗率"><el-input v-model="form.lossRate" /></el-form-item>
            <el-form-item label="状态"><status-select v-model="form.status" /></el-form-item>
          </div>
          <el-form-item label="齐套影响"><el-input v-model="form.risk" /></el-form-item>
          <detail-head title="BOM 子件" @add="form.items.push(emptyBomItem())" />
          <el-table :data="form.items" size="small" border>
            <el-table-column label="子件编码"><template #default="{ row }"><el-input v-model="row.materialCode" /></template></el-table-column>
            <el-table-column label="子件名称"><template #default="{ row }"><el-input v-model="row.materialName" /></template></el-table-column>
            <el-table-column label="单位" width="90"><template #default="{ row }"><el-input v-model="row.unit" /></template></el-table-column>
            <el-table-column label="用量" width="120"><template #default="{ row }"><el-input-number v-model="row.qtyPer" :min="0" :controls="false" /></template></el-table-column>
            <el-table-column label="损耗" width="120"><template #default="{ row }"><el-input-number v-model="row.lossRate" :min="0" :step="0.01" :controls="false" /></template></el-table-column>
            <el-table-column label="可用量" width="120"><template #default="{ row }"><el-input-number v-model="row.availableQty" :min="0" :controls="false" /></template></el-table-column>
            <el-table-column label="状态" width="110"><template #default="{ row }"><el-input v-model="row.status" /></template></el-table-column>
            <el-table-column width="70"><template #default="{ $index }"><el-button link type="danger" @click="removeRow(form.items, $index)">移除</el-button></template></el-table-column>
          </el-table>
        </template>

        <template v-else-if="formType === 'routing'">
          <div class="form-grid">
            <el-form-item label="工艺编码"><el-input v-model="form.id" placeholder="为空自动生成" /></el-form-item>
            <el-form-item label="商品编码"><el-input v-model="form.productCode" /></el-form-item>
            <el-form-item label="商品名称"><el-input v-model="form.productName" /></el-form-item>
            <el-form-item label="版本"><el-input v-model="form.version" /></el-form-item>
            <el-form-item label="总工时"><el-input v-model="form.totalHours" /></el-form-item>
            <el-form-item label="状态"><status-select v-model="form.status" /></el-form-item>
          </div>
          <detail-head title="工序明细" @add="addOperation" />
          <el-table :data="form.operations" size="small" border>
            <el-table-column label="序号" width="80"><template #default="{ row }"><el-input v-model="row.no" /></template></el-table-column>
            <el-table-column label="工序"><template #default="{ row }"><el-input v-model="row.name" /></template></el-table-column>
            <el-table-column label="工作中心"><template #default="{ row }"><el-input v-model="row.workCenter" /></template></el-table-column>
            <el-table-column label="设备"><template #default="{ row }"><el-input v-model="row.equipment" /></template></el-table-column>
            <el-table-column label="工时" width="100"><template #default="{ row }"><el-input v-model="row.hours" /></template></el-table-column>
            <el-table-column width="70"><template #default="{ $index }"><el-button link type="danger" @click="removeRow(form.operations, $index)">移除</el-button></template></el-table-column>
          </el-table>
        </template>

        <template v-else-if="formType === 'resources'">
          <div class="form-grid">
            <el-form-item label="资源编码"><el-input v-model="form.id" placeholder="为空自动生成" /></el-form-item>
            <el-form-item label="车间"><el-input v-model="form.workshop" /></el-form-item>
            <el-form-item label="资源名称"><el-input v-model="form.name" /></el-form-item>
            <el-form-item label="设备数"><el-input-number v-model="form.equipmentCount" :min="0" :controls="false" /></el-form-item>
            <el-form-item label="负荷"><el-input v-model="form.load" /></el-form-item>
            <el-form-item label="班次"><el-input v-model="form.shift" /></el-form-item>
            <el-form-item label="状态"><resource-status-select v-model="form.status" /></el-form-item>
          </div>
          <el-form-item label="备注"><el-input v-model="form.note" type="textarea" :rows="3" /></el-form-item>
        </template>

        <template v-else>
          <div class="form-grid">
            <el-form-item label="日历编码"><el-input v-model="form.id" placeholder="为空自动生成" /></el-form-item>
            <el-form-item label="设备/产线"><el-input v-model="form.name" /></el-form-item>
            <el-form-item label="负荷"><el-input v-model="form.load" /></el-form-item>
            <el-form-item label="状态"><resource-status-select v-model="form.status" /></el-form-item>
          </div>
          <el-form-item label="排产影响"><el-input v-model="form.impact" type="textarea" :rows="2" /></el-form-item>
          <detail-head title="日历窗口" @add="form.slots.push(emptyCalendarSlot())" />
          <el-table :data="form.slots" size="small" border>
            <el-table-column label="日期" width="110"><template #default="{ row }"><el-input v-model="row.day" /></template></el-table-column>
            <el-table-column label="说明"><template #default="{ row }"><el-input v-model="row.text" /></template></el-table-column>
            <el-table-column label="时间"><template #default="{ row }"><el-input v-model="row.time" /></template></el-table-column>
            <el-table-column label="类型" width="130"><template #default="{ row }"><el-input v-model="row.type" /></template></el-table-column>
            <el-table-column width="70"><template #default="{ $index }"><el-button link type="danger" @click="removeRow(form.slots, $index)">移除</el-button></template></el-table-column>
          </el-table>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import { computed, defineComponent, h, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElButton, ElMessage, ElOption, ElSelect } from 'element-plus'
import { Calendar, Check, Edit, Plus, Refresh } from '@element-plus/icons-vue'
import {
  createManufacturingBom,
  createManufacturingCalendar,
  createManufacturingResource,
  createManufacturingRouting,
  getManufacturingOverview,
  publishManufacturingBom,
  updateManufacturingBom,
  updateManufacturingCalendar,
  updateManufacturingResource,
  updateManufacturingRouting
} from '@/api/knowflow/erpPlanning.js'

const router = useRouter()
const route = useRoute()
const activeTab = ref('bom')
const keyword = ref('')
const bomStatus = ref('')
const overview = ref({ boms: [], routings: [], resources: [], calendars: [] })
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const dialogMode = ref('create')
const formType = ref('bom')
const originalId = ref('')
const form = ref({})

const labels = { bom: 'BOM', routing: '工艺路线', resources: '资源设备', calendar: '设备日历' }
const tabLabel = computed(() => labels[activeTab.value])
const dialogTitle = computed(() => `${dialogMode.value === 'create' ? '新增' : '编辑'}${labels[formType.value]}`)
const rowsOf = key => computed(() => overview.value[key] || [])
const boms = rowsOf('boms')
const routings = rowsOf('routings')
const resources = rowsOf('resources')
const calendars = rowsOf('calendars')
const matchText = row => !keyword.value.trim() || JSON.stringify(row).includes(keyword.value.trim())
const filteredBoms = computed(() => boms.value.filter(row => matchText(row) && (!bomStatus.value || row.status === bomStatus.value)))
const filteredRoutings = computed(() => routings.value.filter(matchText))
const filteredResources = computed(() => resources.value.filter(matchText))
const filteredCalendars = computed(() => calendars.value.filter(matchText))

const StatusSelect = defineComponent({
  props: { modelValue: String },
  emits: ['update:modelValue'],
  setup(props, { emit }) {
    return () => h(ElSelect, { modelValue: props.modelValue, 'onUpdate:modelValue': value => emit('update:modelValue', value) }, () => [
      h(ElOption, { label: '有效', value: '有效' }),
      h(ElOption, { label: '草稿', value: '草稿' }),
      h(ElOption, { label: '需补齐', value: '需补齐' })
    ])
  }
})

const ResourceStatusSelect = defineComponent({
  props: { modelValue: String },
  emits: ['update:modelValue'],
  setup(props, { emit }) {
    return () => h(ElSelect, { modelValue: props.modelValue, 'onUpdate:modelValue': value => emit('update:modelValue', value) }, () => [
      h(ElOption, { label: '可用', value: '可用' }),
      h(ElOption, { label: '高负荷', value: '高负荷' }),
      h(ElOption, { label: '维护', value: '维护' }),
      h(ElOption, { label: '停机', value: '停机' })
    ])
  }
})

const DetailHead = defineComponent({
  props: { title: String },
  emits: ['add'],
  setup(props, { emit }) {
    return () => h('div', { class: 'detail-head' }, [
      h('strong', props.title),
      h(ElButton, { size: 'small', icon: Plus, onClick: () => emit('add') }, () => '添加')
    ])
  }
})

onMounted(() => {
  applyRouteQuery()
  loadOverview()
})

watch(
  () => route.query,
  () => applyRouteQuery()
)

async function loadOverview() {
  loading.value = true
  try {
    overview.value = await getManufacturingOverview()
  } catch (error) {
    ElMessage.warning('生产资料接口暂不可用')
  } finally {
    loading.value = false
  }
}

function tagType(status) {
  if (status === '有效' || status === '可用') return 'success'
  if (status === '需补齐' || status === '高负荷' || status === '维护') return 'warning'
  if (status === '停机' || status === '停用') return 'danger'
  return 'info'
}

function applyRouteQuery() {
  const tab = route.query.tab
  const productCode = route.query.productCode
  if (typeof tab === 'string' && ['bom', 'routing', 'resources', 'calendar'].includes(tab)) {
    activeTab.value = tab
  }
  if (typeof productCode === 'string' && productCode.trim()) {
    keyword.value = productCode.trim()
  }
}

function clone(value) {
  return JSON.parse(JSON.stringify(value || {}))
}

function openCreate() {
  formType.value = activeTab.value
  dialogMode.value = 'create'
  originalId.value = ''
  form.value = defaultForm(activeTab.value)
  dialogVisible.value = true
}

function openEdit(type, row) {
  formType.value = type
  dialogMode.value = 'edit'
  originalId.value = row.id
  form.value = clone(row)
  if (type === 'bom') form.value.items = form.value.items || []
  if (type === 'routing') form.value.operations = form.value.operations || []
  if (type === 'calendar') form.value.slots = form.value.slots || []
  dialogVisible.value = true
}

function defaultForm(type) {
  if (type === 'bom') return { id: '', productCode: '', productName: '', version: 'BOM-V1', lossRate: '0%', status: '草稿', risk: '', items: [emptyBomItem()] }
  if (type === 'routing') return { id: '', productCode: '', productName: '', version: '工艺 V1', status: '草稿', totalHours: '', operations: [emptyOperation()] }
  if (type === 'resources') return { id: '', workshop: '', name: '', status: '可用', equipmentCount: 1, load: '0%', shift: '默认班次', note: '' }
  return { id: '', name: '', status: '可用', load: '0%', impact: '', slots: [emptyCalendarSlot()] }
}

function emptyBomItem() {
  return { materialCode: '', materialName: '', unit: 'PCS', qtyPer: 1, lossRate: 0, availableQty: 0, requiredQty: 0, status: '待检查' }
}

function emptyOperation() {
  return { no: '010', name: '', workCenter: '', equipment: '', hours: '', changeover: '', quality: '' }
}

function emptyCalendarSlot() {
  return { day: '', text: '正常生产', time: '08:00-18:00', type: 'normal' }
}

function addOperation() {
  const nextNo = String((form.value.operations.length + 1) * 10).padStart(3, '0')
  form.value.operations.push({ ...emptyOperation(), no: nextNo })
}

function removeRow(rows, index) {
  rows.splice(index, 1)
}

async function saveForm() {
  saving.value = true
  try {
    const payload = clone(form.value)
    if (formType.value === 'bom') {
      payload.materialCount = payload.items?.length || 0
      dialogMode.value === 'create' ? await createManufacturingBom(payload) : await updateManufacturingBom(originalId.value, payload)
    } else if (formType.value === 'routing') {
      dialogMode.value === 'create' ? await createManufacturingRouting(payload) : await updateManufacturingRouting(originalId.value, payload)
    } else if (formType.value === 'resources') {
      dialogMode.value === 'create' ? await createManufacturingResource(payload) : await updateManufacturingResource(originalId.value, payload)
    } else {
      dialogMode.value === 'create' ? await createManufacturingCalendar(payload) : await updateManufacturingCalendar(originalId.value, payload)
    }
    ElMessage.success('生产资料已保存')
    dialogVisible.value = false
    await loadOverview()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function publishBom(row) {
  try {
    await publishManufacturingBom(row.id)
    ElMessage.success('BOM 已发布为有效版本')
    await loadOverview()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '发布失败')
  }
}
</script>

<style scoped>
.manufacturing-page {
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

.header-actions,
.toolbar,
.detail-head {
  display: flex;
  gap: 10px;
  align-items: center;
}

.header-actions {
  flex-shrink: 0;
}

.workspace-card {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.workspace-card {
  padding: 14px;
}

.toolbar {
  margin-bottom: 12px;
}

.toolbar .el-input {
  max-width: 320px;
}

.toolbar .el-select {
  width: 150px;
}

.slot-tag {
  margin: 2px 4px 2px 0;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 12px;
}

.detail-head {
  justify-content: space-between;
  margin: 8px 0 10px;
}

@media (max-width: 1100px) {
  .form-grid {
    grid-template-columns: 1fr;
  }

  .page-header {
    flex-direction: column;
  }
}
</style>
