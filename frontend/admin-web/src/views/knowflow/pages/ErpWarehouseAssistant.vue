<template>
  <div class="warehouse-page">
    <header class="warehouse-header">
      <div>
        <span class="eyebrow">ERP / 库存管理</span>
        <h1>AI 库存台账</h1>
        <p>查询库存余额、诊断异常、生成补货建议、创建任务草稿、跟踪正式任务和审计轨迹。</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" :loading="loading" @click="reload">刷新</el-button>
        <el-button :icon="MagicStick" plain @click="router.push('/knowflow/erp-ai/warehouse')">AI 控制台</el-button>
        <el-button plain :icon="List" @click="router.push('/knowflow/erp/inventory-transactions')">库存流水</el-button>
        <el-button type="primary" :icon="Plus" @click="createQuickDraft">新建盘点草稿</el-button>
      </div>
    </header>

    <div class="warehouse-shell">
      <main class="warehouse-main">
        <section class="toolbar-panel">
          <div class="view-tabs">
            <button
              v-for="tab in tabs"
              :key="tab.value"
              :class="{ active: activeTab === tab.value }"
              @click="activeTab = tab.value"
            >
              <el-icon><component :is="tab.icon" /></el-icon>
              <span>{{ tab.label }}</span>
            </button>
          </div>
          <div class="filter-row">
            <el-input
              v-model="query.keyword"
              placeholder="搜索商品、库位、批次"
              clearable
              @keyup.enter="loadInventory"
              @clear="loadInventory"
            />
            <el-select v-model="query.warehouseCode" placeholder="仓库" clearable @change="loadInventory">
              <el-option
                v-for="warehouse in dashboard.warehouses"
                :key="warehouse.warehouseCode"
                :label="warehouse.warehouseName"
                :value="warehouse.warehouseCode"
              />
            </el-select>
            <el-input
              v-model="query.locationCode"
              placeholder="库位"
              clearable
              @keyup.enter="loadInventory"
              @clear="loadInventory"
            />
            <el-select v-model="query.status" placeholder="状态" clearable @change="loadInventory">
              <el-option label="可用" value="available" />
              <el-option label="已预留" value="reserved" />
              <el-option label="短缺" value="shortage" />
              <el-option label="待检" value="inspection" />
              <el-option label="冻结" value="frozen" />
            </el-select>
            <el-button type="primary" :loading="inventoryLoading" @click="loadInventory">查询</el-button>
          </div>
        </section>

        <section v-if="activeTab === 'dashboard'" class="dashboard-grid">
          <div class="panel">
            <div class="panel-title">
              <strong>关键异常</strong>
              <span>来自库存余额和仓储规则</span>
            </div>
            <div class="risk-list">
              <article v-for="item in dashboard.criticalAnomalies" :key="item.anomalyNo" :class="item.severity">
                <div>
                  <strong>{{ item.title }}</strong>
                  <span>{{ item.impact }}</span>
                </div>
                <el-button link type="primary" @click="diagnose(item)">诊断</el-button>
              </article>
            </div>
          </div>

          <div class="panel">
            <div class="panel-title">
              <strong>补货建议</strong>
              <span>短缺、预留和冻结库存综合判断</span>
            </div>
            <div class="replenishment-list">
              <article v-for="item in replenishmentSuggestions" :key="item.suggestionNo">
                <div>
                  <strong>{{ item.itemName }}</strong>
                  <span>{{ item.reason }}</span>
                </div>
                <el-tag :type="item.priority === 'high' ? 'danger' : 'warning'" effect="light">{{ priorityText(item.priority) }}</el-tag>
              </article>
            </div>
          </div>
        </section>

        <section v-if="activeTab === 'inventory'" class="table-panel">
          <el-table :data="inventory.records" v-loading="inventoryLoading" height="500" size="small" border>
            <el-table-column prop="itemCode" label="商品编码" width="120" fixed />
            <el-table-column prop="itemName" label="商品名称" min-width="150" show-overflow-tooltip />
            <el-table-column prop="spec" label="规格" min-width="140" show-overflow-tooltip />
            <el-table-column prop="warehouseName" label="仓库" min-width="130" />
            <el-table-column prop="locationCode" label="库位" width="110" />
            <el-table-column prop="lotNo" label="批次" min-width="130" />
            <el-table-column prop="status" label="状态" width="105">
              <template #default="{ row }">
                <el-tag :type="inventoryStatusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="onHandQty" label="账面库存" width="95" />
            <el-table-column prop="frozenQty" label="冻结" width="95" />
            <el-table-column prop="reservedQty" label="预留" width="95" />
            <el-table-column prop="availableQty" label="可用" width="95" />
            <el-table-column prop="shelfLifeDays" label="保质期" width="95" />
            <el-table-column prop="stockAgeDays" label="库龄" width="80" />
            <el-table-column prop="sourceDocument" label="来源单据" min-width="140" />
            <el-table-column label="操作" width="230" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="askInventory(row)">问 AI</el-button>
                <el-button link type="primary" @click="createInventoryCount(row)">盘点</el-button>
                <el-button link type="warning" @click="createAdjustment(row)">调整</el-button>
                <el-button link type="primary" @click="openTransactions(row)">流水</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeTab === 'anomalies'" class="table-panel">
          <el-table :data="anomalies" v-loading="loading" height="500" size="small" border>
            <el-table-column prop="anomalyNo" label="异常编号" min-width="145" fixed />
            <el-table-column prop="title" label="异常" min-width="180" show-overflow-tooltip />
            <el-table-column prop="severity" label="级别" width="90">
              <template #default="{ row }">
                <el-tag :type="severityType(row.severity)" effect="light">{{ severityText(row.severity) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="itemCode" label="商品" width="110" />
            <el-table-column prop="warehouseName" label="仓库" width="130" />
            <el-table-column prop="impact" label="影响" min-width="220" show-overflow-tooltip />
            <el-table-column prop="explanation" label="说明" min-width="260" show-overflow-tooltip />
            <el-table-column prop="suggestedAction" label="建议动作" min-width="220" show-overflow-tooltip />
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="diagnose(row)">诊断</el-button>
                <el-button link type="danger" :disabled="row.status === 'closed'" @click="closeAnomaly(row)">关闭</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeTab === 'replenishment'" class="table-panel">
          <el-table :data="replenishmentSuggestions" v-loading="loading" height="500" size="small" border>
            <el-table-column prop="suggestionNo" label="建议编号" min-width="145" fixed />
            <el-table-column prop="itemCode" label="商品编码" width="120" />
            <el-table-column prop="itemName" label="商品名称" min-width="150" />
            <el-table-column prop="warehouseName" label="仓库" width="140" />
            <el-table-column prop="availableQty" label="可用" width="95" />
            <el-table-column prop="safetyStock" label="安全库存" width="95" />
            <el-table-column prop="suggestedQty" label="建议数" width="95" />
            <el-table-column prop="reason" label="原因" min-width="260" show-overflow-tooltip />
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="createReplenishmentDraft(row)">生成草稿</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeTab === 'tasks'" class="task-workbench">
          <div class="task-lane">
            <div class="panel-title">
              <strong>AI 建议任务</strong>
              <span>AI 建议保持只读，主管确认后才转为可执行任务</span>
              <el-button size="small" :loading="loading" @click="reloadTaskFlow">刷新</el-button>
            </div>
            <el-table :data="taskDrafts" v-loading="loading" height="260" size="small" border>
              <el-table-column prop="draftNo" label="草稿编号" min-width="160" fixed />
              <el-table-column prop="taskType" label="类型" width="125">
                <template #default="{ row }">{{ taskTypeText(row.taskType) }}</template>
              </el-table-column>
              <el-table-column prop="title" label="标题" min-width="190" show-overflow-tooltip />
              <el-table-column prop="priority" label="优先级" width="95">
                <template #default="{ row }">
                  <el-tag :type="row.priority === 'high' ? 'danger' : 'warning'" effect="light">{{ priorityText(row.priority) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="115">
                <template #default="{ row }">
                  <el-tag :type="draftStatusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="target" label="目标" min-width="150" show-overflow-tooltip />
              <el-table-column prop="suggestion" label="建议" min-width="260" show-overflow-tooltip />
              <el-table-column prop="createdAt" label="创建时间" width="145" />
              <el-table-column label="操作" width="120" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" :disabled="!canConfirmDraft(row)" @click="confirmDraft(row)">确认</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <div class="task-lane">
            <div class="panel-title">
              <strong>可执行任务</strong>
              <span>已确认任务可开始、完成、取消、查看明细并追溯流水</span>
            </div>
            <el-table :data="warehouseTasks" v-loading="loading" height="360" size="small" border>
              <el-table-column prop="taskNo" label="任务编号" min-width="175" fixed />
              <el-table-column prop="sourceDraftNo" label="来源草稿" min-width="155" />
              <el-table-column prop="taskType" label="类型" width="125">
                <template #default="{ row }">{{ taskTypeText(row.taskType) }}</template>
              </el-table-column>
              <el-table-column prop="title" label="标题" min-width="190" show-overflow-tooltip />
              <el-table-column prop="priority" label="优先级" width="95">
                <template #default="{ row }">
                  <el-tag :type="row.priority === 'high' ? 'danger' : 'warning'" effect="light">{{ priorityText(row.priority) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="120">
                <template #default="{ row }">
                  <el-tag :type="taskStatusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="target" label="目标" min-width="160" show-overflow-tooltip />
              <el-table-column prop="assigneeName" label="执行人" width="140" />
              <el-table-column prop="confirmedBy" label="确认人" width="135" />
              <el-table-column prop="confirmedAt" label="确认时间" width="145" />
              <el-table-column prop="startedAt" label="开始时间" width="145" />
              <el-table-column prop="completedAt" label="完成时间" width="145" />
              <el-table-column label="操作" width="310" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openTaskDetail(row)">明细</el-button>
                  <el-button link type="primary" :disabled="row.status !== 'confirmed'" @click="startTask(row)">开始</el-button>
                  <el-button link type="success" :disabled="row.status !== 'processing'" @click="completeTask(row)">完成</el-button>
                  <el-button link type="danger" :disabled="['completed', 'cancelled'].includes(row.status)" @click="cancelTask(row)">取消</el-button>
                  <el-button link type="primary" @click="openTaskTransactions(row)">流水</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </section>

        <section v-if="activeTab === 'inbound'" class="table-panel">
          <div class="panel-title">
            <strong>生产入库</strong>
            <span>收货、质检、上架推荐，以及任务完成后的库存增加</span>
            <el-button type="primary" size="small" @click="createInboundSample">新建示例</el-button>
          </div>
          <el-table :data="inboundOrders" v-loading="loading" height="500" size="small" border>
            <el-table-column prop="inboundNo" label="入库单号" min-width="165" fixed />
            <el-table-column prop="supplierName" label="供应商" min-width="150" show-overflow-tooltip />
            <el-table-column prop="warehouseName" label="仓库" min-width="135" />
            <el-table-column prop="status" label="状态" width="145">
              <template #default="{ row }">
                <el-tag effect="light">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="totalQty" label="总数" width="90" />
            <el-table-column prop="receivedQty" label="已收" width="100" />
            <el-table-column prop="acceptedQty" label="合格" width="100" />
            <el-table-column prop="rejectedQty" label="不合格" width="100" />
            <el-table-column label="操作" width="280" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :disabled="row.status !== 'created'" @click="receiveInbound(row)">收货</el-button>
                <el-button link type="warning" :disabled="row.status !== 'received'" @click="qualityInbound(row)">质检</el-button>
                <el-button link type="primary" :disabled="!['received', 'quality_passed', 'quality_hold'].includes(row.status)" @click="putawayInbound(row)">上架</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeTab === 'outbound'" class="table-panel">
          <div class="panel-title">
            <strong>生产出库</strong>
            <span>可用量检查、库存分配、拣货推荐和发货扣减</span>
            <el-button type="primary" size="small" @click="createOutboundSample">新建示例</el-button>
          </div>
          <el-table :data="outboundOrders" v-loading="loading" height="500" size="small" border>
            <el-table-column prop="outboundNo" label="出库单号" min-width="165" fixed />
            <el-table-column prop="customerName" label="客户" min-width="150" show-overflow-tooltip />
            <el-table-column prop="warehouseName" label="仓库" min-width="135" />
            <el-table-column prop="status" label="状态" width="145">
              <template #default="{ row }">
                <el-tag effect="light">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="totalQty" label="总数" width="90" />
            <el-table-column prop="allocatedQty" label="已分配" width="105" />
            <el-table-column prop="shippedQty" label="已发货" width="95" />
            <el-table-column label="操作" width="350" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="checkOutbound(row)">检查</el-button>
                <el-button link type="warning" :disabled="!['created', 'partial_allocated'].includes(row.status)" @click="allocateOutbound(row)">分配</el-button>
                <el-button link type="primary" :disabled="!['allocated', 'partial_allocated'].includes(row.status)" @click="pickingOutbound(row)">拣货</el-button>
                <el-button link type="success" :disabled="!['allocated', 'partial_allocated'].includes(row.status)" @click="shipOutbound(row)">发货</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeTab === 'productionOps'" class="production-grid">
          <div class="table-panel">
            <div class="panel-title">
              <strong>异常扫描记录</strong>
              <span>低库存、呆滞、临期、冻结和负库存的定时与手动规则</span>
              <el-button type="primary" size="small" @click="runScan">立即扫描</el-button>
            </div>
            <el-table :data="anomalyScans" height="240" size="small" border>
              <el-table-column prop="runNo" label="扫描编号" min-width="165" />
              <el-table-column prop="triggerType" label="触发方式" width="95">
                <template #default="{ row }">{{ triggerTypeText(row.triggerType) }}</template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="90">
                <template #default="{ row }">{{ statusText(row.status) }}</template>
              </el-table-column>
              <el-table-column prop="scannedCount" label="扫描数" width="90" />
              <el-table-column prop="generatedCount" label="新生成" width="100" />
              <el-table-column prop="updatedCount" label="已更新" width="90" />
            </el-table>
          </div>

          <div class="table-panel">
            <div class="panel-title">
              <strong>审批记录</strong>
              <span>库存调整在变更余额前需要审批</span>
            </div>
            <el-table :data="approvals" height="240" size="small" border>
              <el-table-column prop="approvalNo" label="审批编号" min-width="160" />
              <el-table-column prop="bizType" label="业务类型" width="140">
                <template #default="{ row }">{{ sourceBizTypeText(row.bizType) }}</template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="100">
                <template #default="{ row }">{{ statusText(row.status) }}</template>
              </el-table-column>
              <el-table-column prop="riskLevel" label="风险" width="90">
                <template #default="{ row }">{{ priorityText(row.riskLevel) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="150" fixed="right">
                <template #default="{ row }">
                  <el-button link type="success" :disabled="row.status !== 'pending'" @click="decideApproval(row, 'approved')">通过</el-button>
                  <el-button link type="danger" :disabled="row.status !== 'pending'" @click="decideApproval(row, 'rejected')">驳回</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <div class="table-panel">
            <div class="panel-title">
              <strong>AI 质量</strong>
              <span>可追溯建议、采纳、驳回和执行指标</span>
            </div>
            <div class="ai-metrics">
              <article>
                <span>总数</span>
                <strong>{{ aiMetrics.totalActions || 0 }}</strong>
              </article>
              <article>
                <span>已采纳</span>
                <strong>{{ aiMetrics.adopted || 0 }}</strong>
              </article>
              <article>
                <span>已驳回</span>
                <strong>{{ aiMetrics.rejected || 0 }}</strong>
              </article>
              <article>
                <span>采纳率</span>
                <strong>{{ aiMetrics.adoptionRate || 0 }}%</strong>
              </article>
            </div>
            <el-table :data="aiActions" height="260" size="small" border>
              <el-table-column prop="actionNo" label="动作编号" min-width="160" />
              <el-table-column prop="actionType" label="类型" min-width="140">
                <template #default="{ row }">{{ taskTypeText(row.actionType) }}</template>
              </el-table-column>
              <el-table-column prop="riskLevel" label="风险" width="90">
                <template #default="{ row }">{{ priorityText(row.riskLevel) }}</template>
              </el-table-column>
              <el-table-column prop="responseSummary" label="摘要" min-width="220" show-overflow-tooltip />
              <el-table-column label="反馈" width="165" fixed="right">
                <template #default="{ row }">
                  <el-button link type="success" @click="feedbackAi(row, 'adopted')">采纳</el-button>
                  <el-button link type="danger" @click="feedbackAi(row, 'rejected')">驳回</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </section>

        <section v-if="activeTab === 'counts'" class="count-workbench">
          <div class="table-panel count-plan-panel">
            <div class="panel-title">
              <strong>盘点计划</strong>
              <span>循环盘点、盲盘、复盘阈值、调整审批和最终报告</span>
              <el-button type="primary" size="small" @click="createCountPlanSample">新建计划</el-button>
            </div>
            <el-table :data="countPlans" v-loading="loading" height="270" size="small" border @row-click="selectCountPlan">
              <el-table-column prop="planNo" label="计划编号" min-width="160" fixed />
              <el-table-column prop="planName" label="名称" min-width="200" show-overflow-tooltip />
              <el-table-column prop="warehouseName" label="仓库" min-width="135" />
              <el-table-column prop="countType" label="类型" width="120">
                <template #default="{ row }">{{ taskTypeText(row.countType) }}</template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="130">
                <template #default="{ row }">
                  <el-tag effect="light">{{ statusText(row.status) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="380" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" :disabled="row.status !== 'draft'" @click.stop="publishCount(row)">发布</el-button>
                  <el-button link type="warning" @click.stop="analyzeCount(row)">分析</el-button>
                  <el-button link type="primary" @click.stop="createCountApprovals(row)">调整</el-button>
                  <el-button link type="success" @click.stop="completeCount(row)">完成</el-button>
                  <el-button link type="primary" @click.stop="loadCountReport(row.planNo)">报告</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <div class="table-panel">
            <div class="panel-title">
              <strong>盘点任务</strong>
              <span>开始、提交盲盘、触发复盘，并把差异推入审批</span>
            </div>
            <el-table :data="countTasks" height="270" size="small" border>
              <el-table-column prop="taskNo" label="任务编号" min-width="175" fixed />
              <el-table-column prop="planNo" label="计划" min-width="145" />
              <el-table-column prop="locationCode" label="库位" width="115" />
              <el-table-column prop="status" label="状态" width="135">
                <template #default="{ row }">{{ statusText(row.status) }}</template>
              </el-table-column>
              <el-table-column prop="lineCount" label="行数" width="80" />
              <el-table-column prop="varianceCount" label="差异" width="95" />
              <el-table-column label="操作" width="300" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" :disabled="!['released', 'recount_pending'].includes(row.status)" @click="startCount(row)">开始</el-button>
                  <el-button link type="success" :disabled="!['released', 'counting'].includes(row.status)" @click="submitCount(row, 'none')">无差异</el-button>
                  <el-button link type="warning" :disabled="!['released', 'counting'].includes(row.status)" @click="submitCount(row, 'loss')">盘亏</el-button>
                  <el-button link type="primary" :disabled="!['recount_pending', 'recounting'].includes(row.status)" @click="submitRecount(row)">复盘</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <div class="table-panel">
            <div class="panel-title">
              <strong>盘点报告</strong>
              <span>{{ selectedCountPlanNo || '选择计划查看差异和调整进度' }}</span>
            </div>
            <div class="ai-metrics">
              <article>
                <span>行数</span>
                <strong>{{ countReport.lineCount || 0 }}</strong>
              </article>
              <article>
                <span>差异</span>
                <strong>{{ countReport.varianceCount || 0 }}</strong>
              </article>
              <article>
                <span>复盘</span>
                <strong>{{ countReport.recountPending || 0 }}</strong>
              </article>
              <article>
                <span>已调整</span>
                <strong>{{ countReport.adjustedCount || 0 }}</strong>
              </article>
            </div>
            <el-table :data="countReport.riskDistribution || []" height="155" size="small" border>
              <el-table-column prop="riskLevel" label="风险">
                <template #default="{ row }">{{ priorityText(row.riskLevel) }}</template>
              </el-table-column>
              <el-table-column prop="count" label="数量" width="100" />
            </el-table>
          </div>

          <div class="table-panel">
            <div class="panel-title">
              <strong>差异原因</strong>
              <span>AI 盘点差异分析使用的原因字典</span>
            </div>
            <el-table :data="countReasons" height="250" size="small" border>
              <el-table-column prop="reasonCode" label="编码" width="150" />
              <el-table-column prop="reasonName" label="原因" width="160" />
              <el-table-column prop="riskLevel" label="风险" width="90">
                <template #default="{ row }">{{ priorityText(row.riskLevel) }}</template>
              </el-table-column>
              <el-table-column prop="description" label="说明" min-width="260" show-overflow-tooltip />
            </el-table>
          </div>
        </section>
      </main>

      <aside class="chat-panel">
        <div class="chat-header">
          <div>
            <strong>AI 动作</strong>
            <span>回答包含来源，动作会先生成草稿。</span>
          </div>
          <el-button :icon="MagicStick" circle @click="sendPreset('哪些商品低于安全库存？')" />
        </div>

        <div class="quick-prompts">
          <button @click="sendPreset('查询 P1001 当前可用库存')">P1001</button>
          <button @click="sendPreset('哪些批次即将到期？')">临期批次</button>
          <button @click="sendPreset('包装材料为什么短缺？')">短缺原因</button>
          <button @click="runPickingDemo">拣货推荐</button>
        </div>

        <div class="chat-messages">
          <article v-for="message in chatMessages" :key="message.id" :class="message.role">
            <strong>{{ message.title }}</strong>
            <p>{{ message.content }}</p>
            <div v-if="message.sources?.length" class="source-list">
              <span v-for="source in message.sources" :key="`${message.id}-${source.refNo}`">
                {{ source.title }} / {{ source.refNo }}
              </span>
            </div>
          </article>
        </div>

        <div class="chat-input">
          <el-input
            v-model="chatText"
            type="textarea"
            :rows="3"
            resize="none"
            placeholder="输入库存、短缺、上架、拣货、盘点或 SOP 问题"
            @keyup.ctrl.enter="sendChat"
          />
          <el-button type="primary" :loading="chatLoading" @click="sendChat">发送</el-button>
        </div>
      </aside>
    </div>

    <el-drawer v-model="transactionDrawerVisible" :title="transactionTitle" size="48%">
      <section v-if="selectedInventoryBalance" class="ledger-summary">
        <article>
          <span>商品</span>
          <strong>{{ selectedInventoryBalance.itemCode }}</strong>
          <small>{{ selectedInventoryBalance.itemName }}</small>
        </article>
        <article>
          <span>仓库 / 库位</span>
          <strong>{{ selectedInventoryBalance.warehouseName }}</strong>
          <small>{{ selectedInventoryBalance.locationCode }} / {{ selectedInventoryBalance.lotNo || '-' }}</small>
        </article>
        <article>
          <span>账面库存</span>
          <strong>{{ selectedInventoryBalance.onHandQty }}</strong>
          <small>冻结 {{ selectedInventoryBalance.frozenQty }} / 预留 {{ selectedInventoryBalance.reservedQty }}</small>
        </article>
        <article>
          <span>可用库存</span>
          <strong>{{ selectedInventoryBalance.availableQty }}</strong>
          <small>公式：账面库存 - 冻结 - 预留</small>
        </article>
      </section>
      <el-table :data="transactionRows" v-loading="transactionLoading" size="small" border>
        <el-table-column prop="transactionNo" label="流水号" min-width="155" />
        <el-table-column prop="transactionType" label="类型" width="130">
          <template #default="{ row }">{{ transactionTypeText(row.transactionType) }}</template>
        </el-table-column>
        <el-table-column prop="itemCode" label="商品" width="110" />
        <el-table-column prop="locationCode" label="库位" width="110" />
        <el-table-column prop="lotNo" label="批次" min-width="120" />
        <el-table-column prop="changeQty" label="变更" width="90" />
        <el-table-column prop="beforeQty" label="变更前" width="90" />
        <el-table-column prop="afterQty" label="变更后" width="90" />
        <el-table-column prop="sourceBizNo" label="来源单据" min-width="150" />
        <el-table-column prop="transactionAt" label="时间" width="150" />
        <el-table-column prop="remark" label="备注" min-width="240" show-overflow-tooltip />
      </el-table>
    </el-drawer>

    <el-dialog v-model="adjustmentDialogVisible" title="库存调整" width="460px">
      <el-form label-position="top">
        <el-form-item label="商品">
          <el-input :model-value="`${adjustmentForm.itemCode} / ${adjustmentForm.itemName}`" disabled />
        </el-form-item>
        <el-form-item label="当前账面库存">
          <el-input :model-value="adjustmentForm.beforeQty" disabled />
        </el-form-item>
        <el-form-item label="调整后账面库存">
          <el-input-number v-model="adjustmentForm.afterQty" :min="0" :precision="4" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="调整原因">
          <el-input
            v-model="adjustmentForm.reason"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="必填。例如：主管确认盘点差异后调整。"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustmentDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="adjustmentLoading" @click="submitMinimalAdjustment">确认并写入流水</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="taskDetailVisible" :title="taskDetailTitle" size="54%">
      <div v-loading="taskDetailLoading" class="task-detail">
        <section v-if="selectedTaskDetail.task" class="task-detail-summary">
          <article>
            <span>状态</span>
            <strong>{{ statusText(selectedTaskDetail.task.status) }}</strong>
          </article>
          <article>
            <span>执行人</span>
            <strong>{{ selectedTaskDetail.task.assigneeName || '-' }}</strong>
          </article>
          <article>
            <span>确认人</span>
            <strong>{{ selectedTaskDetail.task.confirmedBy || '-' }}</strong>
          </article>
          <article>
            <span>完成时间</span>
            <strong>{{ selectedTaskDetail.task.completedAt || '-' }}</strong>
          </article>
        </section>

        <section class="detail-section">
          <div class="panel-title">
            <strong>任务明细</strong>
            <span>计划数量、实际数量、仓库库位和行状态</span>
          </div>
          <el-table :data="selectedTaskDetail.lines" size="small" border>
            <el-table-column prop="lineNo" label="行号" min-width="150" />
            <el-table-column prop="itemCode" label="商品" width="120" />
            <el-table-column prop="itemName" label="名称" min-width="160" show-overflow-tooltip />
            <el-table-column prop="warehouseName" label="仓库" min-width="150" />
            <el-table-column prop="locationCode" label="库位" width="115" />
            <el-table-column prop="lotNo" label="批次" min-width="125" />
            <el-table-column prop="planQty" label="计划数" width="95" />
            <el-table-column prop="actualQty" label="实际数" width="95" />
            <el-table-column prop="lineStatus" label="状态" width="115">
              <template #default="{ row }">{{ statusText(row.lineStatus) }}</template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" min-width="220" show-overflow-tooltip />
          </el-table>
        </section>

        <section class="detail-section">
          <div class="panel-title">
            <strong>审计日志</strong>
            <span>确认、状态流转、执行人变更和完成轨迹</span>
          </div>
          <el-table :data="selectedTaskDetail.audits" size="small" border>
            <el-table-column prop="auditNo" label="审计编号" min-width="170" />
            <el-table-column prop="action" label="动作" width="125">
              <template #default="{ row }">{{ actionText(row.action) }}</template>
            </el-table-column>
            <el-table-column prop="beforeStatus" label="变更前" width="110">
              <template #default="{ row }">{{ statusText(row.beforeStatus) }}</template>
            </el-table-column>
            <el-table-column prop="afterStatus" label="变更后" width="110">
              <template #default="{ row }">{{ statusText(row.afterStatus) }}</template>
            </el-table-column>
            <el-table-column prop="operatorName" label="操作人" width="145" />
            <el-table-column prop="createdAt" label="时间" width="145" />
            <el-table-column prop="remark" label="备注" min-width="240" show-overflow-tooltip />
          </el-table>
        </section>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Box,
  DataAnalysis,
  Finished,
  List,
  MagicStick,
  Plus,
  Refresh,
  Warning
} from '@element-plus/icons-vue'
import {
  adjustInventoryBalance,
  allocateOutboundOrder,
  analyzeInventoryCountVariance,
  cancelWarehouseTask,
  checkOutboundOrderAvailability,
  chatWithWarehouseAssistant,
  closeWarehouseAnomaly,
  completeInventoryCountPlan,
  completeWarehouseTask,
  confirmWarehouseTaskDraft,
  createInboundOrder,
  createInventoryCountAdjustments,
  createInventoryCountPlan,
  createOutboundOrder,
  createWarehouseTaskDraft,
  decideWarehouseApproval,
  diagnoseWarehouseAnomaly,
  feedbackWarehouseAiAction,
  getInboundOrders,
  getInventoryCountPlans,
  getInventoryCountReasons,
  getInventoryCountReport,
  getInventoryCountTasks,
  getInventoryBalanceTransactions,
  getInventoryTransactions,
  getOutboundOrders,
  getWarehouseAiActionMetrics,
  getWarehouseAiActions,
  getWarehouseAnomalies,
  getWarehouseAnomalyScans,
  getWarehouseApprovals,
  getWarehouseDashboard,
  getWarehouseInventory,
  getWarehouseReplenishmentSuggestions,
  getWarehouseTaskDetail,
  getWarehouseTaskDrafts,
  getWarehouseTasks,
  qualityCheckInboundOrder,
  receiveInboundOrder,
  recommendInboundPutaway,
  recommendOutboundPicking,
  recommendWarehousePicking,
  publishInventoryCountPlan,
  runWarehouseAnomalyScan,
  shipOutboundOrder,
  startInventoryCountTask,
  startWarehouseTask,
  submitInventoryCountTask,
  submitInventoryRecountTask
} from '@/api/knowflow/erpWarehouseAssistant.js'

const router = useRouter()
const loading = ref(false)
const inventoryLoading = ref(false)
const chatLoading = ref(false)
const transactionLoading = ref(false)
const transactionDrawerVisible = ref(false)
const transactionRows = ref([])
const transactionTitle = ref('')
const selectedInventoryBalance = ref(null)
const adjustmentDialogVisible = ref(false)
const adjustmentLoading = ref(false)
const taskDetailVisible = ref(false)
const taskDetailLoading = ref(false)
const taskDetailTitle = ref('')
const activeTab = ref('dashboard')
const chatText = ref('')

const dashboard = reactive({
  metrics: [],
  criticalAnomalies: [],
  replenishmentSuggestions: [],
  taskDrafts: [],
  warehouses: []
})
const inventory = reactive({
  records: [],
  total: 0,
  pageNo: 1,
  pageSize: 20
})
const query = reactive({
  keyword: '',
  warehouseCode: '',
  locationCode: '',
  status: '',
  pageNo: 1,
  pageSize: 20
})
const adjustmentForm = reactive({
  balanceId: null,
  itemCode: '',
  itemName: '',
  beforeQty: 0,
  afterQty: 0,
  reason: ''
})
const anomalies = ref([])
const replenishmentSuggestions = ref([])
const taskDrafts = ref([])
const warehouseTasks = ref([])
const selectedTaskDetail = reactive({
  task: null,
  lines: [],
  audits: []
})
const inboundOrders = ref([])
const outboundOrders = ref([])
const anomalyScans = ref([])
const approvals = ref([])
const aiActions = ref([])
const aiMetrics = reactive({})
const countPlans = ref([])
const countTasks = ref([])
const countReasons = ref([])
const selectedCountPlanNo = ref('')
const countReport = reactive({})
const chatMessages = ref([
  {
    id: 1,
    role: 'assistant',
    title: '库存助手已就绪',
    content: '我可以查询库存、解释短缺、推荐上架或拣货，并先生成任务草稿，不会直接改动库存余额。',
    sources: []
  }
])

const phases = [
  { name: '阶段 1', title: '可查询工作台', note: '看板 / 库存 / 异常 / 草稿', state: 'done' },
  { name: '阶段 2', title: '任务闭环', note: '任务确认 / 流水 / 审计轨迹', state: 'done' },
  { name: '阶段 3', title: '库存执行', note: '入库 / 出库 / 余额更新', state: 'done' },
  { name: '阶段 4', title: '盘点强化', note: '盲盘 / 复盘 / 差异审批', state: 'next' }
]

const tabs = [
  { value: 'dashboard', label: '看板', icon: DataAnalysis },
  { value: 'inventory', label: '库存余额', icon: Box },
  { value: 'anomalies', label: '异常', icon: Warning },
  { value: 'replenishment', label: '补货建议', icon: Finished },
  { value: 'tasks', label: '任务', icon: List },
  { value: 'inbound', label: '入库', icon: Plus },
  { value: 'outbound', label: '出库', icon: Finished },
  { value: 'productionOps', label: '生产执行', icon: DataAnalysis },
  { value: 'counts', label: '盘点', icon: List }
]

onMounted(() => {
  reload()
})

async function reload() {
  loading.value = true
  try {
    const [
      dashboardData,
      anomalyData,
      replenishmentData,
      draftData,
      formalTaskData,
      inboundData,
      outboundData,
      scanData,
      approvalData,
      aiActionData,
      aiMetricData,
      countPlanData,
      countTaskData,
      countReasonData
    ] = await Promise.all([
      getWarehouseDashboard(),
      getWarehouseAnomalies({}),
      getWarehouseReplenishmentSuggestions(),
      getWarehouseTaskDrafts(),
      getWarehouseTasks({}),
      getInboundOrders({}),
      getOutboundOrders({}),
      getWarehouseAnomalyScans({}),
      getWarehouseApprovals({}),
      getWarehouseAiActions({ pageSize: 20 }),
      getWarehouseAiActionMetrics(),
      getInventoryCountPlans({}),
      getInventoryCountTasks({}),
      getInventoryCountReasons()
    ])
    Object.assign(dashboard, dashboardData)
    anomalies.value = anomalyData
    replenishmentSuggestions.value = replenishmentData
    taskDrafts.value = draftData
    warehouseTasks.value = formalTaskData
    inboundOrders.value = inboundData
    outboundOrders.value = outboundData
    anomalyScans.value = scanData
    approvals.value = approvalData
    aiActions.value = aiActionData
    Object.assign(aiMetrics, aiMetricData)
    countPlans.value = countPlanData
    countTasks.value = countTaskData
    countReasons.value = countReasonData
    if (countPlanData.length) {
      selectedCountPlanNo.value = selectedCountPlanNo.value || countPlanData[0].planNo
      await loadCountReport(selectedCountPlanNo.value)
    }
    await loadInventory()
  } catch (error) {
    ElMessage.error('库存台账接口暂不可用')
  } finally {
    loading.value = false
  }
}

async function loadInventory() {
  inventoryLoading.value = true
  try {
    const data = await getWarehouseInventory(query)
    Object.assign(inventory, data)
  } catch (error) {
    ElMessage.error('库存查询失败')
  } finally {
    inventoryLoading.value = false
  }
}

async function sendChat() {
  const content = chatText.value.trim()
  if (!content) {
    return
  }
  chatMessages.value.push({ id: Date.now(), role: 'user', title: '我', content, sources: [] })
  chatText.value = ''
  chatLoading.value = true
  try {
    const responses = await chatWithWarehouseAssistant({ message: content })
    appendAiResponses(responses)
    await reloadTaskDrafts()
  } catch (error) {
    ElMessage.error('AI 库存助手调用失败')
  } finally {
    chatLoading.value = false
  }
}

function sendPreset(text) {
  chatText.value = text
  sendChat()
}

function askInventory(row) {
  sendPreset(`查询 ${row.itemCode} 当前可用库存`)
}

async function diagnose(row) {
  chatLoading.value = true
  try {
    const responses = await diagnoseWarehouseAnomaly({ anomalyNo: row.anomalyNo })
    appendAiResponses(responses)
  } catch (error) {
    ElMessage.error('异常诊断失败')
  } finally {
    chatLoading.value = false
  }
}

async function runPickingDemo() {
  chatLoading.value = true
  try {
    const result = await recommendWarehousePicking({
      outboundNo: 'OUT20260501009',
      itemCode: 'P1001',
      requiredQty: 120
    })
    chatMessages.value.push({
      id: Date.now(),
      role: 'assistant',
      title: '拣货推荐',
      content: result.reason,
      sources: result.pickLines.map(line => ({ title: line.locationCode, refNo: line.lotNo }))
    })
    await reloadTaskDrafts()
  } catch (error) {
    ElMessage.error('拣货推荐失败')
  } finally {
    chatLoading.value = false
  }
}

async function createReplenishmentDraft(row) {
  await createDraft({
    taskType: 'replenishment',
    title: `${row.itemName} 补货草稿`,
    priority: row.priority,
    target: row.warehouseName,
    suggestion: `${row.reason} 建议补货数量：${row.suggestedQty}。`,
    itemCode: row.itemCode,
    requiredQty: row.suggestedQty
  })
}

async function createInventoryCount(row) {
  await createDraft({
    taskType: 'cycle_count',
    title: `${row.itemName} 盘点草稿`,
    priority: row.stockAgeDays > 90 ? 'high' : 'medium',
    target: `${row.warehouseName} / ${row.locationCode}`,
    suggestion: `当前库龄 ${row.stockAgeDays} 天。调整前请先盘点该批次。`,
    itemCode: row.itemCode,
    lotNo: row.lotNo,
    requiredQty: row.onHandQty
  })
}

async function createAdjustment(row) {
  adjustmentForm.balanceId = row.id
  adjustmentForm.itemCode = row.itemCode
  adjustmentForm.itemName = row.itemName
  adjustmentForm.beforeQty = Number(row.onHandQty || 0)
  adjustmentForm.afterQty = Number(row.onHandQty || 0)
  adjustmentForm.reason = ''
  adjustmentDialogVisible.value = true
}

async function submitMinimalAdjustment() {
  if (!adjustmentForm.balanceId) {
    return
  }
  if (!adjustmentForm.reason.trim()) {
    ElMessage.warning('请填写调整原因')
    return
  }
  try {
    await ElMessageBox.confirm(
      '确认后将立即更新库存余额，并写入库存调整流水和审计日志。',
      '确认库存调整',
      { type: 'warning' }
    )
    adjustmentLoading.value = true
    const result = await adjustInventoryBalance(adjustmentForm.balanceId, {
      afterQty: adjustmentForm.afterQty,
      reason: adjustmentForm.reason,
      confirmed: true,
      operatorName: '仓库主管'
    })
    ElMessage.success(`库存调整已写入：${result.adjustmentNo}`)
    adjustmentDialogVisible.value = false
    await loadInventory()
    if (selectedInventoryBalance.value?.id === adjustmentForm.balanceId) {
      selectedInventoryBalance.value = result.balance
      await openTransactions(result.balance)
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('库存调整失败')
    }
  } finally {
    adjustmentLoading.value = false
  }
}

async function createQuickDraft() {
  await createDraft({
    taskType: 'cycle_count',
    title: 'AI 推荐盘点草稿',
    priority: 'medium',
    target: '高风险库位',
    suggestion: '优先盘点临期、呆滞和冻结批次。'
  })
}

async function createInboundSample() {
  try {
    await createInboundOrder({
      itemCode: 'MAT-001',
      itemName: '生产用紧固件套包',
      qty: 100,
      lotNo: `LOT${Date.now()}`,
      warehouseCode: 'WH-EAST-RM',
      qualityRequired: true,
      operatorName: '仓库主管'
    })
    ElMessage.success('入库示例已创建')
    await reloadProduction()
  } catch (error) {
    ElMessage.error('入库示例创建失败')
  }
}

async function receiveInbound(row) {
  try {
    await receiveInboundOrder(row.inboundNo, { operatorName: '入库员' })
    ElMessage.success('入库单已收货')
    await reloadProduction()
  } catch (error) {
    ElMessage.error('入库收货失败')
  }
}

async function qualityInbound(row) {
  try {
    await qualityCheckInboundOrder(row.inboundNo, {
      rejectedQty: 0,
      reason: '生产验收示例质检通过。',
      operatorName: '质检员'
    })
    ElMessage.success('质检已完成')
    await reloadProduction()
  } catch (error) {
    ElMessage.error('质检失败')
  }
}

async function putawayInbound(row) {
  try {
    const result = await recommendInboundPutaway(row.inboundNo, { operatorName: '仓库主管' })
    ElMessage.success(`上架草稿已创建：${result.taskDraft?.draftNo}`)
    activeTab.value = 'tasks'
    await reloadTaskDrafts()
    await reloadProduction()
  } catch (error) {
    ElMessage.error('上架推荐失败')
  }
}

async function createOutboundSample() {
  try {
    await createOutboundOrder({
      itemCode: 'P1001',
      itemName: 'M8 不锈钢螺丝',
      qty: 60,
      warehouseCode: 'WH-EAST-FG',
      customerName: '上海示例客户',
      operatorName: '仓库主管'
    })
    ElMessage.success('出库示例已创建')
    await reloadProduction()
  } catch (error) {
    ElMessage.error('出库示例创建失败')
  }
}

async function checkOutbound(row) {
  try {
    const result = await checkOutboundOrderAvailability(row.outboundNo, { operatorName: '仓库主管' })
    ElMessage.success(result.summary || '可用量已检查')
  } catch (error) {
    ElMessage.error('可用量检查失败')
  }
}

async function allocateOutbound(row) {
  try {
    await allocateOutboundOrder(row.outboundNo, { operatorName: '仓库主管' })
    ElMessage.success('出库库存已分配')
    await reloadProduction()
    await loadInventory()
  } catch (error) {
    ElMessage.error('出库分配失败')
  }
}

async function pickingOutbound(row) {
  try {
    const result = await recommendOutboundPicking(row.outboundNo, { operatorName: '仓库主管' })
    ElMessage.success(`拣货草稿已创建：${result.taskDraft?.draftNo}`)
    activeTab.value = 'tasks'
    await reloadTaskDrafts()
  } catch (error) {
    ElMessage.error('拣货推荐失败')
  }
}

async function shipOutbound(row) {
  try {
    await shipOutboundOrder(row.outboundNo, { operatorName: '仓库主管' })
    ElMessage.success('出库已发货，库存已扣减')
    await reloadProduction()
    await loadInventory()
  } catch (error) {
    ElMessage.error('出库发货失败')
  }
}

async function runScan() {
  try {
    await runWarehouseAnomalyScan({ triggerType: 'manual', operatorName: '仓库主管' })
    ElMessage.success('异常扫描已完成')
    await reloadProduction()
    anomalies.value = await getWarehouseAnomalies({})
  } catch (error) {
    ElMessage.error('异常扫描失败')
  }
}

async function closeAnomaly(row) {
  try {
    await closeWarehouseAnomaly(row.anomalyNo, {
      remark: 'Closed after review.',
      operatorName: '仓库主管'
    })
    ElMessage.success('异常已关闭')
    anomalies.value = await getWarehouseAnomalies({})
  } catch (error) {
    ElMessage.error('异常关闭失败')
  }
}

async function decideApproval(row, decision) {
  try {
    await decideWarehouseApproval(row.approvalNo, {
      decision,
      comment: `${decisionText(decision)}，来自库存台账验收页。`,
      operatorName: '仓库审批人'
    })
    ElMessage.success(`审批已${decisionText(decision)}`)
    await reloadProduction()
    await loadInventory()
  } catch (error) {
    ElMessage.error('审批处理失败')
  }
}

async function feedbackAi(row, feedbackType) {
  try {
    await feedbackWarehouseAiAction(row.actionNo, {
      feedbackType,
      executionStatus: feedbackType === 'adopted' ? 'executed' : 'closed',
      operatorName: '仓库主管'
    })
    ElMessage.success(`AI 动作已${feedbackText(feedbackType)}`)
    await reloadProduction()
  } catch (error) {
    ElMessage.error('AI 反馈提交失败')
  }
}

async function createCountPlanSample() {
  try {
    const result = await createInventoryCountPlan({
      planName: `循环盘点 ${new Date().toLocaleString()}`,
      countType: 'cycle_count',
      warehouseCode: query.warehouseCode || 'WH-EAST-FG',
      scopeType: 'warehouse',
      scopeValue: query.warehouseCode || 'WH-EAST-FG',
      blindCount: true,
      recountThresholdQty: 5,
      recountThresholdRate: 5,
      operatorName: '仓库主管'
    })
    selectedCountPlanNo.value = result.plan?.planNo
    ElMessage.success(`盘点计划已创建：${selectedCountPlanNo.value}`)
    activeTab.value = 'counts'
    await reloadCounts()
  } catch (error) {
    ElMessage.error('盘点计划创建失败')
  }
}

async function publishCount(row) {
  try {
    await publishInventoryCountPlan(row.planNo, {
      assigneeName: '仓库操作员',
      operatorName: '仓库主管',
      idempotencyKey: `publish-${row.planNo}`
    })
    ElMessage.success('盘点计划已发布')
    selectedCountPlanNo.value = row.planNo
    await reloadCounts()
  } catch (error) {
    ElMessage.error('盘点计划发布失败')
  }
}

async function startCount(row) {
  try {
    await startInventoryCountTask(row.taskNo, { operatorName: '仓库操作员' })
    ElMessage.success('盘点任务已开始')
    await reloadCounts()
  } catch (error) {
    ElMessage.error('盘点任务开始失败')
  }
}

async function submitCount(row, mode) {
  try {
    await submitInventoryCountTask(row.taskNo, {
      varianceMode: mode,
      varianceQty: mode === 'loss' ? 8 : 0,
      operatorName: '仓库操作员',
      remark: mode === 'loss' ? '验收示例：盲盘确认盘亏差异。' : '验收示例：无差异。'
    })
    ElMessage.success(mode === 'loss' ? '已提交有差异盘点' : '已提交无差异盘点')
    selectedCountPlanNo.value = row.planNo
    await reloadCounts()
  } catch (error) {
    ElMessage.error('盘点提交失败')
  }
}

async function submitRecount(row) {
  try {
    await submitInventoryRecountTask(row.taskNo, {
      varianceMode: 'loss',
      varianceQty: 2,
      operatorName: '仓库主管',
      remark: '验收示例：复盘确认差异在阈值内。'
    })
    ElMessage.success('复盘已提交')
    selectedCountPlanNo.value = row.planNo
    await reloadCounts()
  } catch (error) {
    ElMessage.error('复盘提交失败')
  }
}

async function analyzeCount(row) {
  try {
    await analyzeInventoryCountVariance(row.planNo, { operatorName: '仓库主管' })
    ElMessage.success('AI 差异分析已完成')
    selectedCountPlanNo.value = row.planNo
    await reloadCounts()
    await reloadProduction()
  } catch (error) {
    ElMessage.error('AI 差异分析失败')
  }
}

async function createCountApprovals(row) {
  try {
    const result = await createInventoryCountAdjustments(row.planNo, {
      operatorName: '仓库主管',
      idempotencyKey: `count-adjust-${row.planNo}`
    })
    ElMessage.success(`调整审批已创建：${result.createdApprovals?.length || 0}`)
    selectedCountPlanNo.value = row.planNo
    await reloadCounts()
    await reloadProduction()
  } catch (error) {
    ElMessage.error('盘点调整创建失败')
  }
}

async function completeCount(row) {
  try {
    await completeInventoryCountPlan(row.planNo, { operatorName: '仓库主管' })
    ElMessage.success('盘点计划已完成')
    selectedCountPlanNo.value = row.planNo
    await reloadCounts()
  } catch (error) {
    ElMessage.error('盘点计划仍有待处理差异或审批')
  }
}

async function selectCountPlan(row) {
  selectedCountPlanNo.value = row.planNo
  await loadCountReport(row.planNo)
}

async function loadCountReport(planNo) {
  if (!planNo) {
    return
  }
  try {
    const report = await getInventoryCountReport(planNo)
    Object.keys(countReport).forEach(key => delete countReport[key])
    Object.assign(countReport, report)
  } catch (error) {
    ElMessage.error('盘点报告查询失败')
  }
}

async function createDraft(payload) {
  try {
    const task = await createWarehouseTaskDraft(payload)
    ElMessage.success(`任务草稿已创建：${task.draftNo}`)
    activeTab.value = 'tasks'
    await reloadTaskDrafts()
  } catch (error) {
    ElMessage.error('任务草稿创建失败')
  }
}

async function confirmDraft(task) {
  try {
    const result = await confirmWarehouseTaskDraft(task.draftNo, {
      operatorName: '仓库主管',
      assigneeName: '仓库操作员'
    })
    ElMessage.success(`正式任务已创建：${result.taskNo}`)
    activeTab.value = 'tasks'
    await reloadTaskFlow()
    await openTaskDetail(result)
  } catch (error) {
    ElMessage.error('草稿确认失败')
  }
}

async function startTask(row) {
  await changeTask(row, () => startWarehouseTask(row.taskNo, { operatorName: '仓库操作员' }), '任务已开始')
}

async function completeTask(row) {
  await changeTask(row, () => completeWarehouseTask(row.taskNo, { operatorName: '仓库操作员' }), '任务已完成')
}

async function cancelTask(row) {
  try {
    const { value } = await ElMessageBox.prompt('取消原因', '取消任务', {
      confirmButtonText: '确认取消',
      cancelButtonText: '返回',
      inputValue: '业务不再需要'
    })
    await changeTask(row, () => cancelWarehouseTask(row.taskNo, { operatorName: '仓库操作员', reason: value }), '任务已取消')
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('任务取消失败')
    }
  }
}

async function changeTask(row, action, message) {
  try {
    await action(row)
    ElMessage.success(message)
    await reloadTaskFlow()
    if (taskDetailVisible.value && selectedTaskDetail.task?.taskNo === row.taskNo) {
      await loadTaskDetail(row.taskNo)
    }
  } catch (error) {
    ElMessage.error('任务状态更新失败')
  }
}

async function openTaskDetail(row) {
  taskDetailTitle.value = `${row.taskNo} 任务明细`
  taskDetailVisible.value = true
  await loadTaskDetail(row.taskNo)
}

async function loadTaskDetail(taskNo) {
  taskDetailLoading.value = true
  try {
    const detail = await getWarehouseTaskDetail(taskNo)
    selectedTaskDetail.task = detail.task || null
    selectedTaskDetail.lines = detail.lines || []
    selectedTaskDetail.audits = detail.audits || []
  } catch (error) {
    ElMessage.error('任务明细查询失败')
  } finally {
    taskDetailLoading.value = false
  }
}

async function openTransactions(row) {
  transactionTitle.value = `${row.itemCode} 库存流水`
  selectedInventoryBalance.value = row
  transactionDrawerVisible.value = true
  transactionLoading.value = true
  try {
    const data = await getInventoryBalanceTransactions(row.id, { pageNo: 1, pageSize: 50 })
    transactionRows.value = data.records || []
  } catch (error) {
    ElMessage.error('库存流水查询失败')
  } finally {
    transactionLoading.value = false
  }
}

async function openTaskTransactions(row) {
  transactionTitle.value = `${row.taskNo} 任务流水`
  selectedInventoryBalance.value = null
  transactionDrawerVisible.value = true
  transactionLoading.value = true
  try {
    const data = await getInventoryTransactions({ sourceBizNo: row.taskNo, pageNo: 1, pageSize: 50 })
    transactionRows.value = data.records || []
  } catch (error) {
    ElMessage.error('任务流水查询失败')
  } finally {
    transactionLoading.value = false
  }
}

async function reloadTaskDrafts() {
  taskDrafts.value = await getWarehouseTaskDrafts()
}

async function reloadTasks() {
  warehouseTasks.value = await getWarehouseTasks({})
}

async function reloadTaskFlow() {
  const [draftData, taskData] = await Promise.all([
    getWarehouseTaskDrafts(),
    getWarehouseTasks({})
  ])
  taskDrafts.value = draftData
  warehouseTasks.value = taskData
}

async function reloadProduction() {
  const [inboundData, outboundData, scanData, approvalData, aiActionData, aiMetricData] = await Promise.all([
    getInboundOrders({}),
    getOutboundOrders({}),
    getWarehouseAnomalyScans({}),
    getWarehouseApprovals({}),
    getWarehouseAiActions({ pageSize: 20 }),
    getWarehouseAiActionMetrics()
  ])
  inboundOrders.value = inboundData
  outboundOrders.value = outboundData
  anomalyScans.value = scanData
  approvals.value = approvalData
  aiActions.value = aiActionData
  Object.assign(aiMetrics, aiMetricData)
}

async function reloadCounts() {
  const [planData, taskData, reasonData] = await Promise.all([
    getInventoryCountPlans({}),
    getInventoryCountTasks({}),
    getInventoryCountReasons()
  ])
  countPlans.value = planData
  countTasks.value = taskData
  countReasons.value = reasonData
  if (!selectedCountPlanNo.value && planData.length) {
    selectedCountPlanNo.value = planData[0].planNo
  }
  if (selectedCountPlanNo.value) {
    await loadCountReport(selectedCountPlanNo.value)
  }
}

function appendAiResponses(responses) {
  responses.forEach(response => {
    chatMessages.value.push({
      id: Date.now() + Math.random(),
      role: 'assistant',
      title: response.title,
      content: response.message,
      sources: response.sources || []
    })
  })
}

function inventoryStatusType(status) {
  return {
    available: 'success',
    reserved: 'warning',
    shortage: 'danger',
    inspection: 'warning',
    frozen: 'danger'
  }[status] || 'info'
}

function taskStatusType(status) {
  return {
    confirmed: 'warning',
    processing: 'primary',
    completed: 'success',
    cancelled: 'info'
  }[status] || 'info'
}

function draftStatusType(status) {
  return {
    draft: 'warning',
    open: 'warning',
    confirmed: 'success',
    cancelled: 'info'
  }[status] || 'info'
}

function canConfirmDraft(row) {
  return ['draft', 'open'].includes(row.status)
}

function statusText(status) {
  return {
    available: '可用',
    reserved: '已预留',
    shortage: '短缺',
    inspection: '待检',
    frozen: '冻结',
    draft: '草稿',
    open: '待确认',
    confirmed: '已确认',
    processing: '执行中',
    completed: '已完成',
    cancelled: '已取消',
    created: '已创建',
    received: '已收货',
    quality_passed: '质检通过',
    quality_hold: '质检待处理',
    allocated: '已分配',
    partial_allocated: '部分分配',
    shipped: '已发货',
    pending: '待审批',
    approved: '已通过',
    rejected: '已驳回',
    success: '成功',
    failed: '失败',
    released: '已发布',
    counting: '盘点中',
    submitted: '已提交',
    recount_pending: '待复盘',
    recounting: '复盘中'
  }[status] || status
}

function severityType(severity) {
  return severity === 'danger' ? 'danger' : severity === 'warning' ? 'warning' : 'info'
}

function metricLabel(metric) {
  return {
    skuCount: 'SKU 数量',
    inventoryAmount: '库存金额',
    lowStock: '低库存',
    frozenStock: '冻结库存',
    staleStock: '呆滞库存',
    expiringLots: '临期批次',
    SKU: 'SKU 数量',
    'Inventory Value': '库存金额',
    'Low Stock': '低库存',
    'Frozen Stock': '冻结库存',
    'Slow Moving': '呆滞库存',
    'Expiring Lots': '临期批次'
  }[metric.key] || {
    SKU: 'SKU 数量',
    'Inventory Value': '库存金额',
    'Low Stock': '低库存',
    'Frozen Stock': '冻结库存',
    'Slow Moving': '呆滞库存',
    'Expiring Lots': '临期批次'
  }[metric.label] || metric.label
}

function metricUnit(unit) {
  return {
    items: '项',
    lots: '批',
    CNY: '元'
  }[unit] || unit
}

function metricTrend(metric) {
  return {
    'From inventory balance': '来自库存余额',
    'On hand qty * unit cost': '账面数量 × 单位成本',
    'Open replenishment suggestions': '待处理补货建议',
    'Need quality or release action': '需要质检或解冻处理',
    'Stock age >= 90 days': '库龄 >= 90 天',
    'Shelf life <= 30 days': '保质期 <= 30 天'
  }[metric.trend] || metric.trend
}

function priorityText(priority) {
  return {
    high: '高',
    medium: '中',
    low: '低',
    danger: '高风险',
    warning: '需关注',
    normal: '正常'
  }[priority] || priority || '-'
}

function severityText(severity) {
  return {
    danger: '严重',
    warning: '预警',
    info: '提示'
  }[severity] || severity || '-'
}

function transactionTypeText(type) {
  return {
    inbound_receive: '入库收货',
    inbound_putaway: '入库上架',
    outbound_allocate: '出库分配',
    outbound_ship: '出库发货',
    inventory_adjustment: '库存调整',
    inventory_count: '库存盘点',
    task_confirmed: '任务确认',
    task_started: '任务开始',
    task_completed: '任务完成',
    task_cancelled: '任务取消'
  }[type] || type || '-'
}

function sourceBizTypeText(type) {
  return {
    inbound_order: '入库单',
    outbound_order: '出库单',
    warehouse_task: '仓库任务',
    inventory_adjustment: '库存调整',
    inventory_count: '库存盘点',
    count_plan: '盘点计划',
    count_task: '盘点任务'
  }[type] || type || '-'
}

function taskTypeText(type) {
  return {
    replenishment: '补货',
    cycle_count: '循环盘点',
    count: '盘点',
    putaway: '上架',
    picking: '拣货',
    inbound: '入库',
    outbound: '出库',
    inventory_adjustment: '库存调整',
    anomaly_diagnose: '异常诊断',
    picking_recommend: '拣货推荐'
  }[type] || type || '-'
}

function triggerTypeText(type) {
  return {
    manual: '手动',
    scheduled: '定时',
    system: '系统'
  }[type] || type || '-'
}

function actionText(action) {
  return {
    confirm: '确认',
    confirm_as_task: '转正式任务',
    start: '开始',
    complete: '完成',
    cancel: '取消',
    adjust: '调整',
    minimal_adjust: '快速调整',
    create: '创建',
    receive: '收货',
    quality_check: '质检',
    ship: '发货',
    allocate: '分配'
  }[action] || action || '-'
}

function decisionText(decision) {
  return {
    approved: '通过',
    rejected: '驳回'
  }[decision] || decision
}

function feedbackText(feedbackType) {
  return {
    adopted: '采纳',
    rejected: '驳回'
  }[feedbackType] || feedbackType
}
</script>

<style scoped>
.warehouse-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-width: 0;
  padding-top: 8px;
}

.warehouse-header {
  display: flex;
  gap: 20px;
  align-items: flex-start;
  justify-content: space-between;
  padding: 22px 24px;
  background: #fff;
  border: 1px solid #e1e9f2;
  border-radius: 8px;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.05);
}

.eyebrow {
  display: inline-block;
  margin-bottom: 6px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 760;
}

h1 {
  margin: 0;
  color: #0f172a;
  font-size: 24px;
  letter-spacing: 0;
}

p {
  margin: 7px 0 0;
  color: #64748b;
  line-height: 1.6;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.warehouse-shell {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 14px;
  align-items: start;
}

.warehouse-main,
.chat-panel,
.toolbar-panel,
.panel,
.table-panel,
.task-lane {
  min-width: 0;
  background: #fff;
  border: 1px solid #e1e9f2;
  border-radius: 8px;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.04);
}

.warehouse-main {
  padding: 18px;
}

.toolbar-panel {
  padding: 12px;
  margin-bottom: 12px;
}

.view-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 12px;
}

.view-tabs button {
  display: inline-flex;
  gap: 6px;
  align-items: center;
  min-height: 34px;
  padding: 0 12px;
  color: #475569;
  font-weight: 700;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  cursor: pointer;
}

.view-tabs button.active {
  color: #0f766e;
  background: #ecfeff;
  border-color: #99f6e4;
}

.filter-row {
  display: grid;
  grid-template-columns: minmax(180px, 1fr) 160px 130px 140px auto;
  gap: 10px;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 12px;
}

.panel,
.table-panel {
  padding: 12px;
}

.panel-title {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title strong {
  color: #0f172a;
}

.panel-title span {
  color: #64748b;
  font-size: 12px;
}

.risk-list,
.replenishment-list {
  display: grid;
  gap: 10px;
}

.task-workbench {
  display: grid;
  gap: 12px;
}

.task-lane {
  padding: 12px;
}

.production-grid {
  display: grid;
  gap: 12px;
}

.count-workbench {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr);
  gap: 12px;
}

.count-plan-panel {
  grid-column: 1 / -1;
}

.ai-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 12px;
}

.ai-metrics article {
  min-height: 70px;
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.ai-metrics span {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.ai-metrics strong {
  display: block;
  margin-top: 6px;
  color: #0f172a;
  font-size: 20px;
}

.risk-list article,
.replenishment-list article {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 10px;
  align-items: center;
  min-height: 74px;
  padding: 11px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.risk-list article.danger {
  background: #fef2f2;
  border-color: #fecaca;
}

.risk-list article.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}

.risk-list strong,
.replenishment-list strong {
  display: block;
  color: #0f172a;
}

.risk-list span,
.replenishment-list span {
  display: block;
  margin-top: 5px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}

.chat-panel {
  position: sticky;
  top: 12px;
  display: grid;
  grid-template-rows: auto auto minmax(260px, 1fr) auto;
  gap: 12px;
  max-height: calc(100vh - 40px);
  padding: 14px;
}

.chat-header {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
}

.chat-header strong,
.chat-header span {
  display: block;
}

.chat-header span {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.quick-prompts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.quick-prompts button {
  min-height: 32px;
  color: #475569;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  cursor: pointer;
}

.chat-messages {
  display: grid;
  align-content: start;
  gap: 10px;
  overflow: auto;
}

.chat-messages article {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.chat-messages article.user {
  background: #ecfeff;
  border-color: #99f6e4;
}

.chat-messages strong {
  display: block;
  color: #0f172a;
}

.chat-messages p {
  margin-top: 6px;
  font-size: 13px;
}

.source-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}

.source-list span {
  padding: 2px 6px;
  color: #0f766e;
  font-size: 12px;
  background: #ecfeff;
  border: 1px solid #99f6e4;
  border-radius: 6px;
}

.chat-input {
  display: grid;
  gap: 8px;
}

.task-detail {
  display: grid;
  gap: 16px;
  min-height: 220px;
}

.task-detail-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.task-detail-summary article {
  min-height: 70px;
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.task-detail-summary span {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.task-detail-summary strong {
  display: block;
  margin-top: 6px;
  color: #0f172a;
  font-size: 16px;
  overflow-wrap: anywhere;
}

.ledger-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 12px;
}

.ledger-summary article {
  min-height: 92px;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.ledger-summary span,
.ledger-summary small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.ledger-summary strong {
  display: block;
  margin: 6px 0;
  color: #0f172a;
  font-size: 17px;
  overflow-wrap: anywhere;
}

.detail-section {
  min-width: 0;
}

@media (max-width: 1180px) {
  .warehouse-shell {
    grid-template-columns: 1fr;
  }

  .chat-panel {
    position: static;
  }

  .ledger-summary,
  .task-detail-summary {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
