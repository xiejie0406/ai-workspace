<template>
  <div class="product-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 基础资料</span>
        <h1>商品资料</h1>
        <p>维护 ERP 商品主数据，承接 AI 商品助手识别后的正式入库结果。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Upload" @click="router.push('/knowflow/erp-ai/item')">AI 导入商品</el-button>
        <el-button plain @click="router.push('/knowflow/erp/ai-tasks/product-imports')">导入任务</el-button>
        <el-button
          plain
          type="danger"
          :icon="Delete"
          :disabled="selectedProducts.length === 0"
          :loading="batchDeleting"
          @click="removeSelectedProducts"
        >
          批量删除{{ selectedProducts.length ? ` ${selectedProducts.length}` : '' }}
        </el-button>
        <el-button type="primary" :icon="Refresh" :loading="loading" @click="reload">刷新</el-button>
      </div>
    </header>

    <div class="main-layout">
      <!-- 左侧分类树 -->
      <aside class="category-sidebar">
        <div class="sidebar-header">
          <span class="sidebar-title">商品分类</span>
          <el-button link type="primary" size="small" @click="openAddCategory">+ 新增</el-button>
        </div>
        <el-tree
          ref="categoryTreeRef"
          :data="categoryTree"
          :props="{ label: 'categoryName', children: 'children' }"
          node-key="id"
          default-expand-all
          highlight-current
          :current-node-key="query.categoryId"
          @node-click="handleCategoryClick"
        >
          <template #default="{ node, data }">
            <span class="tree-node" :class="{ 'is-active': node.isCurrent }">
              <el-icon v-if="data.level === 1"><Folder /></el-icon>
              <el-icon v-else-if="data.level === 2"><FolderOpened /></el-icon>
              <el-icon v-else><Document /></el-icon>
              <span class="tree-label">{{ node.label }}</span>
              <span class="tree-count">{{ data.productCount || 0 }}</span>
            </span>
          </template>
        </el-tree>
      </aside>

      <!-- 右侧商品列表 -->
      <section class="table-card">
        <KfListFilterBar @search="searchProducts" @reset="resetFilters">
          <el-input
            v-model="query.keyword"
            placeholder="搜索编码、名称、规格、客户料号、供应商料号"
            clearable
            @keyup.enter="loadProducts"
            @clear="loadProducts"
          />
          <el-select v-model="query.productType" placeholder="商品类型" clearable @change="loadProducts">
            <el-option v-for="type in options.productTypes" :key="type" :label="type" :value="type" />
          </el-select>
          <el-select v-model="query.status" placeholder="状态" clearable @change="loadProducts">
            <el-option v-for="status in options.statuses" :key="status" :label="status" :value="status" />
          </el-select>
          <el-input
            v-model="query.sourceTaskId"
            placeholder="来源任务 sourceTaskId"
            clearable
            @keyup.enter="applySourceTaskFilter"
            @clear="clearSourceTask"
          />
        </KfListFilterBar>

        <el-alert
          v-if="apiUnavailable"
          class="api-alert"
          type="warning"
          :closable="false"
          title="商品资料接口暂不可用"
          description="当前后端还没有加载商品资料最新接口，页面已保留入口和查询条件。请在后端重启到最新代码后点击刷新。"
          show-icon
        />

        <div v-if="query.sourceTaskId" class="source-filter">
          <div>
            <span>当前只看导入任务 #{{ query.sourceTaskId }} 写入的商品</span>
            <small v-if="sourceTaskDetail">
              {{ sourceTaskDetail.taskNo || '-' }} / {{ sourceTaskDetail.status || '-' }}，
              已导入 {{ sourceTaskDetail.importedCount || 0 }} 条，失败 {{ sourceTaskDetail.failedCount || 0 }} 条
            </small>
            <small v-else>通过 URL query sourceTaskId 过滤本次导入结果</small>
          </div>
          <el-button link type="primary" @click="clearSourceTask">查看全部商品</el-button>
        </div>

        <el-table
          :data="records"
          v-loading="loading"
          height="520"
          size="small"
          border
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="46" fixed />
          <el-table-column prop="productCode" label="商品编码" min-width="130" fixed show-overflow-tooltip />
          <el-table-column prop="productName" label="商品名称" min-width="170" show-overflow-tooltip />
          <el-table-column prop="productType" label="类型" min-width="100" show-overflow-tooltip />
          <el-table-column prop="specModel" label="规格型号" min-width="190" show-overflow-tooltip />
          <el-table-column prop="unit" label="单位" width="80" />
          <el-table-column prop="material" label="材质" min-width="110" show-overflow-tooltip />
          <el-table-column prop="color" label="颜色" width="90" />
          <el-table-column prop="salePrice" label="销售价" width="100" />
          <el-table-column prop="currency" label="币种" width="80" />
          <el-table-column prop="status" label="状态" width="90" />
          <el-table-column label="来源任务 sourceTaskId" width="150">
            <template #default="{ row }">
              <el-button
                v-if="row.sourceTaskId"
                link
                type="primary"
                @click.stop="filterBySourceTask(row.sourceTaskId)"
              >
                #{{ row.sourceTaskId }}
              </el-button>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column prop="updatedAt" label="更新时间" min-width="150" show-overflow-tooltip />
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row)">查看/编辑</el-button>
              <el-button link type="danger" :loading="batchDeleting" @click="removeProduct(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination">
          <KfTablePagination
            v-model:current-page="query.pageNo"
            v-model:page-size="query.pageSize"
            :total="total"
            @update:current-page="loadProducts"
            @update:page-size="handleSizeChange"
          />
        </div>
      </section>
    </div>

    <!-- 商品详情抽屉 -->
    <el-drawer v-model="detailVisible" title="商品资料详情" size="600px">
      <section class="detail-source-card">
        <div>
          <span>来源任务</span>
          <strong>#{{ editModel.sourceTaskId || '-' }}</strong>
          <small v-if="detailSourceTask">
            {{ detailSourceTask.taskNo || '-' }} / {{ detailSourceTask.taskName || '-' }} / {{ detailSourceTask.status || '-' }}
          </small>
          <small v-else>手工创建或暂未关联 AI 导入任务</small>
        </div>
        <el-button
          v-if="editModel.sourceTaskId"
          size="small"
          type="primary"
          plain
          @click="filterBySourceTask(editModel.sourceTaskId)"
        >
          只看本次导入
        </el-button>
      </section>
      <el-form :model="editModel" label-width="100px" class="product-form">
        <el-form-item label="商品编码"><el-input v-model="editModel.productCode" /></el-form-item>
        <el-form-item label="商品名称"><el-input v-model="editModel.productName" /></el-form-item>
        <el-form-item label="商品类型">
          <el-select v-model="editModel.productType" placeholder="请选择" style="width: 100%">
            <el-option v-for="type in options.productTypes" :key="type" :label="type" :value="type" />
          </el-select>
        </el-form-item>
        <el-form-item label="分类">
          <el-cascader
            v-model="editModelCategoryPath"
            :options="categoryCascaderOptions"
            :props="{ value: 'id', label: 'categoryName', children: 'children', checkStrictly: true }"
            placeholder="请选择分类"
            clearable
            style="width: 100%"
            @change="handleCategoryChange"
          />
        </el-form-item>
        <el-form-item label="规格型号"><el-input v-model="editModel.specModel" /></el-form-item>
        <el-form-item label="单位"><el-input v-model="editModel.unit" /></el-form-item>
        <el-form-item label="材质"><el-input v-model="editModel.material" /></el-form-item>
        <el-form-item label="颜色"><el-input v-model="editModel.color" /></el-form-item>
        <el-form-item label="品牌"><el-input v-model="editModel.brand" /></el-form-item>
        <el-form-item label="图号"><el-input v-model="editModel.drawingNo" /></el-form-item>
        <el-form-item label="版本"><el-input v-model="editModel.version" /></el-form-item>
        <el-form-item label="客户料号"><el-input v-model="editModel.customerPartNo" /></el-form-item>
        <el-form-item label="供应商料号"><el-input v-model="editModel.supplierPartNo" /></el-form-item>
        <el-form-item label="条码"><el-input v-model="editModel.barcode" /></el-form-item>
        <el-form-item label="采购价"><el-input v-model="editModel.purchasePrice" /></el-form-item>
        <el-form-item label="成本价"><el-input v-model="editModel.costPrice" /></el-form-item>
        <el-form-item label="销售价"><el-input v-model="editModel.salePrice" /></el-form-item>
        <el-form-item label="币种"><el-input v-model="editModel.currency" /></el-form-item>
        <el-form-item label="税率"><el-input v-model="editModel.taxRate" /></el-form-item>
        <el-form-item label="安全库存"><el-input v-model="editModel.safetyStock" /></el-form-item>
        <el-form-item label="交期天数"><el-input v-model="editModel.leadTimeDays" /></el-form-item>
        <el-form-item label="状态"><el-input v-model="editModel.status" /></el-form-item>
        <el-form-item label="来源任务">
          <span>#{{ editModel.sourceTaskId || '-' }}</span>
        </el-form-item>
      </el-form>
      <el-tabs class="product-governance-tabs">
        <el-tab-pane label="客户料号">
          <el-table :data="detailBundle.customerParts || []" height="150" size="small" border>
            <el-table-column prop="customerName" label="客户" min-width="120" />
            <el-table-column prop="customerPartNo" label="客户料号" min-width="140" />
            <el-table-column prop="status" label="状态" width="80" />
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="供应商料号">
          <el-table :data="detailBundle.supplierParts || []" height="150" size="small" border>
            <el-table-column prop="supplierName" label="供应商" min-width="120" />
            <el-table-column prop="supplierPartNo" label="供应商料号" min-width="140" />
            <el-table-column prop="status" label="状态" width="80" />
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="属性 / 附件">
          <el-table :data="detailBundle.attributes || []" height="120" size="small" border>
            <el-table-column prop="attrName" label="属性" width="120" />
            <el-table-column prop="attrValue" label="值" min-width="160" />
            <el-table-column prop="attrUnit" label="单位" width="80" />
          </el-table>
          <el-table :data="detailBundle.attachments || []" height="120" size="small" border class="detail-subtable">
            <el-table-column prop="attachmentType" label="类型" width="90" />
            <el-table-column prop="originalName" label="文件" min-width="180" show-overflow-tooltip />
            <el-table-column prop="source" label="来源" width="90" />
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="质量 / 导入审计">
          <el-table :data="detailBundle.qualityIssues || []" height="120" size="small" border>
            <el-table-column prop="issueLevel" label="级别" width="80" />
            <el-table-column prop="issueMessage" label="问题" min-width="180" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="80" />
          </el-table>
          <el-table :data="detailAuditLogs" height="180" size="small" border class="detail-subtable">
            <el-table-column prop="taskId" label="任务" width="90">
              <template #default="{ row }">#{{ row.taskId || '-' }}</template>
            </el-table-column>
            <el-table-column prop="rowId" label="草稿行" width="90">
              <template #default="{ row }">{{ row.rowId ? `#${row.rowId}` : '-' }}</template>
            </el-table-column>
            <el-table-column prop="action" label="动作" width="130" />
            <el-table-column prop="operatorName" label="操作人" width="90" />
            <el-table-column prop="createdAt" label="时间" min-width="150" />
            <el-table-column label="审计摘要" min-width="220" show-overflow-tooltip>
              <template #default="{ row }">{{ auditSummary(row) }}</template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="相似商品">
          <div class="similar-toolbar">
            <el-button size="small" :loading="similarLoading" @click="loadSimilarProducts">刷新相似商品</el-button>
            <span>基于编码、名称、规格、品牌、材质、客户/供应商料号综合判定</span>
          </div>
          <el-table :data="similarProducts" height="180" size="small" border>
            <el-table-column label="相似度" width="86">
              <template #default="{ row }">{{ row.score }}%</template>
            </el-table-column>
            <el-table-column prop="product.productCode" label="编码" min-width="120" />
            <el-table-column prop="product.productName" label="名称" min-width="160" show-overflow-tooltip />
            <el-table-column prop="product.specModel" label="规格" min-width="160" show-overflow-tooltip />
            <el-table-column prop="reason" label="原因" min-width="220" show-overflow-tooltip />
          </el-table>
        </el-tab-pane>
      </el-tabs>
      <template #footer>
        <el-button @click="detailVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveDetail">保存</el-button>
      </template>
    </el-drawer>

    <!-- 新增分类弹窗 -->
    <el-dialog v-model="categoryDialogVisible" title="新增分类" width="400px">
      <el-form :model="categoryForm" label-width="80px">
        <el-form-item label="父分类">
          <el-cascader
            v-model="categoryFormParentPath"
            :options="categoryCascaderOptions"
            :props="{ value: 'id', label: 'categoryName', children: 'children', checkStrictly: true }"
            placeholder="不选则为一级分类"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="分类名称">
          <el-input v-model="categoryForm.categoryName" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="分类编码">
          <el-input v-model="categoryForm.categoryCode" placeholder="可选，默认自动生成" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="categoryForm.sortOrder" :min="0" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveCategory">保存</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import KfTablePagination from '@/components/knowflow/business/KfTablePagination.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { onMounted, reactive, ref, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Upload, Folder, FolderOpened, Document, Delete } from '@element-plus/icons-vue'
