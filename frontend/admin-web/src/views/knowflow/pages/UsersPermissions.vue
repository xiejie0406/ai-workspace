<template>
  <div>
    <KfPageHeader
      title="用户与权限"
      description="按 ERP 角色和部门管理业务访问范围，控制商品、报价、订单池、库存、审批和系统配置等敏感操作。"
    >
      <el-button :icon="Key">角色模板</el-button>
      <el-button type="primary" :icon="UserFilled" @click="userVisible = true">新增用户</el-button>
    </KfPageHeader>

    <section class="permission-layout">
      <div class="user-panel">
        <KfListFilterBar @reset="resetFilters">
          <el-input v-model="keyword" placeholder="搜索用户或部门" :prefix-icon="Search" clearable />
          <el-select v-model="role" placeholder="角色">
            <el-option label="全部角色" value="all" />
            <el-option label="管理员" value="管理员" />
            <el-option label="业务员" value="业务员" />
            <el-option label="计划员" value="计划员" />
            <el-option label="仓管员" value="仓管员" />
            <el-option label="只读用户" value="只读用户" />
          </el-select>
        </KfListFilterBar>

        <KfPaginatedTable :data="filteredUsers" class="user-table">
          <el-table-column prop="name" label="用户" min-width="180">
            <template #default="{ row }">
              <div class="person-cell">
                <span class="avatar">{{ row.name.slice(0, 1) }}</span>
                <div>
                  <strong>{{ row.name }}</strong>
                  <small>{{ row.account }}</small>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="department" label="部门" width="120" />
          <el-table-column prop="role" label="角色" width="140" />
          <el-table-column label="可访问范围" min-width="220">
            <template #default="{ row }">
              <div class="access-tags">
                <el-tag v-for="item in getRoleAccess(row.role)" :key="item" size="small" effect="light">{{ item }}</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-tag :type="row.status === 'enabled' ? 'success' : 'info'" effect="light">
                {{ row.status === 'enabled' ? '启用' : '禁用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="lastActive" label="最近活跃" width="120" />
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary">编辑</el-button>
              <el-button link @click="toggleUserStatus(row)">
                {{ row.status === 'enabled' ? '禁用' : '启用' }}
              </el-button>
            </template>
          </el-table-column>
        </KfPaginatedTable>
      </div>

      <aside class="role-panel">
        <div class="panel-title">
          <h2>权限矩阵</h2>
          <span>ERP MVP 固定角色权限</span>
        </div>
        <div class="matrix-list">
          <article v-for="item in roleMatrix" :key="item.role" class="matrix-card">
            <strong>{{ item.role }}</strong>
            <div class="switch-grid">
              <label>
                <span>商品</span>
                <el-switch v-model="item.product" />
              </label>
              <label>
                <span>报价</span>
                <el-switch v-model="item.quote" />
              </label>
              <label>
                <span>订单池</span>
                <el-switch v-model="item.orderPool" />
              </label>
              <label>
                <span>库存</span>
                <el-switch v-model="item.inventory" />
              </label>
              <label>
                <span>审批</span>
                <el-switch v-model="item.approval" />
              </label>
              <label>
                <span>设置</span>
                <el-switch v-model="item.settings" />
              </label>
            </div>
          </article>
        </div>
      </aside>
    </section>

    <el-dialog v-model="userVisible" title="新增用户" width="540px">
      <el-form label-width="92px">
        <el-form-item label="姓名">
          <el-input placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input placeholder="name@example.com" />
        </el-form-item>
        <el-form-item label="部门">
          <el-select style="width: 100%" placeholder="选择部门">
            <el-option label="数字化部" value="digital" />
            <el-option label="销售部" value="sales" />
            <el-option label="PMC" value="pmc" />
            <el-option label="仓储部" value="warehouse" />
            <el-option label="财务部" value="finance" />
          </el-select>
        </el-form-item>
        <el-form-item label="角色">
          <el-radio-group>
            <el-radio label="管理员" />
            <el-radio label="业务员" />
            <el-radio label="计划员" />
            <el-radio label="仓管员" />
            <el-radio label="只读用户" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="模块范围">
          <el-checkbox-group>
            <el-checkbox label="商品资料" />
            <el-checkbox label="报价单" />
            <el-checkbox label="订单池" />
            <el-checkbox label="库存台账" />
            <el-checkbox label="审批规则" />
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userVisible = false">取消</el-button>
        <el-button type="primary" @click="userVisible = false">保存用户</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, reactive, ref } from 'vue'
import { Key, Search, UserFilled } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import { erpSettingRoleMatrix, erpSettingUsers } from '@/components/knowflow/mock/knowflow.js'

const clone = value => JSON.parse(JSON.stringify(value))

const keyword = ref('')
const role = ref('all')
const userVisible = ref(false)
const localUsers = reactive(clone(erpSettingUsers))
const roleMatrix = reactive(clone(erpSettingRoleMatrix))

const filteredUsers = computed(() => {
  const text = keyword.value.trim()
  return localUsers
    .filter(item => role.value === 'all' || item.role === role.value)
    .filter(item => !text || `${item.name}${item.account}${item.department}`.includes(text))
})

function resetFilters() {
  keyword.value = ''
  role.value = 'all'
}

function getRoleAccess(roleName) {
  const matrix = roleMatrix.find(item => item.role === roleName)
  if (!matrix) return ['只读']

  return [
    matrix.product && '商品',
    matrix.quote && '报价',
    matrix.orderPool && '订单池',
    matrix.inventory && '库存',
    matrix.approval && '审批',
    matrix.settings && '设置'
  ].filter(Boolean)
}

function toggleUserStatus(row) {
  row.status = row.status === 'enabled' ? 'disabled' : 'enabled'
}
</script>

<style scoped>
.permission-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 18px;
}

.user-panel,
.role-panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.user-panel {
  padding: 14px;
}

.panel-toolbar {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 180px;
  gap: 12px;
  margin-bottom: 14px;
}

.user-table {
  width: 100%;
}

.person-cell {
  display: flex;
  gap: 10px;
  align-items: center;
}

.avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  color: #fff;
  font-weight: 700;
  border-radius: 50%;
  background: #0f766e;
}

.person-cell strong,
.person-cell small {
  display: block;
}

.person-cell strong {
  color: #172033;
}

.person-cell small {
  margin-top: 4px;
  color: #64748b;
}

.access-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.role-panel {
  padding: 18px;
}

.panel-title {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 14px;
}

.panel-title h2 {
  margin: 0;
  color: #172033;
  font-size: 18px;
}

.panel-title span {
  color: #64748b;
  font-size: 12px;
}

.matrix-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.matrix-card {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.matrix-card strong {
  display: block;
  margin-bottom: 12px;
  color: #172033;
}

.switch-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.switch-grid label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #475569;
  font-size: 13px;
}

@media (max-width: 1120px) {
  .permission-layout,
  .panel-toolbar {
    grid-template-columns: 1fr;
  }
}
</style>
