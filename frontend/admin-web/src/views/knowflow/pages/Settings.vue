<template>
  <div>
    <KfPageHeader
      eyebrow="ERP MVP"
      title="系统设置"
      description="管理 ERP 主线依赖的基础字典、用户权限、审批规则、文件限制与 AI 安全策略。"
    >
      <el-button :icon="Refresh" @click="refreshSettings">刷新</el-button>
      <el-button type="primary" :icon="Check" @click="saveSettings">保存</el-button>
    </KfPageHeader>

    <section class="settings-summary">
      <article v-for="item in summaryCards" :key="item.label">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.note }}</small>
      </article>
    </section>

    <section class="settings-shell">
      <el-tabs v-model="activeTab" class="settings-tabs">
        <el-tab-pane label="基础字典" name="dicts">
          <div class="tab-toolbar">
            <div>
              <h2>基础字典</h2>
              <p>当前字典将被商品资料、报价、订单池和库存模块读取。</p>
            </div>
            <el-button type="primary" :icon="Plus" @click="openDictDialog">新增字典项</el-button>
          </div>

          <div class="dict-layout">
            <aside class="dict-types">
              <button
                v-for="dict in dicts"
                :key="dict.type"
                :class="{ active: activeDictType === dict.type }"
                @click="activeDictType = dict.type"
              >
                <strong>{{ dict.label }}</strong>
                <span>{{ dict.usage }}</span>
              </button>
            </aside>

            <section class="table-panel">
              <div class="panel-heading">
                <div>
                  <h3>{{ activeDict?.label }}</h3>
                  <span>{{ enabledDictCount }} 个启用项</span>
                </div>
                <el-tag type="info" effect="plain">{{ activeDict?.usage }}</el-tag>
              </div>
              <KfPaginatedTable :data="activeDictItems" size="large" empty-text="暂无字典项">
                <el-table-column prop="code" label="编码" width="140" />
                <el-table-column prop="name" label="名称" min-width="160" />
                <el-table-column label="默认" width="100">
                  <template #default="{ row }">
                    <el-tag v-if="row.isDefault" type="success" effect="light">默认</el-tag>
                    <span v-else class="muted">否</span>
                  </template>
                </el-table-column>
                <el-table-column label="状态" width="120">
                  <template #default="{ row }">
                    <el-switch
                      v-model="row.status"
                      active-value="enabled"
                      inactive-value="disabled"
                      @change="recordAudit(`调整字典 ${row.code} 状态`, activeDict.label)"
                    />
                  </template>
                </el-table-column>
                <el-table-column prop="updatedAt" label="更新时间" width="140" />
                <el-table-column label="操作" width="120" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="openDictDialog(row)">编辑</el-button>
                  </template>
                </el-table-column>
              </KfPaginatedTable>
            </section>
          </div>
        </el-tab-pane>

        <el-tab-pane label="用户权限" name="permissions">
          <div class="tab-toolbar">
            <div>
              <h2>用户权限</h2>
              <p>本期固定角色覆盖管理员、业务员、计划员、仓管员和只读用户。</p>
            </div>
            <el-button :icon="User" @click="recordAudit('同步用户权限配置', '用户权限')">同步用户</el-button>
          </div>

          <div class="permission-grid">
            <section class="table-panel">
              <div class="panel-heading">
                <div>
                  <h3>用户列表</h3>
                  <span>{{ enabledUserCount }} 个启用账号</span>
                </div>
              </div>
              <el-table :data="settingUsers" size="large">
                <el-table-column prop="name" label="姓名" min-width="110" />
                <el-table-column prop="account" label="账号" min-width="130" />
                <el-table-column prop="department" label="部门" min-width="120" />
                <el-table-column prop="role" label="角色" min-width="120">
                  <template #default="{ row }">
                    <el-select v-model="row.role" @change="recordAudit(`调整 ${row.name} 角色`, '用户权限')">
                      <el-option v-for="role in roleOptions" :key="role" :label="role" :value="role" />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="状态" width="110">
                  <template #default="{ row }">
                    <el-switch
                      v-model="row.status"
                      active-value="enabled"
                      inactive-value="disabled"
                      @change="recordAudit(`调整 ${row.name} 状态`, '用户权限')"
                    />
                  </template>
                </el-table-column>
                <el-table-column prop="lastActive" label="最近活跃" width="120" />
              </el-table>
            </section>

            <section class="table-panel">
              <div class="panel-heading">
                <div>
                  <h3>角色权限矩阵</h3>
                  <span>最小权限集，不接复杂组织架构</span>
                </div>
              </div>
              <el-table :data="roleMatrix" size="large">
                <el-table-column prop="role" label="角色" min-width="110" fixed />
                <el-table-column label="商品" width="86">
                  <template #default="{ row }">
                    <el-checkbox v-model="row.product" @change="recordAudit(`调整 ${row.role} 商品权限`, '用户权限')" />
                  </template>
                </el-table-column>
                <el-table-column label="报价" width="86">
                  <template #default="{ row }">
                    <el-checkbox v-model="row.quote" @change="recordAudit(`调整 ${row.role} 报价权限`, '用户权限')" />
                  </template>
                </el-table-column>
                <el-table-column label="订单池" width="92">
                  <template #default="{ row }">
                    <el-checkbox v-model="row.orderPool" @change="recordAudit(`调整 ${row.role} 订单池权限`, '用户权限')" />
                  </template>
                </el-table-column>
                <el-table-column label="库存" width="86">
                  <template #default="{ row }">
                    <el-checkbox v-model="row.inventory" @change="recordAudit(`调整 ${row.role} 库存权限`, '用户权限')" />
                  </template>
                </el-table-column>
                <el-table-column label="审批" width="86">
                  <template #default="{ row }">
                    <el-checkbox v-model="row.approval" @change="recordAudit(`调整 ${row.role} 审批权限`, '用户权限')" />
                  </template>
                </el-table-column>
                <el-table-column label="设置" width="86">
                  <template #default="{ row }">
                    <el-checkbox v-model="row.settings" @change="recordAudit(`调整 ${row.role} 设置权限`, '用户权限')" />
                  </template>
                </el-table-column>
              </el-table>
            </section>
          </div>
        </el-tab-pane>

        <el-tab-pane label="审批规则" name="approval">
          <div class="tab-toolbar">
            <div>
              <h2>审批规则</h2>
              <p>低毛利阈值只影响新报价判断，不回溯已提交审批的报价。</p>
            </div>
            <el-tag type="warning" effect="light">关键规则</el-tag>
          </div>

          <section class="approval-panel">
            <div class="rule-card">
              <div class="rule-card__title">
                <div>
                  <h3>{{ lowMarginRule.name }}</h3>
                  <span>报价毛利率低于阈值时进入审批</span>
                </div>
                <el-switch
                  v-model="lowMarginRule.enabled"
                  @change="recordAudit('切换低毛利审批规则', '审批规则')"
                />
              </div>

              <el-form label-width="140px" class="rule-form">
                <el-form-item label="低毛利阈值">
                  <el-input-number
                    v-model="lowMarginRule.threshold"
                    :min="0"
                    :max="80"
                    :step="1"
                    controls-position="right"
                    @change="recordAudit(`调整低毛利阈值为 ${lowMarginRule.threshold}%`, '审批规则')"
                  />
                  <span class="field-suffix">%</span>
                </el-form-item>
                <el-form-item label="审批角色">
                  <el-select
                    v-model="lowMarginRule.approverRoles"
                    multiple
                    collapse-tags
                    collapse-tags-tooltip
                    style="width: 320px"
                    @change="recordAudit('调整低毛利审批角色', '审批规则')"
                  >
                    <el-option v-for="role in approverRoleOptions" :key="role" :label="role" :value="role" />
                  </el-select>
                </el-form-item>
                <el-form-item label="触发条件">
                  <el-alert
                    :title="`报价毛利率 < ${lowMarginRule.threshold}% 时，报价单状态进入待审批。`"
                    type="warning"
                    :closable="false"
                    show-icon
                  />
                </el-form-item>
              </el-form>
            </div>

            <div class="rule-preview">
              <h3>报价样例</h3>
              <div v-for="quote in quoteSamples" :key="quote.id" class="quote-sample">
                <div>
                  <strong>{{ quote.name }}</strong>
                  <span>毛利率 {{ quote.margin }}%</span>
                </div>
                <el-tag :type="quote.margin < lowMarginRule.threshold ? 'danger' : 'success'" effect="light">
                  {{ quote.margin < lowMarginRule.threshold ? '需审批' : '可继续' }}
                </el-tag>
              </div>
            </div>
          </section>
        </el-tab-pane>

        <el-tab-pane label="文件与 AI 安全" name="safety">
          <div class="tab-toolbar">
            <div>
              <h2>文件与 AI 安全</h2>
              <p>上传限制和 AI 写入策略用于控制文件入口、草稿生成和高风险操作确认。</p>
            </div>
            <el-tag :type="systemConfig.aiSafety.highRiskWriteConfirm ? 'success' : 'danger'" effect="light">
              {{ systemConfig.aiSafety.highRiskWriteConfirm ? '人工确认已开启' : '人工确认已关闭' }}
            </el-tag>
          </div>

          <section class="safety-grid">
            <div class="config-card">
              <h3>文件限制</h3>
              <el-form label-width="130px">
                <el-form-item label="单文件大小">
                  <el-input-number
                    v-model="systemConfig.file.maxUploadSizeMb"
                    :min="1"
                    :max="200"
                    controls-position="right"
                    @change="recordAudit(`调整上传大小为 ${systemConfig.file.maxUploadSizeMb}MB`, '文件安全')"
                  />
                  <span class="field-suffix">MB</span>
                </el-form-item>
                <el-form-item label="允许类型">
                  <el-checkbox-group
                    v-model="systemConfig.file.allowedTypes"
                    @change="recordAudit('调整允许上传类型', '文件安全')"
                  >
                    <el-checkbox-button v-for="type in fileTypeOptions" :key="type" :label="type">
                      {{ type.toUpperCase() }}
                    </el-checkbox-button>
                  </el-checkbox-group>
                </el-form-item>
                <el-form-item label="安全校验">
                  <div class="switch-list">
                    <label>
                      <span>病毒扫描</span>
                      <el-switch v-model="systemConfig.file.virusScan" @change="recordAudit('切换病毒扫描', '文件安全')" />
                    </label>
                    <label>
                      <span>拒绝可执行文件</span>
                      <el-switch v-model="systemConfig.file.rejectExecutable" @change="recordAudit('切换可执行文件拦截', '文件安全')" />
                    </label>
                  </div>
                </el-form-item>
              </el-form>
            </div>

            <div class="config-card">
              <h3>AI 安全开关</h3>
              <div class="setting-list">
                <label class="setting-row high-risk">
                  <div>
                    <strong>高风险写入必须人工确认</strong>
                    <span>影响商品、报价、订单池和库存 AI Action。</span>
                  </div>
                  <el-switch
                    v-model="systemConfig.aiSafety.highRiskWriteConfirm"
                    @change="recordAudit('切换高风险 AI 写入人工确认', 'AI 安全')"
                  />
                </label>
                <label class="setting-row">
                  <div>
                    <strong>AI 仅生成草稿</strong>
                    <span>写入前生成待确认草稿，不直接落库。</span>
                  </div>
                  <el-switch v-model="systemConfig.aiSafety.autoCreateDraftOnly" @change="recordAudit('切换 AI 草稿模式', 'AI 安全')" />
                </label>
                <label class="setting-row">
                  <div>
                    <strong>记录 AI Action 日志</strong>
                    <span>保存建议、操作者、确认结果和时间。</span>
                  </div>
                  <el-switch v-model="systemConfig.aiSafety.logAiActions" @change="recordAudit('切换 AI Action 日志', 'AI 安全')" />
                </label>
                <label class="setting-row">
                  <div>
                    <strong>写入建议必须带来源</strong>
                    <span>无来源的建议只允许进入草稿。</span>
                  </div>
                  <el-switch v-model="systemConfig.aiSafety.requireCitationForWrite" @change="recordAudit('切换写入来源要求', 'AI 安全')" />
                </label>
              </div>
            </div>
          </section>
        </el-tab-pane>
      </el-tabs>
    </section>

    <section class="audit-panel">
      <div class="panel-heading">
        <div>
          <h3>设置审计</h3>
          <span>记录本页配置调整、操作人和发生时间</span>
        </div>
      </div>
      <el-table :data="auditLogs" size="small">
        <el-table-column prop="time" label="时间" width="150" />
        <el-table-column prop="operator" label="操作人" width="110" />
        <el-table-column prop="target" label="对象" width="130" />
        <el-table-column prop="action" label="动作" min-width="220" />
      </el-table>
    </section>

    <el-dialog v-model="dictDialogVisible" :title="editingDictItem ? '编辑字典项' : '新增字典项'" width="440px">
      <el-form label-width="86px">
        <el-form-item label="字典类型">
          <el-select v-model="dictForm.type" :disabled="Boolean(editingDictItem)" style="width: 100%">
            <el-option v-for="dict in dicts" :key="dict.type" :label="dict.label" :value="dict.type" />
          </el-select>
        </el-form-item>
        <el-form-item label="编码">
          <el-input v-model.trim="dictForm.code" :disabled="Boolean(editingDictItem)" />
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model.trim="dictForm.name" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="dictForm.status">
            <el-radio-button label="enabled">启用</el-radio-button>
            <el-radio-button label="disabled">禁用</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="默认项">
          <el-switch v-model="dictForm.isDefault" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dictDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitDictItem">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Check, Plus, Refresh, User } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import {
  erpApprovalRules,
  erpSettingAuditLogs,
  erpSettingDicts,
  erpSettingRoleMatrix,
  erpSettingUsers,
  erpSystemConfig
} from '@/components/knowflow/mock/knowflow.js'

