<template>
  <div>
    <KfPageHeader
      eyebrow="系统配置"
      title="数据导入模板"
      description="集中维护 ERP 主数据和业务单据的导入模板，降低商品、客户、供应商和库存初始化的录入成本。"
    >
      <el-button :icon="Refresh" @click="resetTemplates">重置</el-button>
      <el-button type="primary" :icon="Plus" @click="openEditor()">新增模板</el-button>
    </KfPageHeader>

    <section class="template-shell">
      <aside class="template-summary">
        <article v-for="item in summaryCards" :key="item.label">
          <span>{{ item.label }}</span>
          <strong>{{ item.value }}</strong>
          <small>{{ item.note }}</small>
        </article>
      </aside>

      <section class="template-panel">
        <div class="panel-toolbar">
          <el-input v-model="keyword" placeholder="搜索模板类型、模块或任务" :prefix-icon="Search" clearable />
          <el-select v-model="moduleFilter" placeholder="适用模块">
            <el-option label="全部模块" value="all" />
            <el-option v-for="item in moduleOptions" :key="item" :label="item" :value="item" />
          </el-select>
          <el-select v-model="statusFilter" placeholder="启用状态">
            <el-option label="全部状态" value="all" />
            <el-option label="启用" value="enabled" />
            <el-option label="停用" value="disabled" />
          </el-select>
        </div>

        <KfPaginatedTable :data="filteredTemplates" size="large" empty-text="暂无导入模板">
          <el-table-column prop="templateType" label="模板类型" min-width="160" fixed />
          <el-table-column prop="module" label="适用模块" width="130" />
          <el-table-column label="必填字段" min-width="260">
            <template #default="{ row }">
              <div class="field-tags">
                <el-tag v-for="field in row.requiredFields" :key="field" size="small" effect="light">{{ field }}</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="sampleFile" label="示例文件" min-width="190" />
          <el-table-column prop="lastTask" label="最近导入任务" min-width="190" />
          <el-table-column label="启用状态" width="120">
            <template #default="{ row }">
              <el-switch
                v-model="row.status"
                active-value="enabled"
                inactive-value="disabled"
                inline-prompt
                active-text="启用"
                inactive-text="停用"
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditor(row)">编辑</el-button>
              <el-button link @click="copyTemplate(row)">复制模板</el-button>
            </template>
          </el-table-column>
        </KfPaginatedTable>

        <div class="business-note">
          <strong>导入校验</strong>
          <span>模板启用后可被导入任务选择；必填字段用于前端预检和任务提交前校验。</span>
        </div>
      </section>
    </section>

    <el-dialog v-model="editorVisible" :title="editingTemplate ? '编辑导入模板' : '新增导入模板'" width="560px">
      <el-form label-width="110px">
        <el-form-item label="模板类型">
          <el-input v-model.trim="form.templateType" placeholder="例如 商品资料导入" />
        </el-form-item>
        <el-form-item label="适用模块">
          <el-select v-model="form.module" style="width: 100%" allow-create filterable>
            <el-option v-for="item in moduleOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="必填字段">
          <el-select
            v-model="form.requiredFields"
            style="width: 100%"
            multiple
            allow-create
            filterable
            collapse-tags
            collapse-tags-tooltip
            placeholder="输入或选择字段"
          >
            <el-option v-for="field in fieldOptions" :key="field" :label="field" :value="field" />
          </el-select>
        </el-form-item>
        <el-form-item label="示例文件">
          <el-input v-model.trim="form.sampleFile" placeholder="例如 product_import_template.xlsx" />
        </el-form-item>
        <el-form-item label="最近任务">
          <el-input v-model.trim="form.lastTask" placeholder="例如 IMP-20260504-001 已完成" />
        </el-form-item>
        <el-form-item label="启用状态">
          <el-radio-group v-model="form.status">
            <el-radio-button label="enabled">启用</el-radio-button>
            <el-radio-button label="disabled">停用</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editorVisible = false">取消</el-button>
        <el-button type="primary" @click="saveTemplate">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'