import {
  deleteProductDetail,
  getProductCategories,
  getProductDetailBundle,
  getProductDetail,
  getProductImportTask,
  getProductOptions,
  getProductProducts,
  getSimilarProducts,
  saveProductCategory,
  updateProductDetail
} from '@/api/knowflow/erpProductAssistant.js'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const saving = ref(false)
const detailVisible = ref(false)
const apiUnavailable = ref(false)
const records = ref([])
const total = ref(0)
const selectedProducts = ref([])
const batchDeleting = ref(false)
const options = ref({
  productTypes: [],
  categoryNames: [],
  units: [],
  statuses: []
})
const categoryTree = ref([])
const categoryTreeRef = ref(null)
const sourceTaskDetail = ref(null)

const query = reactive({
  keyword: '',
  productType: '',
  status: '',
  categoryId: null,
  sourceTaskId: null,
  pageNo: 1,
  pageSize: 20
})

const editModel = reactive({})
const editModelCategoryPath = ref([])
const detailBundle = ref({})
const similarProducts = ref([])
const similarLoading = ref(false)

// 分类级联选项
const categoryCascaderOptions = computed(() => categoryTree.value)
const detailSourceTask = computed(() => detailBundle.value?.sourceTask || null)
const detailAuditLogs = computed(() => {
  const seen = new Set()
  return [
    ...(detailBundle.value?.auditLogs || []),
    ...(detailBundle.value?.sourceTaskAuditLogs || [])
  ]
    .filter(log => {
      const key = log.id || `${log.taskId}-${log.rowId}-${log.productId}-${log.action}-${log.createdAt}`
      if (seen.has(key)) return false
      seen.add(key)
      return true
    })
    .sort((a, b) => String(b.createdAt || '').localeCompare(String(a.createdAt || '')) || (b.id || 0) - (a.id || 0))
})