const clone = value => JSON.parse(JSON.stringify(value))

const activeTab = ref('dicts')
const activeDictType = ref('unit')
const dictDialogVisible = ref(false)
const editingDictItem = ref(null)

const dicts = reactive(clone(erpSettingDicts))
const settingUsers = reactive(clone(erpSettingUsers))
const roleMatrix = reactive(clone(erpSettingRoleMatrix))
const approvalRules = reactive(clone(erpApprovalRules))
const systemConfig = reactive(clone(erpSystemConfig))
const auditLogs = ref(clone(erpSettingAuditLogs))

const dictForm = reactive({
  type: 'unit',
  code: '',
  name: '',
  status: 'enabled',
  isDefault: false
})

const roleOptions = ['管理员', '业务员', '计划员', '仓管员', '只读用户']
const approverRoleOptions = ['管理员', '业务经理', '财务主管']
const fileTypeOptions = ['pdf', 'docx', 'xlsx', 'csv', 'png', 'jpg']
const quoteSamples = [
  { id: 'Q-240501', name: '标准件批量报价', margin: 24 },
  { id: 'Q-240502', name: '急单让利报价', margin: 12 },
  { id: 'Q-240503', name: '新品试产报价', margin: 18 }
]

const activeDict = computed(() => dicts.find(item => item.type === activeDictType.value))
const activeDictItems = computed(() => activeDict.value?.items || [])
const enabledDictCount = computed(() => activeDictItems.value.filter(item => item.status === 'enabled').length)
const enabledUserCount = computed(() => settingUsers.filter(item => item.status === 'enabled').length)
const lowMarginRule = computed(() => approvalRules.find(item => item.id === 'lowGrossMargin'))

