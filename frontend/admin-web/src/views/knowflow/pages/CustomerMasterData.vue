<template>
  <div class="customer-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 基础资料</span>
        <h1>客户资料</h1>
        <p>维护报价所需的客户主体、联系人和报价档案，创建报价时自动带出币种、税率、付款条件和目标毛利。</p>
      </div>
      <div class="header-actions">
        <el-button plain :icon="Money" @click="router.push({ path: '/knowflow/erp/quotes', query: { action: 'new' } })">新建报价</el-button>
        <el-button plain disabled>导入客户</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreateDialog">新增客户</el-button>
      </div>
    </header>

    <KfListFilterBar @search="loadCustomers" @reset="resetFilters">
      <el-input
        v-model="query.keyword"
        clearable
        placeholder="客户编码 / 名称"
        @keyup.enter="loadCustomers"
        @clear="loadCustomers"
      />
      <el-select v-model="query.level" clearable placeholder="客户等级" @change="loadCustomers">
        <el-option label="A" value="A" />
        <el-option label="B" value="B" />
        <el-option label="C" value="C" />
      </el-select>
      <el-select v-model="query.status" clearable placeholder="状态" @change="loadCustomers">
        <el-option label="启用" value="active" />
        <el-option label="禁用" value="disabled" />
      </el-select>
    </KfListFilterBar>

    <section class="table-card">
      <KfPaginatedTable :data="rows" v-loading="loading" height="520" border size="small">
        <el-table-column label="客户编码" min-width="130" fixed>
          <template #default="{ row }">{{ row.customer.customerCode }}</template>
        </el-table-column>
        <el-table-column label="客户名称" min-width="190" show-overflow-tooltip>
          <template #default="{ row }">
            <button class="name-button" @click="openDetail(row.customer.id)">{{ row.customer.customerName }}</button>
          </template>
        </el-table-column>
        <el-table-column label="等级" width="78">
          <template #default="{ row }">
            <el-tag size="small" effect="light">{{ row.customer.customerLevel || 'B' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="默认币种" width="96">
          <template #default="{ row }">{{ row.quoteProfile?.defaultCurrency || 'CNY' }}</template>
        </el-table-column>
        <el-table-column label="默认税率" width="96">
          <template #default="{ row }">{{ percent(row.quoteProfile?.defaultTaxRate) }}</template>
        </el-table-column>
        <el-table-column label="付款条件" min-width="130" show-overflow-tooltip>
          <template #default="{ row }">{{ row.quoteProfile?.defaultPaymentTerms || '-' }}</template>
        </el-table-column>
        <el-table-column label="目标毛利" width="100">
          <template #default="{ row }">{{ percent(row.quoteProfile?.defaultTargetMargin) }}</template>
        </el-table-column>
        <el-table-column label="联系人" width="88">
          <template #default="{ row }">{{ row.contactCount }}</template>
        </el-table-column>
        <el-table-column label="历史报价" width="96">
          <template #default="{ row }">{{ row.quoteCount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.customer.status === 'active' ? 'success' : 'info'" size="small">
              {{ row.customer.status === 'active' ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.customer.id)">查看</el-button>
            <el-button link type="primary" @click="startQuote(row.customer)">创建报价</el-button>
            <el-button
              link
              type="danger"
              :disabled="row.customer.status !== 'active'"
              @click="handleDisable(row.customer)"
            >
              禁用
            </el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-dialog v-model="createDialogVisible" title="新增客户" width="560px">
      <el-form :model="customerForm" label-width="104px" class="customer-form">
        <el-form-item label="客户名称" required>
          <el-input v-model="customerForm.customerName" placeholder="例如：华南客户 A" />
        </el-form-item>
        <el-form-item label="客户编码">
          <el-input v-model="customerForm.customerCode" placeholder="不填则自动生成" />
        </el-form-item>
        <el-form-item label="客户等级">
          <el-select v-model="customerForm.customerLevel">
            <el-option label="A" value="A" />
            <el-option label="B" value="B" />
            <el-option label="C" value="C" />
          </el-select>
        </el-form-item>
        <el-form-item label="区域"><el-input v-model="customerForm.region" /></el-form-item>
        <el-form-item label="行业"><el-input v-model="customerForm.industry" /></el-form-item>
        <el-form-item label="负责人"><el-input v-model="customerForm.ownerName" /></el-form-item>
        <el-form-item label="默认币种">
          <el-select v-model="customerForm.defaultCurrency">
            <el-option label="CNY" value="CNY" />
            <el-option label="USD" value="USD" />
            <el-option label="HKD" value="HKD" />
          </el-select>
        </el-form-item>
        <el-form-item label="默认税率">
          <el-input-number v-model="customerForm.defaultTaxRate" :min="0" :max="30" :precision="2" />
        </el-form-item>
        <el-form-item label="付款条件"><el-input v-model="customerForm.defaultPaymentTerms" /></el-form-item>
        <el-form-item label="目标毛利">
          <el-input-number v-model="customerForm.defaultTargetMargin" :min="0" :max="80" :precision="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveCustomer">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" :title="detailTitle" size="720px">
      <template v-if="detail">
        <el-tabs v-model="activeTab">
          <el-tab-pane label="基本信息" name="basic">
            <el-form :model="editCustomer" label-width="104px" class="customer-form">
              <el-form-item label="客户编码"><el-input v-model="editCustomer.customerCode" /></el-form-item>
              <el-form-item label="客户名称" required><el-input v-model="editCustomer.customerName" /></el-form-item>
              <el-form-item label="客户等级">
                <el-select v-model="editCustomer.customerLevel">
                  <el-option label="A" value="A" />
                  <el-option label="B" value="B" />
                  <el-option label="C" value="C" />
                </el-select>
              </el-form-item>
              <el-form-item label="区域"><el-input v-model="editCustomer.region" /></el-form-item>
              <el-form-item label="行业"><el-input v-model="editCustomer.industry" /></el-form-item>
              <el-form-item label="负责人"><el-input v-model="editCustomer.ownerName" /></el-form-item>
              <el-form-item label="状态">
                <el-select v-model="editCustomer.status">
                  <el-option label="启用" value="active" />
                  <el-option label="禁用" value="disabled" />
                </el-select>
              </el-form-item>
              <div class="drawer-actions">
                <el-button type="primary" :loading="saving" @click="saveBasic">保存基本信息</el-button>
              </div>
            </el-form>
          </el-tab-pane>

          <el-tab-pane label="联系人" name="contacts">
            <div class="tab-toolbar">
              <strong>联系人</strong>
              <el-button type="primary" plain size="small" @click="openContactForm()">新增联系人</el-button>
            </div>
            <el-table :data="detail.contacts || []" size="small" border>
              <el-table-column prop="contactName" label="姓名" min-width="120" />
              <el-table-column prop="positionName" label="职位" min-width="120" />
              <el-table-column prop="phone" label="电话" min-width="130" />
              <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
              <el-table-column label="主联系人" width="92">
                <template #default="{ row }">{{ row.primaryContact ? '是' : '否' }}</template>
              </el-table-column>
              <el-table-column label="操作" width="130">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openContactForm(row)">编辑</el-button>
                  <el-button link type="danger" @click="removeContact(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <el-tab-pane label="报价档案" name="profile">
            <el-form :model="editProfile" label-width="116px" class="customer-form">
              <el-form-item label="默认币种">
                <el-select v-model="editProfile.defaultCurrency">
                  <el-option label="CNY" value="CNY" />
                  <el-option label="USD" value="USD" />
                  <el-option label="HKD" value="HKD" />
                </el-select>
              </el-form-item>
              <el-form-item label="默认税率">
                <el-input-number v-model="editProfile.defaultTaxRate" :min="0" :max="30" :precision="2" />
              </el-form-item>
              <el-form-item label="付款条件"><el-input v-model="editProfile.defaultPaymentTerms" /></el-form-item>
              <el-form-item label="交货条款"><el-input v-model="editProfile.defaultDeliveryTerms" /></el-form-item>
              <el-form-item label="有效天数">
                <el-input-number v-model="editProfile.defaultValidDays" :min="1" :max="180" />
              </el-form-item>
              <el-form-item label="目标毛利">
                <el-input-number v-model="editProfile.defaultTargetMargin" :min="0" :max="80" :precision="2" />
              </el-form-item>
              <el-form-item label="价格等级"><el-input v-model="editProfile.priceLevel" /></el-form-item>
              <el-form-item label="风险备注">
                <el-input v-model="editProfile.riskNote" type="textarea" :rows="3" />
              </el-form-item>
              <div class="drawer-actions">
                <el-button type="primary" :loading="saving" @click="saveProfile">保存报价档案</el-button>
              </div>
            </el-form>
          </el-tab-pane>

          <el-tab-pane label="历史报价" name="quotes">
            <el-table :data="detail.recentQuotes || []" size="small" border empty-text="暂无历史报价">
              <el-table-column prop="quoteNo" label="报价号" min-width="130" />
              <el-table-column prop="quoteTitle" label="标题" min-width="180" show-overflow-tooltip />
              <el-table-column prop="currency" label="币种" width="78" />
              <el-table-column prop="totalAmount" label="金额" width="110" />
              <el-table-column prop="quoteStatus" label="状态" width="100" />
              <el-table-column prop="updatedAt" label="更新时间" min-width="150" show-overflow-tooltip />
              <el-table-column label="操作" width="90">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openQuote(row)">查看</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </template>
    </el-drawer>

    <el-dialog v-model="contactDialogVisible" title="联系人" width="460px">
      <el-form :model="contactForm" label-width="92px">
        <el-form-item label="姓名" required><el-input v-model="contactForm.contactName" /></el-form-item>
        <el-form-item label="职位"><el-input v-model="contactForm.positionName" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="contactForm.phone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="contactForm.email" /></el-form-item>
        <el-form-item label="主联系人"><el-switch v-model="contactForm.primaryContact" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="contactDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveContact">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Money, Plus } from '@element-plus/icons-vue'
import {
  createCustomer,
  deleteCustomerContact,
  disableCustomer,
  getCustomer,
  getCustomers,
  saveCustomerContact,
  updateCustomer,
  updateCustomerQuoteProfile
} from '@/api/knowflow/erpCustomer.js'

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const detail = ref(null)
const detailVisible = ref(false)
const createDialogVisible = ref(false)
const contactDialogVisible = ref(false)
const activeTab = ref('basic')

const query = reactive({
  keyword: '',
  level: '',
  status: ''
})

const customerForm = reactive(defaultCustomerForm())
const editCustomer = reactive({})
const editProfile = reactive({})
const contactForm = reactive(defaultContactForm())

const detailTitle = computed(() => detail.value?.customer?.customerName || '客户资料详情')
onMounted(loadCustomers)

async function loadCustomers() {
  loading.value = true
  try {
    rows.value = await getCustomers({
      keyword: query.keyword || undefined,
      level: query.level || undefined,
      status: query.status || undefined
    })
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载客户资料失败')
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  query.keyword = ''
  query.level = ''
  query.status = ''
  loadCustomers()
}

function openCreateDialog() {
  Object.assign(customerForm, defaultCustomerForm())
  createDialogVisible.value = true
}

async function saveCustomer() {
  if (!customerForm.customerName.trim()) {
    ElMessage.warning('客户名称不能为空')
    return
  }
  saving.value = true
  try {
    const overview = await createCustomer({ ...customerForm })
    createDialogVisible.value = false
    await loadCustomers()
    await openDetail(overview.customer.id)
    ElMessage.success('客户已创建')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存客户失败')
  } finally {
    saving.value = false
  }
}

async function openDetail(customerId) {
  detail.value = await getCustomer(customerId)
  Object.keys(editCustomer).forEach(key => delete editCustomer[key])
  Object.keys(editProfile).forEach(key => delete editProfile[key])
  Object.assign(editCustomer, detail.value.customer || {})
  Object.assign(editProfile, detail.value.quoteProfile || {})
  activeTab.value = 'basic'
  detailVisible.value = true
}

async function reloadDetail() {
  if (!detail.value?.customer?.id) return
  detail.value = await getCustomer(detail.value.customer.id)
  Object.assign(editCustomer, detail.value.customer || {})
  Object.assign(editProfile, detail.value.quoteProfile || {})
}

async function saveBasic() {
  saving.value = true
  try {
    detail.value = await updateCustomer({ customerId: detail.value.customer.id, data: { ...editCustomer } })
    await loadCustomers()
    ElMessage.success('基本信息已保存')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存基本信息失败')
  } finally {
    saving.value = false
  }
}

async function saveProfile() {
  saving.value = true
  try {
    detail.value = await updateCustomerQuoteProfile({
      customerId: detail.value.customer.id,
      data: { ...editProfile }
    })
    await loadCustomers()
    ElMessage.success('报价档案已保存')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存报价档案失败')
  } finally {
    saving.value = false
  }
}

function openContactForm(row = null) {
  Object.assign(contactForm, defaultContactForm(), row || {})
  contactDialogVisible.value = true
}

async function saveContact() {
  if (!contactForm.contactName.trim()) {
    ElMessage.warning('联系人姓名不能为空')
    return
  }
  saving.value = true
  try {
    detail.value = await saveCustomerContact({
      customerId: detail.value.customer.id,
      data: { ...contactForm }
    })
    contactDialogVisible.value = false
    await loadCustomers()
    ElMessage.success('联系人已保存')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存联系人失败')
  } finally {
    saving.value = false
  }
}

async function removeContact(row) {
  try {
    await ElMessageBox.confirm(`确认删除联系人 ${row.contactName}？`, '删除联系人', { type: 'warning' })
    detail.value = await deleteCustomerContact({
      customerId: detail.value.customer.id,
      contactId: row.id
    })
    await loadCustomers()
    ElMessage.success('联系人已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '删除联系人失败')
    }
  }
}

async function handleDisable(customer) {
  try {
    await ElMessageBox.confirm(`禁用客户 ${customer.customerName} 后不可创建新报价，历史报价仍保留。确认禁用？`, '禁用客户', { type: 'warning' })
    detail.value = await disableCustomer(customer.id)
    await loadCustomers()
    ElMessage.success('客户已禁用')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '禁用客户失败')
    }
  }
}

function startQuote(customer) {
  if (customer.status !== 'active') {
    ElMessage.warning('禁用客户不可创建新报价')
    return
  }
  router.push({ path: '/knowflow/erp/quotes', query: { action: 'new', customerId: customer.id } })
}

function openQuote(row) {
  router.push({ path: '/knowflow/erp/quotes', query: { quoteId: row.id, customerId: row.customerId } })
}

function percent(value) {
  if (value === null || value === undefined || value === '') return '-'
  return `${Number(value).toFixed(Number(value) % 1 === 0 ? 0 : 2)}%`
}

function defaultCustomerForm() {
  return {
    customerCode: '',
    customerName: '',
    customerLevel: 'B',
    region: '',
    industry: '',
    ownerName: '',
    defaultCurrency: 'CNY',
    defaultTaxRate: 13,
    defaultPaymentTerms: '月结 30 天',
    defaultDeliveryTerms: '华南仓发货',
    defaultValidDays: 14,
    defaultTargetMargin: 18,
    priceLevel: 'B'
  }
}

function defaultContactForm() {
  return {
    id: null,
    contactName: '',
    positionName: '',
    phone: '',
    email: '',
    primaryContact: false
  }
}
</script>

<style scoped>
.customer-page {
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

.filter-bar {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 140px 140px auto auto;
  gap: 10px;
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.table-card {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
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

.customer-form {
  padding-right: 12px;
}

.customer-form :deep(.el-select),
.customer-form :deep(.el-input-number) {
  width: 100%;
}

.drawer-actions,
.tab-toolbar {
  display: flex;
  justify-content: flex-end;
}

.tab-toolbar {
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.tab-toolbar strong {
  color: #0f172a;
}

@media (max-width: 1100px) {
  .page-header {
    flex-direction: column;
  }

  .filter-bar {
    grid-template-columns: 1fr;
  }

  .header-actions {
    flex-wrap: wrap;
  }
}
</style>