// 新增分类表单
const categoryDialogVisible = ref(false)
const categoryForm = reactive({
  parentId: 0,
  categoryName: '',
  categoryCode: '',
  sortOrder: 0,
  status: 'active'
})
const categoryFormParentPath = ref([])

watch(
  () => [route.query.sourceTaskId, route.query.productCode],
  () => {
    applyRouteContext()
    loadSourceTask()
    loadProducts()
  }
)

onMounted(async () => {
  applyRouteContext()
  await loadSourceTask()
  await reload()
})

function applyRouteContext() {
  query.sourceTaskId = route.query.sourceTaskId || null
  query.keyword = route.query.productCode || query.keyword
  query.pageNo = 1
}

async function reload() {
  apiUnavailable.value = false
  const optionsReady = await loadOptions()
  if (optionsReady) {
    await loadCategories()
    await loadProducts()
  }
}

async function loadOptions() {
  try {
    options.value = await getProductOptions()
    return true
  } catch (error) {
    options.value = { productTypes: [], categoryNames: [], units: [], statuses: [] }
    handleProductApiError(error)
    return false
  }
}

async function loadCategories() {
  try {
    const data = await getProductCategories()
    categoryTree.value = data || []
  } catch (error) {
    categoryTree.value = []
    console.warn('加载分类树失败', error)
  }
}