const summaryCards = computed(() => [
  { label: '字典类型', value: dicts.length, note: 'ERP MVP 最小字典' },
  { label: '启用用户', value: enabledUserCount.value, note: '固定角色权限' },
  { label: '低毛利阈值', value: `${lowMarginRule.value.threshold}%`, note: lowMarginRule.value.enabled ? '规则启用' : '规则停用' },
  { label: 'AI 写入确认', value: systemConfig.aiSafety.highRiskWriteConfirm ? '已开启' : '已关闭', note: '高风险动作人工确认' }
])

function openDictDialog(row) {
  editingDictItem.value = row || null
  dictForm.type = activeDictType.value
  dictForm.code = row?.code || ''
  dictForm.name = row?.name || ''
  dictForm.status = row?.status || 'enabled'
  dictForm.isDefault = Boolean(row?.isDefault)
  dictDialogVisible.value = true
}

function submitDictItem() {
  if (!dictForm.code || !dictForm.name) {
    ElMessage.warning('请填写编码和名称')
    return
  }

  const targetDict = dicts.find(item => item.type === dictForm.type)
  if (!targetDict) return

  if (dictForm.isDefault) {
    targetDict.items.forEach(item => {
      item.isDefault = false
    })
  }

  if (editingDictItem.value) {
    Object.assign(editingDictItem.value, {
      name: dictForm.name,
      status: dictForm.status,
      isDefault: dictForm.isDefault,
      updatedAt: '刚刚'
    })
    recordAudit(`编辑字典项 ${dictForm.code}`, targetDict.label)
  } else {
    const exists = targetDict.items.some(item => item.code === dictForm.code)
    if (exists) {
      ElMessage.warning('编码已存在')
      return
    }
    targetDict.items.unshift({
      code: dictForm.code,
      name: dictForm.name,
      status: dictForm.status,
      isDefault: dictForm.isDefault,
      updatedAt: '刚刚'
    })
    activeDictType.value = dictForm.type
    recordAudit(`新增字典项 ${dictForm.code}`, targetDict.label)
  }

  dictDialogVisible.value = false
  ElMessage.success('字典项已更新')
}

