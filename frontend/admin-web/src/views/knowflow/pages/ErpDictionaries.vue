<template>
  <div>
    <KfPageHeader
      eyebrow="系统配置"
      title="基础字典"
      description="统一维护商品、报价、订单池和库存模块使用的基础选项，禁用项不再出现在新业务单据中。"
    >
      <el-button :icon="Refresh" @click="resetLocalData">重置</el-button>
      <el-button type="primary" :icon="Plus" @click="openEditor()">新增字典项</el-button>
    </KfPageHeader>

    <section class="dict-shell">
      <aside class="dict-categories">
        <button
          v-for="category in dictionaries"
          :key="category.type"
          :class="{ active: activeType === category.type }"
          @click="activeType = category.type"
        >
          <strong>{{ category.label }}</strong>
          <span>{{ category.items.length }} 项 · {{ getEnabledCount(category) }} 项启用</span>
        </button>
      </aside>

      <section class="dict-main">
        <div class="panel-heading">
          <div>
            <h2>{{ activeDictionary.label }}</h2>
            <p>{{ activeDictionary.usage }}</p>
          </div>
          <el-tag type="info" effect="plain">新建业务仅可选择启用项</el-tag>
        </div>

        <KfPaginatedTable :data="sortedItems" size="large" empty-text="暂无字典项">
          <el-table-column prop="code" label="编码" width="170" />
          <el-table-column prop="name" label="名称" min-width="160" />
          <el-table-column prop="sort" label="排序" width="90" />
          <el-table-column label="引用" width="120">
            <template #default="{ row }">
              {{ row.referenceCount || 0 }} 处
            </template>
          </el-table-column>
          <el-table-column label="默认" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.isDefault" type="success" effect="light">默认</el-tag>
              <span v-else class="muted">否</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <el-tag :type="row.status === 'enabled' ? 'success' : 'info'" effect="light">
                {{ row.status === 'enabled' ? '启用' : '禁用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="updatedAt" label="更新时间" width="140" />
          <el-table-column label="操作" width="190" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditor(row)">编辑</el-button>
              <el-button
                link
                :type="row.status === 'enabled' ? 'warning' : 'success'"
                @click="toggleStatus(row)"
              >
                {{ row.status === 'enabled' ? '禁用' : '启用' }}
              </el-button>
            </template>
          </el-table-column>
        </KfPaginatedTable>

        <div class="usage-note">
          <strong>引用提示</strong>
          <span>历史单据继续保留原字典值；禁用只影响新建和编辑时的可选范围。</span>
        </div>
      </section>
    </section>

    <el-dialog v-model="editorVisible" :title="editingItem ? '编辑字典项' : '新增字典项'" width="480px">
      <el-form label-width="88px">
        <el-form-item label="分类">
          <el-select v-model="form.type" :disabled="Boolean(editingItem)" style="width: 100%">
            <el-option v-for="category in dictionaries" :key="category.type" :label="category.label" :value="category.type" />
          </el-select>
        </el-form-item>
        <el-form-item label="编码">
          <el-input v-model.trim="form.code" :disabled="Boolean(editingItem)" placeholder="例如 PCS" />
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model.trim="form.name" placeholder="请输入显示名称" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="1" :max="999" controls-position="right" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio-button label="enabled">启用</el-radio-button>
            <el-radio-button label="disabled">禁用</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="默认项">
          <el-switch v-model="form.isDefault" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editorVisible = false">取消</el-button>
        <el-button type="primary" @click="saveItem">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import { erpSettingDicts } from '@/components/knowflow/mock/knowflow.js'

const clone = value => JSON.parse(JSON.stringify(value))

const dictionaries = reactive(clone(erpSettingDicts))
const activeType = ref(dictionaries[0]?.type || 'productType')
const editorVisible = ref(false)
const editingItem = ref(null)

const form = reactive({
  type: activeType.value,
  code: '',
  name: '',
  sort: 10,
  status: 'enabled',
  isDefault: false
})

const activeDictionary = computed(() => dictionaries.find(item => item.type === activeType.value) || dictionaries[0])
const sortedItems = computed(() => [...(activeDictionary.value?.items || [])].sort((a, b) => (a.sort || 999) - (b.sort || 999)))

function getEnabledCount(category) {
  return category.items.filter(item => item.status === 'enabled').length
}

function openEditor(row) {
  editingItem.value = row || null
  form.type = activeType.value
  form.code = row?.code || ''
  form.name = row?.name || ''
  form.sort = row?.sort || 10
  form.status = row?.status || 'enabled'
  form.isDefault = Boolean(row?.isDefault)
  editorVisible.value = true
}

async function toggleStatus(row) {
  if (row.status === 'enabled') {
    try {
      await ElMessageBox.confirm(
        `禁用 ${row.name} 后，新建业务单据将不再展示该选项。历史引用会保留原值。`,
        '确认禁用字典项',
        { type: 'warning', confirmButtonText: '确认禁用', cancelButtonText: '取消' }
      )
    } catch {
      return
    }
  }

  row.status = row.status === 'enabled' ? 'disabled' : 'enabled'
  row.updatedAt = '刚刚'
  ElMessage.success(`${row.name} 已${row.status === 'enabled' ? '启用' : '禁用'}`)
}

function saveItem() {
  if (!form.code || !form.name) {
    ElMessage.warning('请填写编码和名称')
    return
  }

  const target = dictionaries.find(item => item.type === form.type)
  if (!target) return

  if (form.isDefault) {
    target.items.forEach(item => {
      item.isDefault = false
    })
  }

  if (editingItem.value) {
    Object.assign(editingItem.value, {
      name: form.name,
      sort: form.sort,
      status: form.status,
      isDefault: form.isDefault,
      updatedAt: '刚刚'
    })
  } else {
    const duplicated = target.items.some(item => item.code.toLowerCase() === form.code.toLowerCase())
    if (duplicated) {
      ElMessage.warning('当前分类下编码已存在')
      return
    }

    target.items.push({
      code: form.code.toUpperCase(),
      name: form.name,
      sort: form.sort,
      status: form.status,
      isDefault: form.isDefault,
      referenceCount: 0,
      updatedAt: '刚刚'
    })
    activeType.value = form.type
  }

  editorVisible.value = false
  ElMessage.success('字典项已保存')
}

function resetLocalData() {
  dictionaries.splice(0, dictionaries.length, ...clone(erpSettingDicts))
  activeType.value = dictionaries[0]?.type || 'productType'
  ElMessage.success('字典数据已恢复')
}
</script>

<style scoped>
.dict-shell {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  gap: 14px;
}

.dict-categories,
.dict-main {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.dict-categories {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
}

.dict-categories button {
  padding: 14px;
  text-align: left;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
}

.dict-categories button.active {
  background: #ecfeff;
  border-color: #67e8f9;
}

.dict-categories strong,
.dict-categories span {
  display: block;
}

.dict-categories strong {
  margin-bottom: 6px;
  color: #172033;
}

.dict-categories span,
.panel-heading p,
.usage-note span,
.muted {
  color: #64748b;
  font-size: 13px;
}

.dict-main {
  padding: 16px;
}

.panel-heading {
  display: flex;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.panel-heading h2 {
  margin: 0;
  color: #172033;
  font-size: 20px;
}

.panel-heading p {
  margin: 6px 0 0;
}

.usage-note {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-top: 14px;
  padding: 12px 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.usage-note strong {
  color: #172033;
}

@media (max-width: 980px) {
  .dict-shell {
    grid-template-columns: 1fr;
  }

  .dict-categories {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .dict-categories {
    grid-template-columns: 1fr;
  }

  .panel-heading,
  .usage-note {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