async function loadProducts() {
  loading.value = true
  try {
    const params = {
      ...query,
      sourceTaskId: query.sourceTaskId || undefined,
      categoryId: query.categoryId || undefined
    }
    const result = await getProductProducts(params)
    records.value = result.records || []
    total.value = result.total || 0
    apiUnavailable.value = false
  } catch (error) {
    handleProductApiError(error)
  } finally {
    loading.value = false
  }
}

async function loadSourceTask() {
  if (!query.sourceTaskId) {
    sourceTaskDetail.value = null
    return
  }
  try {
    const overview = await getProductImportTask(query.sourceTaskId)
    sourceTaskDetail.value = overview?.task || null
  } catch (error) {
    sourceTaskDetail.value = null
    console.warn('加载来源任务失败', error)
  }
}

function handleCategoryClick(data) {
  query.categoryId = data.id
  query.pageNo = 1
  loadProducts()
}

function searchProducts() {
  query.pageNo = 1
  if (query.sourceTaskId) {
    applySourceTaskFilter()
    return
  }
  loadProducts()
}

function resetFilters() {
  query.keyword = ''
  query.productType = ''
  query.status = ''
  query.categoryId = null
  query.sourceTaskId = null
  sourceTaskDetail.value = null
  query.pageNo = 1
  if (categoryTreeRef.value) {
    categoryTreeRef.value.setCurrentKey(null)
  }
  router.replace({ path: '/knowflow/erp/products' })
  loadProducts()
}