function recordAudit(action, target) {
  auditLogs.value.unshift({
    id: Date.now(),
    operator: '谢捷',
    action,
    target,
    time: '刚刚'
  })
}

function refreshSettings() {
  ElMessage.success('系统配置已刷新')
}

function saveSettings() {
  recordAudit('保存 ERP 系统设置', '系统设置')
  ElMessage.success('系统设置已保存')
}
</script>

<style scoped>
.settings-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 14px;
}

.settings-summary article,
.settings-shell,
.audit-panel,
.table-panel,
.config-card,
.rule-card,
.rule-preview {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.settings-summary article {
  padding: 14px 16px;
}

.settings-summary span,
.settings-summary small,
.panel-heading span,
.dict-types span,
.muted,
.setting-row span,
.rule-card__title span,
.quote-sample span,
.tab-toolbar p {
  color: #64748b;
  font-size: 13px;
}

.settings-summary strong {
  display: block;
  margin: 6px 0 4px;
  color: #172033;
  font-size: 24px;
}

.settings-shell,
.audit-panel {
  padding: 16px;
}

.settings-tabs :deep(.el-tabs__header) {
  margin-bottom: 18px;
}

.tab-toolbar,
.panel-heading,
.rule-card__title,
.quote-sample,
.setting-row,
.switch-list label {
  display: flex;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
}

.tab-toolbar {
  margin-bottom: 16px;
}

.tab-toolbar h2,
.panel-heading h3,
.config-card h3,
.rule-card h3,
.rule-preview h3 {
  margin: 0;
  color: #172033;
  font-size: 18px;
}

.tab-toolbar p {
  margin: 6px 0 0;
}

.dict-layout {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  gap: 14px;
}

.dict-types {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.dict-types button {
  display: block;
  width: 100%;
  padding: 14px;
  text-align: left;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
}

.dict-types button.active {
  background: #ecfeff;
  border-color: #67e8f9;
}

.dict-types strong,
.dict-types span {
  display: block;
}

.dict-types strong {
  margin-bottom: 6px;
  color: #172033;
}

.table-panel,
.config-card,
.rule-card,
.rule-preview {
  padding: 16px;
}

.panel-heading {
  margin-bottom: 12px;
}

.permission-grid,
.safety-grid,
.approval-panel {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(360px, 0.72fr);
  gap: 14px;
}

.rule-form {
  margin-top: 18px;
}

.field-suffix {
  margin-left: 8px;
  color: #64748b;
}

.quote-sample {
  padding: 14px 0;
  border-bottom: 1px solid #eef2f7;
}

.quote-sample:last-child {
  border-bottom: 0;
}

.quote-sample strong,
.quote-sample span {
  display: block;
}

.quote-sample strong {
  color: #172033;
}

.quote-sample span {
  margin-top: 5px;
}

.setting-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.setting-row {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.setting-row.high-risk {
  background: #fff7ed;
  border-color: #fed7aa;
}

.setting-row strong,
.setting-row span {
  display: block;
}

.setting-row span {
  margin-top: 5px;
}

.switch-list {
  display: grid;
  width: 100%;
  gap: 10px;
}

.switch-list label {
  padding: 10px 12px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.audit-panel {
  margin-top: 14px;
}

@media (max-width: 1180px) {
  .settings-summary {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dict-layout,
  .permission-grid,
  .safety-grid,
  .approval-panel {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .settings-summary {
    grid-template-columns: 1fr;
  }

  .tab-toolbar,
  .panel-heading,
  .rule-card__title,
  .quote-sample,
  .setting-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