const initialTemplates = [
  {
    id: 1,
    templateType: '商品资料导入',
    module: '基础资料',
    requiredFields: ['商品编码', '商品名称', '计量单位', '商品类型'],
    sampleFile: 'product_import_template.xlsx',
    lastTask: 'IMP-20260504-001 已完成',
    status: 'enabled'
  },
  {
    id: 2,
    templateType: '客户资料导入',
    module: '基础资料',
    requiredFields: ['客户编码', '客户名称', '联系人', '付款条件'],
    sampleFile: 'customer_import_template.xlsx',
    lastTask: 'IMP-20260503-004 已完成',
    status: 'enabled'
  },
  {
    id: 3,
    templateType: '供应商资料导入',
    module: '基础资料',
    requiredFields: ['供应商编码', '供应商名称', '供应品类', '付款条件'],
    sampleFile: 'supplier_import_template.xlsx',
    lastTask: 'IMP-20260502-002 已完成',
    status: 'enabled'
  },
  {
    id: 4,
    templateType: '库存期初导入',
    module: '库存管理',
    requiredFields: ['商品编码', '仓库', '库位', '现有量'],
    sampleFile: 'inventory_opening_template.xlsx',
    lastTask: 'IMP-20260430-006 校验失败',
    status: 'enabled'
  },
  {
    id: 5,
    templateType: '报价明细导入',
    module: '销售业务',
    requiredFields: ['报价单号', '商品编码', '数量', '销售价'],
    sampleFile: 'quote_lines_template.xlsx',
    lastTask: '暂无任务',
    status: 'disabled'
  }
]

const moduleOptions = ['基础资料', '销售业务', '采购管理', '库存管理', '生产管理', '质量管理', '财务管理']
const fieldOptions = ['商品编码', '商品名称', '客户编码', '供应商编码', '仓库', '库位', '数量', '单价', '税率', '联系人', '付款条件']

const clone = value => JSON.parse(JSON.stringify(value))

const templates = reactive(clone(initialTemplates))
const keyword = ref('')
const moduleFilter = ref('all')
const statusFilter = ref('all')
const editorVisible = ref(false)
const editingTemplate = ref(null)

const form = reactive({
  templateType: '',
  module: '基础资料',
  requiredFields: [],
  sampleFile: '',
  lastTask: '',
  status: 'enabled'
})

const filteredTemplates = computed(() => {
  const text = keyword.value.trim().toLowerCase()
  return templates
    .filter(item => moduleFilter.value === 'all' || item.module === moduleFilter.value)
    .filter(item => statusFilter.value === 'all' || item.status === statusFilter.value)
    .filter(item => !text || `${item.templateType}${item.module}${item.lastTask}`.toLowerCase().includes(text))
})

const summaryCards = computed(() => {
  const enabledCount = templates.filter(item => item.status === 'enabled').length
  const fieldCount = new Set(templates.flatMap(item => item.requiredFields)).size

  return [
    { label: '模板总数', value: templates.length, note: '覆盖主数据与业务单据' },
    { label: '启用模板', value: enabledCount, note: '导入任务可选择' },
    { label: '适用模块', value: new Set(templates.map(item => item.module)).size, note: '按业务域归类' },
    { label: '必填字段', value: fieldCount, note: '用于导入前校验' }
  ]
})

function openEditor(row) {
  editingTemplate.value = row || null
  form.templateType = row?.templateType || ''
  form.module = row?.module || '基础资料'
  form.requiredFields = [...(row?.requiredFields || [])]
  form.sampleFile = row?.sampleFile || ''
  form.lastTask = row?.lastTask || ''
  form.status = row?.status || 'enabled'
  editorVisible.value = true
}

function saveTemplate() {
  if (!form.templateType || !form.module || !form.requiredFields.length || !form.sampleFile) {
    ElMessage.warning('请填写模板类型、适用模块、必填字段和示例文件')
    return
  }

  if (editingTemplate.value) {
    Object.assign(editingTemplate.value, clone(form))
  } else {
    templates.unshift({
      id: Date.now(),
      ...clone(form),
      lastTask: form.lastTask || '暂无任务'
    })
  }

  editorVisible.value = false
  ElMessage.success('导入模板已保存')
}

function copyTemplate(row) {
  templates.unshift({
    ...clone(row),
    id: Date.now(),
    templateType: `${row.templateType} 副本`,
    status: 'disabled'
  })
  ElMessage.success('模板副本已创建')
}

function resetTemplates() {
  templates.splice(0, templates.length, ...clone(initialTemplates))
  ElMessage.success('导入模板已恢复')
}
</script>

<style scoped>
.template-shell {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  gap: 14px;
}

.template-summary {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.template-summary article,
.template-panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.template-summary article {
  padding: 14px 16px;
}

.template-summary span,
.template-summary small,
.business-note span {
  color: #64748b;
  font-size: 13px;
}

.template-summary strong {
  display: block;
  margin: 6px 0 4px;
  color: #172033;
  font-size: 24px;
}

.template-panel {
  padding: 16px;
}

.panel-toolbar {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 160px 150px;
  gap: 12px;
  margin-bottom: 14px;
}

.field-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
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

@media (max-width: 1080px) {
  .template-shell,
  .panel-toolbar {
    grid-template-columns: 1fr;
  }

  .template-summary {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 680px) {
  .template-summary {
    grid-template-columns: 1fr;
  }

  .business-note {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