function applySourceTaskFilter() {
  query.pageNo = 1
  if (query.sourceTaskId) {
    router.replace({ path: '/knowflow/erp/products', query: { sourceTaskId: query.sourceTaskId } })
    loadSourceTask()
    loadProducts()
    return
  }
  clearSourceTask()
}

function filterBySourceTask(sourceTaskId) {
  if (!sourceTaskId) return
  query.sourceTaskId = String(sourceTaskId)
  applySourceTaskFilter()
}

function clearSourceTask() {
  query.sourceTaskId = null
  sourceTaskDetail.value = null
  query.pageNo = 1
  router.replace({ path: '/knowflow/erp/products' })
  loadProducts()
}

function handleSizeChange() {
  query.pageNo = 1
  loadProducts()
}

function handleSelectionChange(selection) {
  selectedProducts.value = selection || []
}

function handleCategoryChange(value) {
  if (value && value.length > 0) {
    editModel.categoryId = value[value.length - 1]
  } else {
    editModel.categoryId = null
  }
}

async function openDetail(row) {
  const detail = await getProductDetail(row.id)
  try {
    detailBundle.value = await getProductDetailBundle(row.id)
  } catch (error) {
    detailBundle.value = {}
  }
  Object.keys(editModel).forEach(key => delete editModel[key])
  Object.assign(editModel, detail)
  // 设置级联选择器的值
  if (editModel.categoryId) {
    editModelCategoryPath.value = findCategoryPath(editModel.categoryId, categoryTree.value)
  } else {
    editModelCategoryPath.value = []
  }
  await loadSimilarProducts()
  detailVisible.value = true
}

function auditSummary(row) {
  const text = row.afterJson || row.beforeJson || ''
  if (!text) return '-'
  try {
    const parsed = JSON.parse(text)
    if (parsed.productCode || parsed.productName) {
      return [parsed.productCode, parsed.productName, parsed.status].filter(Boolean).join(' / ')
    }
    if (parsed.importedCount !== undefined || parsed.failedCount !== undefined) {
      return `导入 ${parsed.importedCount || 0} 条，失败 ${parsed.failedCount || 0} 条`
    }
    if (parsed.taskId || parsed.sourceTaskId) {
      return `来源任务 #${parsed.sourceTaskId || parsed.taskId}`
    }
    return Object.keys(parsed).slice(0, 4).join(' / ')
  } catch (error) {
    return text.length > 80 ? `${text.slice(0, 80)}...` : text
  }
}

async function loadSimilarProducts() {
  if (!editModel.id) return
  similarLoading.value = true
  try {
    similarProducts.value = await getSimilarProducts(editModel.id)
  } catch (error) {
    similarProducts.value = []
    console.warn('加载相似商品失败', error)
  } finally {
    similarLoading.value = false
  }
}

function findCategoryPath(categoryId, tree) {
  for (const node of tree) {
    if (node.id === categoryId) {
      return [node.id]
    }
    if (node.children && node.children.length > 0) {
      const childPath = findCategoryPath(categoryId, node.children)
      if (childPath.length > 0) {
        return [node.id, ...childPath]
      }
    }
  }
  return []
}

async function saveDetail() {
  saving.value = true
  try {
    await updateProductDetail(editModel.id, editModel)
    detailVisible.value = false
    await reload()
    ElMessage.success('商品资料已保存')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存商品资料失败')
  } finally {
    saving.value = false
  }
}

async function removeProduct(row) {
  try {
    await ElMessageBox.confirm(`确认删除商品 ${row.productCode}？`, '删除商品', { type: 'warning' })
    await deleteProductDetail(row.id)
    await reload()
    ElMessage.success('商品已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '删除商品失败')
    }
  }
}

async function removeSelectedProducts() {
  const rows = selectedProducts.value
  if (!rows.length) {
    ElMessage.warning('请先选择要删除的商品')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认删除已选中的 ${rows.length} 个商品？删除后会影响报价、采购、库存等业务引用，请确认这些商品不再使用。`,
      '批量删除商品',
      { type: 'warning' }
    )
    batchDeleting.value = true
    const results = await Promise.allSettled(rows.map(row => deleteProductDetail(row.id)))
    const failed = results.filter(result => result.status === 'rejected')
    await reload()
    if (failed.length) {
      ElMessage.warning(`已删除 ${rows.length - failed.length} 个商品，${failed.length} 个删除失败`)
      return
    }
    ElMessage.success(`已删除 ${rows.length} 个商品`)
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '批量删除商品失败')
    }
  } finally {
    batchDeleting.value = false
  }
}

// 新增分类
function openAddCategory() {
  categoryForm.parentId = 0
  categoryForm.categoryName = ''
  categoryForm.categoryCode = ''
  categoryForm.sortOrder = 0
  categoryForm.status = 'active'
  categoryFormParentPath.value = []
  categoryDialogVisible.value = true
}

async function saveCategory() {
  if (!categoryForm.categoryName.trim()) {
    ElMessage.warning('分类名称不能为空')
    return
  }
  const parentId = categoryFormParentPath.value && categoryFormParentPath.value.length > 0
    ? categoryFormParentPath.value[categoryFormParentPath.value.length - 1]
    : 0
  try {
    await saveProductCategory({
      parentId,
      categoryName: categoryForm.categoryName.trim(),
      categoryCode: categoryForm.categoryCode.trim() || undefined,
      sortOrder: categoryForm.sortOrder,
      status: 'active'
    })
    categoryDialogVisible.value = false
    await loadCategories()
    ElMessage.success('分类已保存')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存分类失败')
  }
}

function handleProductApiError(error) {
  if (error?.response?.status === 404) {
    apiUnavailable.value = true
    records.value = []
    total.value = 0
    return
  }
  ElMessage.error(error?.response?.data?.message || error.message || '加载商品资料失败')
}
</script>

<style scoped>
.product-page {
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
  color: #64748b;
}

.header-actions {
  display: flex;
  flex-shrink: 0;
  gap: 10px;
}

.main-layout {
  display: flex;
  gap: 16px;
  min-height: 600px;
}

/* 左侧分类树 */
.category-sidebar {
  width: 220px;
  flex-shrink: 0;
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  overflow-y: auto;
}

.sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid #e2e8f0;
}

.sidebar-title {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}

.tree-node {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
}

.tree-label {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tree-count {
  color: #94a3b8;
  font-size: 12px;
}

/* 右侧表格 */
.table-card {
  flex: 1;
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  overflow: hidden;
}

.toolbar {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 140px 120px 180px auto auto;
  gap: 10px;
  margin-bottom: 12px;
}

.api-alert {
  margin-bottom: 12px;
}

.source-filter {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  padding: 8px 10px;
  color: #0f766e;
  background: #ecfdf5;
  border: 1px solid #99f6e4;
  border-radius: 8px;
}

.source-filter span,
.source-filter small {
  display: block;
}

.source-filter span {
  font-weight: 700;
}

.source-filter small {
  margin-top: 2px;
  color: #475569;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.product-form {
  margin-top: 14px;
  padding-right: 16px;
}

.detail-source-card {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #dbe3ef;
  border-radius: 8px;
}

.detail-source-card span,
.detail-source-card small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.detail-source-card strong {
  display: block;
  margin: 4px 0;
  color: #0f172a;
  font-size: 16px;
}

.product-governance-tabs {
  margin-top: 14px;
}

.detail-subtable {
  margin-top: 10px;
}

.similar-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  color: #64748b;
  font-size: 13px;
}

.ai-action-result {
  margin-top: 10px;
}

@media (max-width: 1100px) {
  .main-layout {
    flex-direction: column;
  }

  .category-sidebar {
    width: 100%;
    max-height: 240px;
  }

  .toolbar {
    grid-template-columns: 1fr;
  }

  .page-header {
    flex-direction: column;
  }
}
</style>
