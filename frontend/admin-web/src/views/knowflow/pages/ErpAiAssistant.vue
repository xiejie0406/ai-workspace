<template>
  <div class="erp-ai-page" :class="{ 'purchase-mode': activeKey === 'purchase' }">
    <input
      ref="productFileInputRef"
      class="hidden-file-input"
      type="file"
      accept=".xlsx,.xls,.csv,.pdf,.ppt,.pptx,.jpg,.jpeg,.png,.webp"
      @change="handleProductFileChange"
    />
    <input
      ref="financeFileInputRef"
      class="hidden-file-input"
      type="file"
      accept=".xlsx,.xls,.csv,.pdf,.jpg,.jpeg,.png"
      @change="handleFinanceFileChange"
    />
    <input
      ref="quoteFileInputRef"
      class="hidden-file-input"
      type="file"
      accept=".xlsx,.xls,.csv,.pdf,.ppt,.pptx,.png,.jpg,.jpeg"
      @change="handleQuoteFileChange"
    />
    <input
      ref="purchaseFileInputRef"
      class="hidden-file-input"
      type="file"
      accept=".xlsx,.xls,.csv,.pdf,.jpg,.jpeg,.png"
      @change="handlePurchaseFileChange"
    />
    <div
      class="assistant-layout"
      :class="{ 'session-collapsed': sessionCollapsed, 'chat-collapsed': chatCollapsed }"
      :style="assistantLayoutStyle"
    >
      <SessionList
        :sessions="sessionState.sessions.value"
        :active-session-id="sessionState.activeSessionId.value"
        :loading="sessionState.loading.value"
        :collapsed="sessionCollapsed"
        :assistant-name="current.name"
        @select="handleSessionSelect"
        @create="handleSessionCreate"
        @rename="handleSessionRename"
        @delete="handleSessionDelete"
        @toggle-collapse="sessionCollapsed = !sessionCollapsed"
      />

      <div
        class="resize-handle"
        role="separator"
        aria-orientation="vertical"
        title="拖拽调整会话列表宽度"
        @mousedown="startResize('session', $event)"
      ></div>

      <main class="workbench">
        <header class="workbench-header">
          <div>
            <span class="eyebrow">{{ current.module }}</span>
            <h1>{{ current.name }}</h1>
            <p>{{ current.description }}</p>
          </div>
          <div class="header-actions">
            <el-tag :type="current.tagType" effect="light">{{ current.status }}</el-tag>
            <el-button v-if="activeKey === 'planning'" :icon="Calendar" plain @click="router.push('/knowflow/erp/planning')">
              订单池
            </el-button>
            <el-button v-if="activeKey === 'planning'" :icon="Finished" plain @click="router.push('/knowflow/erp/material-readiness')">
              齐套检查
            </el-button>
            <el-button v-if="activeKey === 'planning'" :icon="Operation" plain @click="router.push('/knowflow/erp/manufacturing-data')">
              生产资料
            </el-button>
            <el-button v-if="activeKey === 'warehouse'" :icon="Van" plain @click="router.push('/knowflow/erp/warehouse')">
              库存台账
            </el-button>
            <el-button v-if="activeKey === 'warehouse'" :icon="Finished" plain @click="router.push('/knowflow/erp/inventory-transactions')">
              库存流水
            </el-button>
            <el-button v-if="activeKey === 'warehouse'" :icon="Operation" plain @click="router.push('/knowflow/erp/warehouse?mode=adjustment')">
              盘点/调整
            </el-button>
            <el-button v-if="activeKey === 'finance'" :icon="DataAnalysis" plain @click="router.push('/knowflow/erp/finance')">
              财务台账
            </el-button>
            <el-button v-if="activeKey === 'purchase'" :icon="Money" plain @click="router.push('/knowflow/erp/supplier-prices')">
              供应商价格
            </el-button>
            <el-button v-if="activeKey === 'purchase'" :icon="Finished" plain @click="router.push('/knowflow/erp/purchase-orders')">
              采购订单
            </el-button>
            <el-button
              :icon="Upload"
              plain
              :loading="currentUploadLoading"
              @click="triggerUpload"
            >
              {{ current.uploadLabel }}
            </el-button>
          </div>
        </header>

        <AssistantStepCards
          :class="{ 'is-purchase-flow': activeKey === 'purchase' }"
          :steps="workbenchSteps"
          :active-index="activeStepIndex"
          :readonly="activeKey === 'item'"
          @select="handleStepCardSelect"
        />

        <section v-if="mvpWorkflowEntries.length" class="mvp-entry-panel">
          <div class="mvp-entry-head">
            <div>
              <span class="eyebrow">MVP 工作流入口</span>
              <strong>{{ mvpWorkflowTitle }}</strong>
            </div>
            <span>{{ mvpWorkflowHint }}</span>
          </div>
          <div class="mvp-entry-grid">
            <article v-for="entry in mvpWorkflowEntries" :key="entry.route" class="mvp-entry-card">
              <div>
                <strong>{{ entry.title }}</strong>
                <span>{{ entry.desc }}</span>
              </div>
              <el-button size="small" type="primary" plain @click="handleMvpEntry(entry)">
                {{ entry.action }}
              </el-button>
            </article>
          </div>
        </section>

        <section class="stage-card">
          <template v-if="activeKey !== 'item' && activeKey !== 'purchase'">
            <div class="stage-header">
              <div>
                <span class="eyebrow">当前步骤</span>
                <h2>{{ activeStep.title }}</h2>
                <p>{{ activeStep.detail }}</p>
              </div>
              <el-tag :type="activeStep.state === 'warning' ? 'warning' : activeStep.state === 'done' ? 'success' : 'primary'">
                {{ activeStep.stateText }}
              </el-tag>
            </div>

            <div class="metric-grid">
              <article v-for="metric in activeStep.metrics" :key="metric.label" class="metric-card">
                <span>{{ metric.label }}</span>
                <strong>{{ metric.value }}</strong>
                <small>{{ metric.hint }}</small>
              </article>
            </div>
          </template>

          <section v-if="activeKey === 'planning'" class="planning-board">
            <div class="planning-toolbar">
              <el-date-picker
                v-model="planningDateRange"
                type="daterange"
                range-separator="至"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                value-format="YYYY-MM-DD"
                size="small"
              />
              <el-select v-model="planningWorkshop" class="workshop-select" size="small">
                <el-option
                  v-for="workshop in planningWorkshops"
                  :key="workshop.value"
                  :label="workshop.label"
                  :value="workshop.value"
                />
              </el-select>
              <div class="goal-tabs" aria-label="排产目标">
                <button
                  v-for="goal in planningGoals"
                  :key="goal.value"
                  :class="{ active: planningGoal === goal.value }"
                  @click="planningGoal = goal.value"
                >
                  {{ goal.label }}
                </button>
              </div>
            </div>

            <div class="planning-content">
              <section class="gantt-panel">
                <div class="panel-title">
                  <strong>{{ activeStep.ganttTitle }}</strong>
                  <span>{{ activeStep.ganttHint }}</span>
                </div>
                <div class="gantt-scale">
                  <span v-for="tick in ganttTicks" :key="tick">{{ tick }}</span>
                </div>
                <div class="gantt-rows">
                  <div v-for="row in activeStep.ganttRows" :key="row.resource" class="gantt-row">
                    <div class="resource-name">
                      <strong>{{ row.resource }}</strong>
                      <small>{{ row.load }}</small>
                    </div>
                    <div class="timeline">
                      <button
                        v-for="block in row.blocks"
                        :key="block.id"
                        class="gantt-block"
                        :class="block.level"
                        :style="{ left: `${block.left}%`, width: `${block.width}%` }"
                      >
                        <strong>{{ block.title }}</strong>
                        <small>{{ block.time }}</small>
                      </button>
                    </div>
                  </div>
                </div>
              </section>

              <section class="readiness-panel">
                <div class="panel-title">
                  <strong>齐套与瓶颈</strong>
                  <span>{{ activeStep.readinessSummary }}</span>
                </div>
                <div class="readiness-list">
                  <article v-for="item in activeStep.readiness" :key="item.name" class="readiness-item" :class="item.level">
                    <div>
                      <strong>{{ item.name }}</strong>
                      <span>{{ item.detail }}</span>
                    </div>
                    <em>{{ item.status }}</em>
                  </article>
                </div>
                <div class="explain-box">
                  <strong>AI 排程解释</strong>
                  <p>{{ activeStep.explain }}</p>
                </div>
              </section>
            </div>
          </section>

          <section v-if="activeKey === 'quote'" class="quote-board quote-workflow-board">
            <section class="quote-real-workbench quote-workflow-shell">
              <div class="quote-real-head quote-workflow-head">
                <div>
                  <span class="eyebrow">报价任务链</span>
                  <strong>{{ activeStep.title }}：{{ quoteOverview?.quote?.quoteTitle || '上传 RFQ 后自动创建报价草稿' }}</strong>
                  <small>{{ activeStep.detail }}</small>
                </div>
                <div class="quote-real-actions">
                  <el-select
                    v-model="quoteCustomerId"
                    filterable
                    clearable
                    placeholder="选择客户"
                    size="small"
                    class="quote-picker"
                    :disabled="!!quoteOverview?.quote?.id"
                    @change="handleQuoteCustomerChange"
                  >
                    <el-option
                      v-for="customer in quoteCustomers"
                      :key="customer.id"
                      :label="`${customer.customerName} / ${customer.customerLevel || 'B'}`"
                      :value="customer.id"
                    />
                  </el-select>
                  <el-button
                    size="small"
                    plain
                    :disabled="!!quoteOverview?.quote?.id || !quoteCustomerId"
                    @click="initializeQuoteFromSelectedCustomer"
                  >
                    初始化报价
                  </el-button>
                  <el-select
                    v-model="selectedQuoteId"
                    filterable
                    clearable
                    placeholder="选择真实报价单"
                    size="small"
                    class="quote-picker"
                    @change="handleQuoteSelect"
                  >
                    <el-option
                      v-for="quote in quoteList"
                      :key="quote.id"
                      :label="`${quote.quoteNo} / ${quote.customerName || quote.quoteTitle}`"
                      :value="quote.id"
                    />
                  </el-select>
                  <el-button size="small" plain @click="loadQuoteWorkspace">刷新</el-button>
                  <el-button size="small" type="primary" :icon="Plus" @click="openQuoteDrawer">新建报价</el-button>
                </div>
              </div>

              <div class="quote-live-status quote-workflow-metrics">
                <div v-for="metric in quoteWorkflowMetrics" :key="metric.label">
                  <span>{{ metric.label }}</span>
                  <strong>{{ metric.value }}</strong>
                  <small>{{ metric.hint }}</small>
                </div>
              </div>

              <div class="quote-toolbar quote-workflow-controls">
                <div class="quote-customer">
                  <span>客户</span>
                  <strong>{{ quoteOverview?.quote?.customerName || selectedQuoteCustomer?.customerName || '待 RFQ 识别或手动选择' }}</strong>
                  <small>{{ quoteOverview?.quote?.quoteNo || '上传后生成 quote_id' }} / {{ quoteOverview?.quote?.quoteStatus || '准备上传' }}</small>
                </div>
                <div class="toolbar-controls">
                  <div class="control-item">
                    <span>报价策略</span>
                    <el-select v-model="quoteStrategy" class="quote-select" size="small">
                      <el-option v-for="strategy in quoteStrategyOptions" :key="strategy.value" :label="strategy.label" :value="strategy.value" />
                    </el-select>
                  </div>
                  <div class="control-item">
                    <span>币种</span>
                    <el-select v-model="quoteCurrency" class="currency-select" size="small">
                      <el-option label="CNY 人民币" value="CNY" />
                      <el-option label="USD 美元" value="USD" />
                      <el-option label="HKD 港币" value="HKD" />
                    </el-select>
                  </div>
                  <div class="control-item">
                    <span>目标毛利(%)</span>
                    <el-input-number v-model="targetMargin" class="margin-input" size="small" :min="5" :max="60" :step="1" controls-position="right" />
                  </div>
                  <div class="control-item">
                    <span>税费</span>
                    <el-switch v-model="taxIncluded" active-text="含税" inactive-text="未税" inline-prompt />
                  </div>
                </div>
              </div>

              <section class="quote-step-workbench">
                <div class="quote-step-main">
                  <div class="panel-title">
                    <strong>{{ activeStep.tableTitle }}</strong>
                    <span>{{ activeStep.quoteHint }}</span>
                  </div>

                  <template v-if="activeStep.key === 'upload'">
                    <div class="quote-intro-grid">
                      <article v-for="item in quoteIntroCards" :key="item.title" class="quote-intro-card">
                        <strong>{{ item.title }}</strong>
                        <span>{{ item.text }}</span>
                      </article>
                    </div>
                    <div class="quote-upload-empty">
                      <strong>从右侧 AI 对话框上传 RFQ 示例文件</strong>
                      <span>系统会自动创建报价草稿、识别客户和商品，并进入“客户与商品确认”。</span>
                      <el-button type="primary" :icon="Upload" :loading="quoteUploading" @click="triggerUpload">上传询价文件</el-button>
                    </div>
                  </template>

                  <el-table
                    v-else-if="activeStep.key === 'output'"
                    :data="quoteOutputRows"
                    size="small"
                    border
                    class="quote-lines-table"
                    empty-text="报价计算完成后可生成输出包"
                  >
                    <el-table-column prop="name" label="输出项" min-width="160" />
                    <el-table-column prop="purpose" label="用途" min-width="180" />
                    <el-table-column prop="status" label="状态" width="120" />
                    <el-table-column prop="action" label="下一动作" min-width="140" />
                  </el-table>

                  <el-table
                    v-else
                    :data="quoteLines"
                    size="small"
                    border
                    class="quote-lines-table"
                    empty-text="暂无报价明细，请先上传 RFQ 或新增明细"
                  >
                    <el-table-column prop="lineNo" label="#" width="54" />
                    <el-table-column prop="customerItemDesc" label="客户商品描述" min-width="170" show-overflow-tooltip />
                    <el-table-column v-if="activeStep.key === 'confirm'" prop="customerPartNo" label="客户料号" min-width="110" show-overflow-tooltip />
                    <el-table-column v-if="activeStep.key === 'confirm'" prop="productCode" label="ERP 商品" min-width="130" show-overflow-tooltip />
                    <el-table-column v-if="activeStep.key === 'confirm'" prop="productName" label="商品名称" min-width="150" show-overflow-tooltip />
                    <el-table-column v-if="activeStep.key === 'confirm'" prop="specModel" label="规格" min-width="110" show-overflow-tooltip />
                    <el-table-column v-if="activeStep.key === 'confirm'" prop="unit" label="单位" width="76" />
                    <el-table-column v-if="activeStep.key === 'confirm'" label="候选商品" min-width="210">
                      <template #default="{ row }">
                        <el-select
                          v-if="quoteCandidatesByLine[row.id]?.length"
                          size="small"
                          placeholder="选择候选商品"
                          class="candidate-select"
                          @change="candidateId => handleSelectQuoteCandidate(row, candidateId)"
                        >
                          <el-option
                            v-for="candidate in quoteCandidatesByLine[row.id]"
                            :key="candidate.id"
                            :value="candidate.id"
                            :label="`${candidate.productCode || '-'} / ${candidate.score || 0}%`"
                          >
                            <span>{{ candidate.productCode || '-' }} · {{ candidate.productName || '-' }}</span>
                            <small>{{ candidate.matchReason }}</small>
                          </el-option>
                        </el-select>
                        <span v-else class="muted-cell">{{ row.matchStatus === 'matched' ? '已自动匹配' : '暂无候选' }}</span>
                      </template>
                    </el-table-column>
                    <el-table-column v-if="activeStep.key === 'price'" prop="productCode" label="商品" min-width="120" show-overflow-tooltip />
                    <el-table-column v-if="activeStep.key === 'price'" prop="quantity" label="报价数量" width="100" />
                    <el-table-column v-if="activeStep.key === 'price'" prop="unit" label="单位" width="76" />
                    <el-table-column v-if="activeStep.key === 'price'" prop="costPrice" label="成本" width="92" />
                    <el-table-column v-if="activeStep.key === 'price'" prop="unitPrice" label="报价单价" width="100" />
                    <el-table-column v-if="activeStep.key === 'price'" prop="discountRate" label="折扣%" width="92" />
                    <el-table-column v-if="activeStep.key === 'price'" prop="marginRate" label="毛利%" width="92" />
                    <el-table-column v-if="activeStep.key === 'price'" prop="lineAmount" label="金额" width="110" />
                    <el-table-column prop="lineStatus" label="状态" width="116" />
                    <el-table-column label="操作" width="190" fixed="right">
                      <template #default="{ row }">
                        <el-button link type="primary" @click="openLineDrawer(row)">{{ activeStep.key === 'price' ? '改数量/价格' : '编辑' }}</el-button>
                        <el-button
                          v-if="activeStep.key === 'confirm' && !['matched', 'manual_matched', 'temporary'].includes(row.matchStatus)"
                          link
                          type="warning"
                          @click="handleMarkTemporaryQuoteProduct(row)"
                        >
                          临时商品
                        </el-button>
                        <el-button link type="danger" @click="handleDeleteQuoteLine(row)">删除</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>

                <aside class="quote-step-side">
                  <div class="panel-title">
                    <strong>当前检查</strong>
                    <span>{{ activeStep.risks.length }} 项</span>
                  </div>
                  <div class="risk-list">
                    <article v-for="risk in activeStep.risks" :key="risk.title" class="risk-item" :class="risk.level">
                      <strong>{{ risk.title }}</strong>
                      <p>{{ risk.text }}</p>
                    </article>
                  </div>
                  <div v-if="activeStep.key === 'upload'" class="quote-source-list">
                    <article v-for="file in quoteSourceFiles" :key="file.id || file.fileName || file.originalName">
                      <strong>{{ file.originalName || file.fileName || file.name }}</strong>
                      <span>{{ file.parseStatus || file.status || '已接收' }}</span>
                    </article>
                  </div>
                  <div v-if="activeStep.key === 'price'" class="price-band-list">
                    <article v-for="band in activeStep.priceBands" :key="band.name" class="price-band">
                      <div>
                        <strong>{{ band.name }}</strong>
                        <small>{{ band.source }}</small>
                      </div>
                      <div class="band-bar">
                        <span :style="{ width: `${band.score}%` }"></span>
                      </div>
                      <em>{{ band.value }}</em>
                    </article>
                  </div>
                  <div v-if="activeStep.key === 'output'" class="approval-list">
                    <article v-for="approval in activeStep.approvals" :key="approval.title" :class="approval.level">
                      <strong>{{ approval.title }}</strong>
                      <span>{{ approval.text }}</span>
                    </article>
                  </div>
                </aside>
              </section>

              <div class="quote-real-footer quote-workflow-actions">
                <el-button size="small" :disabled="!quoteOverview?.quote?.id" @click="openLineDrawer()">新增明细</el-button>
                <el-button v-if="activeStep.key === 'confirm'" size="small" :disabled="!quoteOverview?.quote?.id" @click="handleMatchQuoteProducts">匹配商品</el-button>
                <el-button v-if="activeStep.key === 'price'" size="small" :disabled="!quoteOverview?.quote?.id" @click="handleRecalculateQuote">重新计算</el-button>
                <el-button v-if="activeStep.key === 'output'" size="small" :disabled="!quoteOverview?.quote?.id" @click="handleExportQuote('pdf')">导出 PDF</el-button>
                <el-button v-if="activeStep.key === 'output'" size="small" :disabled="!quoteOverview?.quote?.id" @click="handleExportQuote('xlsx')">导出 Excel</el-button>
                <span>{{ quoteOverview?.quote?.quoteStatus || '等待上传' }} · 当前第 {{ activeStepIndex + 1 }} 步</span>
              </div>
            </section>
          </section>

          <!-- AI 商品助手工作台 -->
          <template v-if="activeKey === 'purchase'">
            <PurchaseAiWorkbench
              :active-step-index="activeStepIndex"
              @next="goNextStep"
              @back="handleBackStep"
            />
          </template>

          <template v-else-if="activeKey === 'item'">
            <ItemImportWorkbench
              :overview="itemOverview"
              :loading="itemLoading || itemUploading"
              :field-options="productFieldOptions"
              :step-index="activeStepIndex"
              @trigger-upload="triggerUpload"
              @view-products="handleViewCurrentTaskProducts"
              @save-mapping="handleSaveMapping"
              @reset-mapping="handleResetMapping"
              @re-validate="handleReValidate"
              @next="goNextStep"
              @back="handleBackStep"
              @confirm-import="handleConfirmImport"
              @edit-row="openRowEditor"
              @apply-fix="handleApplyErrorFix"
              @run-dedup="handleRunDedup"
              @dedup-decision="handleDedupDecision"
              @run-cleanup="handleRunCleanup"
              @restore-cleanup="handleRestoreCleanup"
              @download-failed="handleDownloadFailed"
              @new-task="handleNewTask"
              @send-message="handleWorkspaceMessage"
            />
          </template>

          <div v-else-if="activeKey !== 'item' && activeKey !== 'quote'" class="work-grid">
            <section class="panel main-panel">
              <div class="panel-title">
                <strong>{{ activeStep.tableTitle }}</strong>
                <el-button v-if="activeKey === 'item'" size="small" :icon="MagicStick" plain @click="loadProductAiSuggestions">AI 建议</el-button>
              </div>
              <el-table :data="activeStep.rows" height="270" size="small" border>
                <el-table-column
                  v-for="column in activeStep.columns"
                  :key="column.prop"
                  :prop="column.prop"
                  :label="column.label"
                  :min-width="column.width"
                  show-overflow-tooltip
                />
                <el-table-column
                  v-if="activeKey === 'item' && activeStep.rowAction"
                  label="操作"
                  width="110"
                  fixed="right"
                >
                  <template #default="{ row }">
                    <el-button link type="primary" @click="handleProductRowAction(row)">
                      {{ activeStep.rowAction }}
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
            </section>

            <section class="panel side-panel">
              <div class="panel-title">
                <strong>校验与操作</strong>
                <span>{{ activeStep.risks.length }} 项提示</span>
              </div>
              <div class="risk-list">
                <article
                  v-for="risk in activeStep.risks"
                  :key="risk.title"
                  class="risk-item"
                  :class="risk.level"
                >
                  <strong>{{ risk.title }}</strong>
                  <p>{{ risk.text }}</p>
                </article>
              </div>
              <div class="action-list">
                <button v-for="action in activeStep.actions" :key="action">{{ action }}</button>
              </div>
            </section>
          </div>


        <footer v-if="activeKey !== 'item' && activeKey !== 'purchase'" class="workbench-footer">
          <el-button :disabled="activeStepIndex === 0" @click="activeStepIndex--">上一步</el-button>
          <el-button plain>保存草稿</el-button>
          <el-button plain :icon="Finished">重新校验</el-button>
          <el-button type="primary" :loading="quoteLoading && activeKey === 'quote'" @click="goNextStep">
            {{ activeStepIndex === workbenchSteps.length - 1 ? current.confirmLabel : '下一步' }}
          </el-button>
        </footer>
        </section>

        <el-drawer v-model="mappingDrawerVisible" title="调整字段映射" size="420px">
          <el-form :model="mappingForm" label-width="92px">
            <el-form-item label="源文件列">
              <el-input v-model="mappingForm.sourceColumn" disabled />
            </el-form-item>
            <el-form-item label="目标字段">
              <el-select v-model="mappingForm.targetField" filterable placeholder="选择 ERP 商品字段">
                <el-option
                  v-for="field in productFieldOptions"
                  :key="field.value"
                  :label="field.label"
                  :value="field.value"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="转换规则">
              <el-input v-model="mappingForm.transformRule" placeholder="例如：去空格、转大写、单位标准化" />
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="mappingDrawerVisible = false">取消</el-button>
            <el-button type="primary" :loading="mappingSaving" @click="saveMapping">保存映射</el-button>
          </template>
        </el-drawer>

        <el-drawer v-model="rowDrawerVisible" title="修正商品草稿行" size="560px">
          <el-form :model="rowForm" label-width="96px" class="product-row-form">
            <el-form-item label="商品编码"><el-input v-model="rowForm.productCode" /></el-form-item>
            <el-form-item label="商品名称"><el-input v-model="rowForm.productName" /></el-form-item>
            <el-form-item label="商品类型"><el-input v-model="rowForm.productType" /></el-form-item>
            <el-form-item label="商品分类"><el-input v-model="rowForm.categoryName" /></el-form-item>
            <el-form-item label="规格型号"><el-input v-model="rowForm.specModel" /></el-form-item>
            <el-form-item label="单位"><el-input v-model="rowForm.unit" /></el-form-item>
            <el-form-item label="材质"><el-input v-model="rowForm.material" /></el-form-item>
            <el-form-item label="颜色"><el-input v-model="rowForm.color" /></el-form-item>
            <el-form-item label="客户料号"><el-input v-model="rowForm.customerPartNo" /></el-form-item>
            <el-form-item label="供应商料号"><el-input v-model="rowForm.supplierPartNo" /></el-form-item>
            <el-form-item label="销售价"><el-input v-model="rowForm.salePrice" /></el-form-item>
            <el-form-item label="错误摘要">
              <el-input v-model="rowForm.errorSummary" disabled />
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="rowDrawerVisible = false">取消</el-button>
            <el-button type="primary" :loading="rowSaving" @click="saveRow">保存并重校验</el-button>
          </template>
        </el-drawer>

        <el-drawer v-model="quoteDrawerVisible" title="新建报价单" size="520px">
          <el-form :model="quoteForm" label-width="100px" class="quote-form">
            <el-form-item label="客户">
              <el-select v-model="quoteForm.customerId" filterable clearable placeholder="选择已有客户，或在下方输入新客户">
                <el-option
                  v-for="customer in quoteCustomers"
                  :key="customer.id"
                  :label="`${customer.customerName} / ${customer.customerLevel || 'B'}`"
                  :value="customer.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="新客户名">
              <el-input v-model="quoteForm.customerName" placeholder="未选择客户时，将自动创建客户" />
            </el-form-item>
            <el-form-item label="报价标题">
              <el-input v-model="quoteForm.quoteTitle" placeholder="例如：华南客户 A RFQ 报价" />
            </el-form-item>
            <el-form-item label="币种">
              <el-select v-model="quoteForm.currency">
                <el-option label="CNY 人民币" value="CNY" />
                <el-option label="USD 美元" value="USD" />
                <el-option label="HKD 港币" value="HKD" />
              </el-select>
            </el-form-item>
            <el-form-item label="目标毛利">
              <el-input-number v-model="quoteForm.targetMargin" :min="5" :max="60" :step="1" />
            </el-form-item>
            <el-form-item label="有效天数">
              <el-input-number v-model="quoteForm.validDays" :min="1" :max="180" :step="1" />
            </el-form-item>
            <el-form-item label="付款条款">
              <el-input v-model="quoteForm.paymentTerms" />
            </el-form-item>
            <el-form-item label="交货条款">
              <el-input v-model="quoteForm.deliveryTerms" />
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="quoteDrawerVisible = false">取消</el-button>
            <el-button type="primary" :loading="quoteLoading" @click="saveQuoteDraft">创建报价</el-button>
          </template>
        </el-drawer>

        <el-drawer v-model="quoteLineDrawerVisible" :title="quoteLineForm.id ? '编辑报价明细' : '新增报价明细'" size="560px">
          <el-form :model="quoteLineForm" label-width="104px" class="quote-form">
            <el-form-item label="客户需求">
              <el-input v-model="quoteLineForm.customerItemDesc" placeholder="商品描述 / 规格要求" />
            </el-form-item>
            <el-form-item label="客户料号">
              <el-input v-model="quoteLineForm.customerPartNo" />
            </el-form-item>
            <el-form-item label="数量">
              <el-input-number v-model="quoteLineForm.quantity" :min="0" :step="1" />
            </el-form-item>
            <el-form-item label="单位">
              <el-input v-model="quoteLineForm.unit" />
            </el-form-item>
            <el-form-item label="成本">
              <el-input-number v-model="quoteLineForm.costPrice" :min="0" :precision="4" :step="0.1" />
            </el-form-item>
            <el-form-item label="单价">
              <el-input-number v-model="quoteLineForm.unitPrice" :min="0" :precision="4" :step="0.1" />
            </el-form-item>
            <el-form-item label="折扣%">
              <el-input-number v-model="quoteLineForm.discountRate" :min="0" :max="100" :precision="2" :step="1" />
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model="quoteLineForm.remark" type="textarea" :rows="3" />
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="quoteLineDrawerVisible = false">取消</el-button>
            <el-button type="primary" :loading="quoteLoading" @click="saveQuoteLine">保存明细</el-button>
          </template>
        </el-drawer>
      </main>

      <div
        class="resize-handle"
        role="separator"
        aria-orientation="vertical"
        title="拖拽调整 AI 对话框宽度"
        @mousedown="startResize('chat', $event)"
      ></div>

      <ChatPanel
        ref="chatPanelRef"
        :messages="chatPanelMessages"
        :is-loading="isChatLoading"
        :collapsed="chatCollapsed"
        :assistant-name="current.name"
        :placeholder="current.placeholder"
        :quick-commands="current.quickCommands"
        :upload-label="current.uploadLabel"
        :upload-hint="currentUploadHint"
        :upload-accept="currentUploadAccept"
        :upload-loading="currentUploadLoading"
        :upload-files="chatUploadFiles"
        @send="handleChatSend"
        @upload="handleChatUpload"
        @remove-upload-file="handleRemoveUploadFile"
        @quick-command="draft => handleChatSend(draft)"
        @toggle-collapse="chatCollapsed = !chatCollapsed"
      >
        <template #message-extra="{ message }">
          <div v-if="message.businessPayload?.actions?.length" class="ai-action-cards">
            <div v-for="action in message.businessPayload.actions" :key="action.actionId" class="ai-action-card" :class="action.status">
              <div class="ai-action-header">
                <span class="ai-action-title">{{ action.title }}</span>
                <el-tag v-if="action.confidence >= 85" type="success" size="small">高置信</el-tag>
                <el-tag v-else-if="action.confidence >= 60" type="warning" size="small">中置信</el-tag>
                <el-tag v-else type="info" size="small">低置信</el-tag>
              </div>
              <div class="ai-action-desc">{{ action.description }}</div>
              <div v-if="action.aiReason" class="ai-action-reason">{{ action.aiReason }}</div>
              <div v-if="action.status === 'pending_confirm'" class="ai-action-btns">
                <el-button type="primary" size="small" @click="handleConfirmAction(action.actionId)">确认执行</el-button>
                <el-button size="small" @click="handleCancelAction(action.actionId)">取消</el-button>
              </div>
              <div v-else-if="action.status === 'succeeded'" class="ai-action-btns">
                <el-tag type="success" size="small">已执行</el-tag>
                <el-button link size="small" @click="handleRevertAction(action.actionId)">撤销</el-button>
              </div>
              <div v-else-if="action.status === 'cancelled'">
                <el-tag type="info" size="small">已取消</el-tag>
              </div>
              <div v-else-if="action.status === 'reverted'">
                <el-tag type="info" size="small">已撤销</el-tag>
              </div>
            </div>
          </div>
        </template>
      </ChatPanel>
    </div>
  </div>
</template>

<script setup>
import { computed, markRaw, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft,
  ArrowRight,
  ArrowDown,
  Calendar,
  DataAnalysis,
  Finished,
  Goods,
  Loading,
  MagicStick,
  Money,
  Operation,
  Plus,
  Promotion,
  Upload,
  Van
} from '@element-plus/icons-vue'
import AssistantStepCards from '@/components/knowflow/business/AssistantStepCards.vue'
import ItemImportWorkbench from '@/components/knowflow/business/ItemImportWorkbench.vue'
import PurchaseAiWorkbench from '@/components/knowflow/business/PurchaseAiWorkbench.vue'
import SessionList from '@/components/knowflow/ai-chat/SessionList.vue'
import ChatPanel from '@/components/knowflow/ai-chat/ChatPanel.vue'
import { useSession } from '@/components/knowflow/composables/useSession.js'
import {
  confirmProductImportTask,
  applyProductErrorFix,
  cancelProductAiAction,
  chatWithProductAssistant,
  createProductImportTask,
  decideProductDedupCandidate,
  executeProductAiAction,
  getProductAiFixSuggestions,
  getProductAiMappingSuggestions,
  getProductAssistantSessions,
  getProductGovernanceSummary,
  getProductImportTask,
  getProductImportTasks,
  importProductImportTask,
  revertProductAiAction,
  restoreProductCleanup,
  runProductAiCleanup,
  runProductDedupCheck,
  updateProductImportMapping,
  updateProductImportRow,
  uploadProductImportFile,
  validateProductImportTask
} from '@/api/knowflow/erpProductAssistant.js'
import {
  addQuoteLine,
  approveQuote,
  calculateQuotePrice,
  chatWithQuoteAssistant,
  createQuote,
  createQuoteCustomer,
  deleteQuoteLine,
  exportQuote,
  downloadQuoteFile,
  getQuote,
  getQuoteCustomer,
  getQuoteCustomers,
  matchQuoteProducts,
  markTemporaryQuoteProduct,
  getQuotes,
  getQuoteStrategies,
  getQuoteTemplates,
  selectQuoteMatchCandidate,
  submitQuoteApproval,
  updateQuoteLine,
  uploadQuoteRfq
} from '@/api/knowflow/erpQuoteAssistant.js'
import {
  approveFinanceApproval,
  createFinanceApproval,
  createFinanceExport,
  confirmFinanceReconciliation,
  createFinanceReconciliation,
  getFinanceMatchSuggestions,
  uploadFinanceFile
} from '@/api/knowflow/erpFinanceAssistant.js'
import { erpAiChat } from '@/api/knowflow/erpAiChat.js'

const route = useRoute()
const router = useRouter()

const commonItemColumns = [
  { prop: 'code', label: '编码', width: 110 },
  { prop: 'name', label: '名称', width: 140 },
  { prop: 'type', label: '类型', width: 90 },
  { prop: 'spec', label: '规格 / 参数', width: 170 },
  { prop: 'status', label: '状态', width: 100 }
]

const productFieldOptions = [
  { value: '', label: '忽略该列' },
  { value: 'productCode', label: '商品编码' },
  { value: 'productName', label: '商品名称' },
  { value: 'productType', label: '商品类型' },
  { value: 'categoryName', label: '商品分类' },
  { value: 'specModel', label: '规格型号' },
  { value: 'unit', label: '单位' },
  { value: 'material', label: '材质' },
  { value: 'color', label: '颜色' },
  { value: 'brand', label: '品牌' },
  { value: 'drawingNo', label: '图号' },
  { value: 'version', label: '版本' },
  { value: 'customerPartNo', label: '客户料号' },
  { value: 'supplierPartNo', label: '供应商料号' },
  { value: 'barcode', label: '条码' },
  { value: 'purchasePrice', label: '采购价' },
  { value: 'costPrice', label: '成本价' },
  { value: 'salePrice', label: '销售价' },
  { value: 'currency', label: '币种' },
  { value: 'taxRate', label: '税率' },
  { value: 'minOrderQty', label: '最小起订量' },
  { value: 'safetyStock', label: '安全库存' },
  { value: 'leadTimeDays', label: '交期天数' }
]

const assistants = reactive([
  {
    key: 'item',
    name: 'AI 商品助手',
    module: 'ERP / 商品资料',
    icon: markRaw(Goods),
    tagType: 'success',
    status: '导入流程待确认',
    uploadLabel: '上传商品资料',
    confirmLabel: '确认导入',
    description: '识别 Excel、PDF、PPT、图片和图纸中的商品资料，形成 ERP 商品主数据草稿。',
    placeholder: '例如：识别这个 Excel 的商品编码、名称、规格和单位，并检查重复商品。',
    dropHint: '拖拽或点击上传商品资料',
    quickCommands: ['补齐缺失单位', '检查重复商品', '按客户料号映射', '生成商品编码规则'],
    sessions: [],
    steps: buildProductSteps(null)
  },
  {
    key: 'quote',
    name: 'AI 报价助手',
    module: 'ERP / 客户报价',
    icon: markRaw(Money),
    tagType: 'warning',
    status: '报价草稿',
    uploadLabel: '上传询价资料',
    confirmLabel: '导出报价',
    description: '识别客户 RFQ，匹配 ERP 商品，选择报价策略并生成报价单草稿。',
    placeholder: '例如：按成本加成 18% 给华南客户生成报价，并标出未匹配商品。',
    dropHint: '拖拽或点击上传 RFQ / 邮件附件',
    quickCommands: ['查历史报价', '调整毛利率', '解释价格来源', '生成客户话术'],
    customer: {
      name: '华南客户 A',
      level: 'A 级客户',
      owner: '销售一组',
      region: '华南制造业'
    },
    strategyOptions: [
      { label: '成本加成报价', value: 'cost-plus' },
      { label: '客户等级价', value: 'customer-tier' },
      { label: '阶梯价', value: 'volume' },
      { label: '历史报价参考', value: 'history' }
    ],
    sessions: [
      { id: 'quote-1', title: '华南客户 A RFQ', status: '商品匹配', time: '09:48' },
      { id: 'quote-2', title: '出口报价 V2', status: '报价计算', time: '昨天' },
      { id: 'quote-3', title: '未匹配商品处理', status: '待补资料', time: '周二' }
    ],
    steps: []
  },
  {
    key: 'purchase',
    name: 'AI 采购助手',
    module: 'ERP / 采购管理',
    icon: markRaw(Money),
    tagType: 'success',
    status: '询价比价草稿',
    uploadLabel: '上传采购清单',
    confirmLabel: '生成采购单草稿',
    description: '从采购需求出发，匹配商品资料和供应商，沉淀询价回复，支持淘宝 / 1688 比价，并生成采购单草稿。',
    placeholder: '例如：我要一台办公电脑和一张学习桌，帮我查供应商、询价并比价。',
    dropHint: '上传 Excel / PDF / 图片采购清单',
    quickCommands: ['解析采购需求', '查可用供应商', '生成询价文本', '去 1688 比价', '生成采购单草稿'],
    sessions: [
      { id: 'purchase-1', title: '办公电脑和学习桌', status: '商品匹配', time: '10:20' },
      { id: 'purchase-2', title: '车间耗材补货', status: '供应商询价', time: '昨天' },
      { id: 'purchase-3', title: '平台比价记录', status: '采购草稿', time: '周一' }
    ],
    steps: [
      { key: 'parse', title: '需求解析', subtitle: '自然语言 / 文件', detail: '识别采购需求行、数量、单位和规格缺口。', state: 'done' },
      { key: 'match', title: '商品匹配', subtitle: '商品资料', detail: '从 ERP 商品资料和供应商料号中匹配候选商品。', state: 'warning' },
      { key: 'inquiry', title: '供应商询价', subtitle: 'QQ / 微信 / 邮箱', detail: '查询商品供应商关联，生成询价文本并记录回复。', state: 'pending' },
      { key: 'compare', title: '平台比价', subtitle: '淘宝 / 1688', detail: '按需触发平台比价，采集价格、店铺、链接和相似度。', state: 'pending' },
      { key: 'draft', title: '采购单草稿', subtitle: '人工确认', detail: '选择报价来源，按供应商拆分并生成采购单草稿。', state: 'pending' }
    ]
  },
  {
    key: 'planning',
    name: 'AI 排产助手',
    module: 'ERP / 生产计划',
    icon: markRaw(Calendar),
    tagType: 'primary',
    status: '排程模拟',
    uploadLabel: '选择订单池',
    confirmLabel: '发布计划',
    description: '基于订单、BOM、工艺路线、库存和产能生成排产方案，并支持人工调整。',
    placeholder: '例如：优先保证急单，检查缺料后生成本周注塑线排产。',
    dropHint: '从订单池、齐套检查和生产资料推进排产',
    quickCommands: ['急单插单评估', '优先最早交期', '解释瓶颈', '检查缺料风险'],
    sessions: [
      { id: 'plan-1', title: '本周排产方案', status: '生成排程', time: '11:05' },
      { id: 'plan-2', title: '急单插单评估', status: '人工调整', time: '昨天' },
      { id: 'plan-3', title: '喷涂线瓶颈分析', status: '风险复算', time: '周三' }
    ],
    steps: [
      makePlanStep('orders', '选择订单', '订单池', '选择待排销售订单、生产订单、车间、日期范围和排产目标。'),
      makePlanStep('kit', '齐套检查', 'BOM / 库存', '检查 BOM、库存、在途采购和缺料风险。', 'warning'),
      makePlanStep('schedule', '生成排程', '甘特图', 'AI 生成初版排程，展示设备、工序和时间占用。'),
      makePlanStep('adjust', '人工调整', '拖拽 / 锁定', '用户拖拽工序、换设备、锁定急单，AI 实时复算风险。'),
      makePlanStep('publish', '发布计划', '影响确认', '发布生产计划，通知生产、采购和仓储模块。')
    ]
  },
  {
    key: 'warehouse',
    name: 'AI 仓储助手',
    module: 'ERP / 仓储库存',
    icon: markRaw(Van),
    tagType: 'info',
    status: '库存校验',
    uploadLabel: '进入库存处理',
    confirmLabel: '生成流水',
    description: '处理采购入库、生产领料、销售出库、调拨、盘点和库存调整。',
    placeholder: '例如：检查今天采购入库单，推荐库位并提示是否超收。',
    dropHint: '从库存台账、库存流水和盘点调整推进仓储处理',
    quickCommands: ['推荐库位', '解释盘点差异', '查询安全库存', '生成调整说明'],
    sessions: [
      { id: 'wh-1', title: '今日采购入库', status: '单据校验', time: '10:12' },
      { id: 'wh-2', title: '生产领料任务', status: '扫码执行', time: '昨天' },
      { id: 'wh-3', title: '库存盘点差异', status: '审批中', time: '周二' }
    ],
    steps: [
      makeWarehouseStep('task', '选择任务', '入库 / 出库', '选择入库、出库、调拨、盘点或调整任务。'),
      makeWarehouseStep('doc', '单据校验', '来源单据', '校验采购单、生产单、销售单、调拨单和审批状态。'),
      makeWarehouseStep('scan', '扫码执行', '商品 / 批次', '扫码商品、批次、库位、容器并录入数量。'),
      makeWarehouseStep('stock', '库存校验', '可用量 / 库位', '检查可用库存、冻结库存、批次规则和库位容量。', 'warning'),
      makeWarehouseStep('flow', '生成流水', '审计记录', '确认后写入库存流水，更新余额并生成审计记录。')
    ]
  },
  {
    key: 'finance',
    name: 'AI 财务助手',
    module: 'ERP / 财务管理',
    icon: markRaw(DataAnalysis),
    tagType: 'danger',
    status: '核销待确认',
    uploadLabel: '上传回单 / 发票',
    confirmLabel: '确认核销',
    description: '围绕收款、付款、收款核销、付款核销、发票和账龄风险，生成可确认、可审计的财务处理建议。',
    placeholder: '例如：匹配本周客户回款，解释未核销差异，并生成催收清单。',
    dropHint: '上传银行回单 / 发票 / 对账单',
    quickCommands: ['匹配收款流水', '生成催收清单', '解释核销差异', '检查重复付款'],
    sessions: [
      { id: 'fin-1', title: '本周应收跟进', status: '匹配流水', time: '09:20' },
      { id: 'fin-2', title: '供应商付款审批', status: '风险确认', time: '昨天' },
      { id: 'fin-3', title: '发票异常核查', status: '发票校验', time: '周二' }
    ],
    steps: [
      makeFinanceStep('documents', '选择单据', '应收 / 应付', '选择客户、供应商、日期、币种和待处理业务单据。'),
      makeFinanceStep('match', '匹配流水', '银行流水', '按金额、往来单位、日期、摘要和单号推荐收付款匹配关系。'),
      makeFinanceStep('reconcile', '核销确认', '收款 / 付款', '确认核销金额、尾差、手续费、折扣和差异原因。', 'warning'),
      makeFinanceStep('invoice', '发票校验', '开票 / 收票', '检查发票号码、开票状态、收票状态、红冲作废和缺票风险。'),
      makeFinanceStep('risk', '风险跟进', '账龄 / 审批', '汇总逾期应收、重复付款、金额异常和财务日报。', 'warning')
    ]
  }
])

const activeKey = computed(() => {
  const key = route.params.assistant || (route.meta.knowflowSourceName === 'ErpAiWarehouseAssistant' ? 'warehouse' : '')
  return assistants.some((assistant) => assistant.key === key) ? key : 'item'
})

const current = computed(() => assistants.find((assistant) => assistant.key === activeKey.value) || assistants[0])
const MAX_UPLOAD_SIZE = 10 * 1024 * 1024
const uploadConfigs = {
  item: {
    accept: '.xlsx,.xls,.csv,.pdf,.ppt,.pptx,.jpg,.jpeg,.png,.webp',
    hint: 'Excel / CSV / PDF / PPT / 图片，10MB 以内'
  },
  quote: {
    accept: '.xlsx,.xls,.csv,.pdf,.ppt,.pptx,.jpg,.jpeg,.png',
    hint: 'RFQ、邮件附件、Excel、PDF、图片，10MB 以内'
  },
  purchase: {
    accept: '.xlsx,.xls,.csv,.pdf,.jpg,.jpeg,.png',
    hint: '采购清单、供应商回复截图、Excel、PDF、图片，10MB 以内'
  },
  planning: {
    accept: '.xlsx,.xls,.csv,.pdf',
    hint: '从订单池、齐套检查和生产资料进入排产业务'
  },
  warehouse: {
    accept: '.xlsx,.xls,.csv,.pdf,.jpg,.jpeg,.png',
    hint: '从库存台账、库存流水和盘点调整进入仓储业务'
  },
  finance: {
    accept: '.xlsx,.xls,.csv,.pdf,.jpg,.jpeg,.png',
    hint: '银行流水、发票、回单或对账单，10MB 以内'
  }
}
const currentUploadConfig = computed(() => uploadConfigs[activeKey.value] || uploadConfigs.item)
const currentUploadAccept = computed(() => currentUploadConfig.value.accept)
const currentUploadHint = computed(() => (
  current.value.dropHint
    ? `${current.value.dropHint} · ${currentUploadConfig.value.hint}`
    : currentUploadConfig.value.hint
))
const mvpWorkflowEntries = computed(() => {
  if (activeKey.value === 'planning') {
    return [
      {
        title: '订单池',
        desc: '选择待排销售订单，确认交期、优先级和计划草稿范围。',
        action: '进入订单池',
        route: '/knowflow/erp/planning'
      },
      {
        title: '齐套检查',
        desc: '检查商品资料、BOM、工艺路线、库存和资源是否满足排产。',
        action: '执行齐套检查',
        route: '/knowflow/erp/material-readiness'
      },
      {
        title: '生产资料',
        desc: '维护 BOM、工艺路线和产能基础数据，补齐排产前置条件。',
        action: '维护资料',
        route: '/knowflow/erp/manufacturing-data'
      }
    ]
  }
  if (activeKey.value === 'warehouse') {
    return [
      {
        title: '库存台账',
        desc: '查看现有库存、批次、库位和可用量，作为出入库处理依据。',
        action: '进入台账',
        route: '/knowflow/erp/warehouse'
      },
      {
        title: '库存流水',
        desc: '追踪入库、出库、调拨和调整记录，保留业务审计链路。',
        action: '查看流水',
        route: '/knowflow/erp/inventory-transactions'
      },
      {
        title: '盘点/调整',
        desc: '处理盘点差异、库存调整和审批说明，形成可复核记录。',
        action: '处理差异',
        route: '/knowflow/erp/warehouse?mode=adjustment'
      }
    ]
  }
  return []
})
const mvpWorkflowTitle = computed(() => (
  activeKey.value === 'planning' ? '排产助手从真实业务对象开始' : '仓库助手从库存业务入口开始'
))
const mvpWorkflowHint = computed(() => (
  activeKey.value === 'planning'
    ? '当前 MVP 先通过订单池、齐套检查和生产资料完成排产闭环。'
    : '当前 MVP 先通过库存台账、库存流水和盘点调整完成仓储闭环。'
))
const activeStepIndex = ref(0)
const activeSessionId = ref('')
const activeTaskId = ref(null)
const sessionCollapsed = ref(false)
const chatCollapsed = ref(false)
const quickCommandsCollapsed = ref(true)
const sessionColumnWidth = ref(280)
const chatColumnWidth = ref(392)
const sessionKeyword = ref('')
const draft = ref('')
const userMessages = ref([])
const chatPanelRef = ref(null)
const chatUploadFiles = ref([])

// 统一会话管理 composable
const sessionState = useSession(activeKey)

const productFileInputRef = ref(null)
const financeFileInputRef = ref(null)
const quoteFileInputRef = ref(null)
const purchaseFileInputRef = ref(null)
const itemLoading = ref(false)
const itemUploading = ref(false)
const itemOverview = ref(null)
const itemWorkbenchView = ref('import')
const itemTasks = ref([])
const itemGovernance = ref({})
const itemAiSuggestions = ref([])
const mappingDrawerVisible = ref(false)
const rowDrawerVisible = ref(false)
const mappingSaving = ref(false)
const rowSaving = ref(false)
const mappingForm = reactive({
  id: null,
  sourceColumn: '',
  targetField: '',
  transformRule: ''
})
const rowForm = reactive({
  id: null,
  productCode: '',
  productName: '',
  productType: '',
  categoryName: '',
  specModel: '',
  unit: '',
  material: '',
  color: '',
  customerPartNo: '',
  supplierPartNo: '',
  salePrice: '',
  errorSummary: ''
})
const planningDateRange = ref(['2026-05-02', '2026-05-08'])
const planningWorkshop = ref('injection')
const planningGoal = ref('delivery')
const quoteStrategy = ref('cost-plus')
const quoteCurrency = ref('CNY')
const targetMargin = ref(18)
const taxIncluded = ref(true)
const quoteLoading = ref(false)
const quoteUploading = ref(false)
const financeUploading = ref(false)
const quoteOverview = ref(null)
const quotePiDraft = ref(null)
const quoteList = ref([])
const quoteCustomers = ref([])
const quoteStrategies = ref([])
const quoteTemplates = ref([])
const quotePhase4Dashboard = ref(null)
const quoteStrategyVersions = ref([])
const quoteApprovalPolicies = ref([])
const quoteShareLink = ref(null)
const quoteStrategySimulation = ref(null)
const selectedQuoteId = ref(null)
const quoteCustomerId = ref(null)
const currentUploadLoading = computed(() => (
  (activeKey.value === 'item' && itemUploading.value) ||
  (activeKey.value === 'quote' && quoteUploading.value) ||
  (activeKey.value === 'finance' && financeUploading.value)
))
const quoteDrawerVisible = ref(false)
const quoteLineDrawerVisible = ref(false)
const quoteForm = reactive({
  customerId: null,
  customerName: '',
  quoteTitle: '',
  currency: 'CNY',
  targetMargin: 18,
  validDays: 14,
  paymentTerms: '月结 30 天',
  deliveryTerms: '华南仓发货'
})
const quoteLineForm = reactive({
  id: null,
  customerItemDesc: '',
  customerPartNo: '',
  quantity: 1,
  unit: 'PCS',
  costPrice: null,
  unitPrice: null,
  discountRate: 0,
  remark: ''
})
const quoteImplementationChecklist = ref([
  { batch: '第 1 批', stage: '阶段 1 报价核心模型与 quote_id', status: 'done', result: '报价主表、明细、文件、审计表与 CRUD API' },
  { batch: '第 1 批', stage: '阶段 2 客户信息模块', status: 'done', result: '客户档案、联系人、默认币种税率付款交付条件' },
  { batch: '第 2 批', stage: '阶段 3 报价策略模块', status: 'done', result: '成本加成、客户等级价、阶梯价、历史价计算' },
  { batch: '第 3 批', stage: '阶段 4 RFQ 上传与需求识别', status: 'done', result: 'Excel / CSV / 文本 RFQ 生成需求草稿行' },
  { batch: '第 3 批', stage: '阶段 5 客户与商品确认', status: 'done', result: '确认客户信息，并按客户料号、编码、名称匹配 ERP 商品' },
  { batch: '第 4 批', stage: '阶段 6 数量与价格确认', status: 'done', result: '允许修改报价数量、单价、折扣，并重新计算毛利和风险' },
  { batch: '第 4 批', stage: '阶段 7 审批输出', status: 'done', result: '审批通过后导出报价 PDF / Excel 文件' }
])

const planningWorkshops = [
  { label: '注塑车间', value: 'injection' },
  { label: '喷涂车间', value: 'painting' },
  { label: '总装车间', value: 'assembly' }
]

const planningGoals = [
  { label: '保交期', value: 'delivery' },
  { label: '降换线', value: 'changeover' },
  { label: '平衡负荷', value: 'capacity' }
]

const ganttTicks = ['05-02', '05-03', '05-04', '05-05', '05-06', '05-07']

const quoteIntroCards = [
  { title: '1. 上传 RFQ', text: '右侧聊天框或顶部按钮上传客户询价文件，系统自动创建报价草稿。' },
  { title: '2. AI 识别需求', text: '抽取客户需求、数量、单位、料号、交期和条款，低置信字段进入复核。' },
  { title: '3. 逐步推进', text: '每次点击下一步只执行当前任务，避免一次性跑完审批、导出和转单。' }
]

const workbenchSteps = computed(() => (
  activeKey.value === 'quote'
    ? buildQuoteWorkflowSteps()
    : current.value.steps
))
const activeStep = computed(() => workbenchSteps.value[activeStepIndex.value] || workbenchSteps.value[0])
const quoteLines = computed(() => quoteOverview.value?.lines || [])
const quoteCandidatesByLine = computed(() => {
  const grouped = {}
  ;(quoteOverview.value?.matchCandidates || []).forEach(candidate => {
    const lineId = candidate.lineId
    if (!grouped[lineId]) grouped[lineId] = []
    grouped[lineId].push(candidate)
  })
  Object.values(grouped).forEach(items => items.sort((a, b) => Number(b.score || 0) - Number(a.score || 0)))
  return grouped
})
const quotePendingReviewTasks = computed(() => quoteOverview.value?.reviewTasks?.filter(task => task.taskStatus === 'pending') || [])
const quotePendingFields = computed(() => quoteOverview.value?.extractedFields?.filter(field => field.reviewStatus === 'pending') || [])
const quoteLatestSnapshots = computed(() => quoteOverview.value?.priceSnapshots?.slice(0, 6) || [])
const quoteActiveShareLinks = computed(() => quoteOverview.value?.shareLinks?.filter(link => link.linkStatus === 'active') || [])
const quotePhase4Metrics = computed(() => quotePhase4Dashboard.value?.metrics || {
  sourceDocumentCount: quoteOverview.value?.sourceDocuments?.length || 0,
  pendingReviewCount: quotePendingReviewTasks.value.length,
  correctedFieldCount: quoteOverview.value?.fieldCorrections?.length || 0,
  matchedLineCount: quoteLines.value.filter(line => ['matched', 'manual_matched', 'temporary'].includes(line.matchStatus)).length,
  totalLineCount: quoteLines.value.length,
  activeShareLinkCount: quoteActiveShareLinks.value.length,
  customerActionCount: quoteOverview.value?.customerActions?.length || 0,
  priceSnapshotCount: quoteOverview.value?.priceSnapshots?.length || 0
})
const quoteSourceFiles = computed(() => [
  ...(quoteOverview.value?.sourceDocuments || []),
  ...(quoteOverview.value?.files || [])
])
const quoteMatchedCount = computed(() => quoteLines.value.filter(line => ['matched', 'manual_matched', 'temporary'].includes(line.matchStatus)).length)
const quotePricedCount = computed(() => quoteLines.value.filter(line => Number(line.unitPrice || 0) > 0).length)
const quoteWorkflowMetrics = computed(() => [
  {
    label: '报价单',
    value: quoteOverview.value?.quote?.quoteNo || '未创建',
    hint: quoteOverview.value?.quote?.quoteStatus || '上传文件后自动创建'
  },
  {
    label: '需求行',
    value: quoteLines.value.length,
    hint: quoteSourceFiles.value.length ? `${quoteSourceFiles.value.length} 个来源文件` : '等待 RFQ'
  },
  {
    label: '匹配率',
    value: quoteLines.value.length ? `${Math.round((quoteMatchedCount.value / quoteLines.value.length) * 100)}%` : '0%',
    hint: `${quoteMatchedCount.value} / ${quoteLines.value.length} 行`
  },
  {
    label: '报价合计',
    value: quoteOverview.value?.quote?.totalAmount || '待计算',
    hint: `${quotePricedCount.value} 行已有价格`
  }
])
const quoteOutputRows = computed(() => [
  {
    name: '客户报价单 PDF',
    purpose: '给客户确认，隐藏成本和毛利',
    status: quoteOverview.value?.quote?.quoteStatus || '待审批',
    action: '提交审批后导出'
  },
  {
    name: '报价明细 Excel',
    purpose: '内部复核，保留成本、毛利和计算依据',
    status: quotePricedCount.value ? '可生成' : '待计算',
    action: '导出 Excel'
  },
  {
    name: '审批记录',
    purpose: '保留低毛利、缺成本等风险的内部审批结果',
    status: quoteOverview.value?.approvals?.length ? '已有记录' : '待提交',
    action: '提交审批'
  }
])
const quoteSessions = computed(() => quoteList.value.map(quote => ({
  id: `quote-${quote.id}`,
  quoteId: quote.id,
  title: quote.quoteNo || quote.quoteTitle,
  status: quote.quoteStatus || 'draft',
  time: quote.customerName || quote.quoteTitle || '未命名客户'
})))
const selectedQuoteCustomer = computed(() =>
  quoteCustomers.value.find(customer => customer.id === quoteCustomerId.value) || null
)
const quoteStrategyOptions = computed(() => {
  if (!quoteStrategies.value.length) return current.value.strategyOptions || []
  return quoteStrategies.value.map(strategy => ({
    value: (strategy.strategyCode || '').replaceAll('_', '-'),
    label: strategy.strategyName || strategy.strategyCode
  }))
})
const assistantLayoutStyle = computed(() => ({
  '--session-column-width': `${sessionCollapsed.value ? 54 : sessionColumnWidth.value}px`,
  '--chat-column-width': `${chatCollapsed.value ? 54 : chatColumnWidth.value}px`
}))
const itemActiveTask = computed(() => itemOverview.value?.task || null)
const itemTaskErrors = computed(() => itemOverview.value?.errors || [])
const itemTaskAuditLogs = computed(() => itemOverview.value?.auditLogs || [])
const filteredSessions = computed(() => {
  const keyword = sessionKeyword.value.trim()
  const sessions = activeKey.value === 'quote' ? quoteSessions.value : current.value.sessions
  if (!keyword) return sessions
  return sessions.filter((session) => `${session.title}${session.status}${session.time}`.includes(keyword))
})
const chatMessages = computed(() => {
  const base = []
  if (activeKey.value === 'item') {
    const phase = getItemPhase()
    const task = itemOverview.value?.task || {}
    const errors = itemOverview.value?.errors || []
    const errorCount = errors.filter(e => e.errorLevel === 'error').length
    if (phase === 'idle') {
      base.push({ id: 'hello', role: 'assistant', text: '👋 我是 AI 商品助手，可以帮你导入商品资料到 ERP。请上传 Excel 或 CSV 文件，或点击下方按钮创建导入任务。' })
    } else if (phase === 'mapping') {
      const mappedCount = itemOverview.value?.mappings?.filter(m => m.targetField)?.length || 0
      const totalCount = itemOverview.value?.mappings?.length || 0
      base.push({ id: 'hello', role: 'assistant', text: `🤖 已识别 ${totalCount} 列，其中 ${mappedCount} 列已映射到 ERP 字段。未映射的列不会写入商品主表，你可以在工作台中调整映射关系。` })
    } else if (phase === 'validating') {
      if (errorCount > 0) {
        base.push({ id: 'hello', role: 'assistant', text: `⚠️ 校验发现 ${errorCount} 个阻断错误，请在工作台中修正错误行后才能继续导入。点击错误行的”修正”按钮可以编辑该行数据。` })
      } else {
        base.push({ id: 'hello', role: 'assistant', text: `✅ 校验通过，共 ${task.totalRows || 0} 行商品数据无阻断错误。可以点击”下一步：确认导入”继续。` })
      }
    } else if (phase === 'completed') {
      base.push({ id: 'hello', role: 'assistant', text: `✅ 导入完成！成功写入 ${task.importedCount || 0} 条商品。你可以查看商品资料，或开始新的导入任务。` })
    }
  } else {
    base.push({ id: 'hello', role: 'assistant', text: `我是${current.value.name}，当前工作台停在”${activeStep.value.title}”。你可以上传资料、补充规则，或让我解释当前校验结果。` })
    base.push({ id: 'stage', role: 'assistant', text: activeStep.value.detail })
  }
  return [...base, ...userMessages.value]
})

// ChatPanel 使用的消息格式
const chatPanelMessages = computed(() => {
  return chatMessages.value.map(m => ({
    id: m.id,
    role: m.role,
    content: m.text || m.content || '',
    businessPayload: m.actions?.length ? { actions: m.actions } : null,
    createdAt: m.createdAt
  }))
})

let resizeState = null

function clampWidth(value, min, max) {
  return Math.min(Math.max(value, min), max)
}

function startResize(target, event) {
  if (window.innerWidth <= 1280) return
  event.preventDefault()
  resizeState = {
    target,
    startX: event.clientX,
    sessionWidth: sessionColumnWidth.value,
    chatWidth: chatColumnWidth.value
  }
  document.body.classList.add('erp-ai-resizing')
  window.addEventListener('mousemove', handleResizeMove)
  window.addEventListener('mouseup', stopResize)
}

function handleResizeMove(event) {
  if (!resizeState) return
  const deltaX = event.clientX - resizeState.startX
  if (resizeState.target === 'session') {
    sessionColumnWidth.value = clampWidth(resizeState.sessionWidth + deltaX, 220, 420)
    return
  }
  chatColumnWidth.value = clampWidth(resizeState.chatWidth - deltaX, 300, 560)
}

function stopResize() {
  if (!resizeState) return
  resizeState = null
  document.body.classList.remove('erp-ai-resizing')
  window.removeEventListener('mousemove', handleResizeMove)
  window.removeEventListener('mouseup', stopResize)
}

watch(
  activeKey,
  async () => {
    activeStepIndex.value = 0
    sessionKeyword.value = ''
    draft.value = ''
    userMessages.value = []
    chatUploadFiles.value = []
    // 加载统一会话列表
    await sessionState.loadSessions()
    if (activeKey.value === 'item') {
      loadProductMvp()
      return
    }
    if (sessionState.activeSessionId.value) {
      activeSessionId.value = sessionState.activeSessionId.value
    }
    if (activeKey.value === 'quote') {
      quoteStrategy.value = 'cost-plus'
      quoteCurrency.value = 'CNY'
      targetMargin.value = 18
      taxIncluded.value = true
      loadQuoteWorkspace()
    }
  },
  { immediate: true }
)

watch(
  () => quoteForm.customerId,
  async customerId => {
    if (quoteDrawerVisible.value && customerId) {
      await applyQuoteCustomerDefaults(customerId)
    }
  }
)

onMounted(() => {
  if (activeKey.value === 'item') {
    loadProductMvp()
  }
})

onBeforeUnmount(() => {
  stopResize()
})

const goNextStep = async () => {
  if (activeKey.value === 'item') {
    await goNextProductStep()
    return
  }
  if (activeKey.value === 'quote') {
    await goNextQuoteStep()
    return
  }
  if (activeKey.value === 'finance') {
    await goNextFinanceStep()
    return
  }
  if (activeStepIndex.value < workbenchSteps.value.length - 1) {
    activeStepIndex.value += 1
    return
  }
  ElMessage.success(`${current.value.confirmLabel}已进入确认模拟`)
}

const handleWorkspaceMessage = (text) => {
  draft.value = text
  sendMessage()
}

function handleStepCardSelect(index) {
  if (activeKey.value === 'quote') {
    const maxReachableIndex = Math.max(activeStepIndex.value, getQuoteProgressIndex())
    if (index > maxReachableIndex) {
      ElMessage.info('请先完成当前报价步骤，再进入后续工作台')
      return
    }
  }
  activeStepIndex.value = index
}

const isChatLoading = ref(false)

const buildChatHistory = () => {
  return userMessages.value.slice(-10).map(m => ({
    role: m.role,
    content: m.text || ''
  }))
}

const sendMessage = async () => {
  const text = draft.value.trim()
  if (!text) return
  userMessages.value.push({ id: `user-${Date.now()}`, role: 'user', text })
  draft.value = ''

  isChatLoading.value = true
  try {
    const res = await erpAiChat({
      module: activeKey.value,
      message: text,
      taskId: activeKey.value === 'item' ? activeTaskId.value : undefined,
      quoteId: activeKey.value === 'quote' ? quoteOverview.value?.quote?.id : undefined,
      history: buildChatHistory()
    })
    const actions = (res.actions || []).map(a => ({
      ...a,
      status: a.needsConfirm !== false ? 'pending_confirm' : 'succeeded'
    }))
    userMessages.value.push({
      id: `assistant-${Date.now()}`,
      role: 'assistant',
      text: res.replyText || '已处理您的请求。',
      actions,
      needsConfirm: res.needsConfirm
    })
    if (res.overview?.taskOverview) {
      itemOverview.value = res.overview.taskOverview
    }
    if (res.overview?.quoteOverview) {
      quoteOverview.value = res.overview.quoteOverview
    }
  } catch (e) {
    userMessages.value.push({
      id: `assistant-${Date.now()}`,
      role: 'assistant',
      text: '请求处理失败，请稍后重试或手动操作。'
    })
  } finally {
    isChatLoading.value = false
  }
}

const handleConfirmAction = async (actionId) => {
  try {
    if (activeKey.value === 'quote') {
      ElMessage.info('报价助手已改为工作台逐步执行，请使用中间工作台的下一步按钮')
      userMessages.value.forEach(m => {
        if (m.actions) {
          m.actions.forEach(a => {
            if (a.actionId === actionId) a.status = 'ignored'
          })
        }
      })
      return
    }
    const overview = await executeProductAiAction({ actionId, userId: 0 })
    if (overview) itemOverview.value = overview
    ElMessage.success('操作已执行')
    // 更新消息中的 action 状态
    userMessages.value.forEach(m => {
      if (m.actions) {
        m.actions.forEach(a => {
          if (a.actionId === actionId) a.status = 'succeeded'
        })
      }
    })
  } catch (e) {
    ElMessage.error('执行失败: ' + (e.message || '未知错误'))
  }
}

const handleCancelAction = async (actionId) => {
  try {
    await cancelProductAiAction(actionId)
    ElMessage.info('操作已取消')
    userMessages.value.forEach(m => {
      if (m.actions) {
        m.actions.forEach(a => {
          if (a.actionId === actionId) a.status = 'cancelled'
        })
      }
    })
  } catch (e) {
    ElMessage.error('取消失败: ' + (e.message || '未知错误'))
  }
}

const handleRevertAction = async (actionId) => {
  try {
    const overview = await revertProductAiAction(actionId, { userId: 0 })
    if (overview) itemOverview.value = overview
    ElMessage.success('操作已撤销')
    userMessages.value.forEach(m => {
      if (m.actions) {
        m.actions.forEach(a => {
          if (a.actionId === actionId) a.status = 'reverted'
        })
      }
    })
  } catch (e) {
    ElMessage.error('撤销失败: ' + (e.message || '未知错误'))
  }
}

const selectSession = async sessionId => {
  activeSessionId.value = sessionId
  sessionState.selectSession(sessionId)
  if (activeKey.value === 'quote') {
    const quoteSession = quoteSessions.value.find(session => session.id === sessionId)
    if (quoteSession?.quoteId) {
      await handleQuoteSelect(quoteSession.quoteId)
    } else {
      resetQuoteWorkspace()
    }
    return
  }
  if (activeKey.value !== 'item') return
  await loadProductTasks(sessionId)
}

const handleNewSession = async () => {
  if (activeKey.value === 'quote') {
    await sessionState.createSession()
    resetQuoteWorkspace()
    return
  }
  await sessionState.createSession()
}

// 统一会话事件处理（SessionList 组件的回调）
const handleSessionSelect = sessionId => {
  selectSession(sessionId)
}

const handleSessionCreate = () => {
  handleNewSession()
}

const handleSessionRename = async (sessionId, title) => {
  await sessionState.renameSession(sessionId, title)
}

const handleSessionDelete = async sessionId => {
  await sessionState.removeSession(sessionId)
}

// ChatPanel 发送消息处理
const handleChatSend = text => {
  draft.value = text
  sendMessage()
}

const triggerUpload = async () => {
  if (activeKey.value === 'quote') {
    quoteFileInputRef.value?.click()
    return
  }
  if (activeKey.value === 'finance') {
    financeFileInputRef.value?.click()
    return
  }
  if (activeKey.value === 'purchase') {
    purchaseFileInputRef.value?.click()
    return
  }
  if (activeKey.value === 'planning') {
    guideToMvpWorkflow('planning')
    return
  }
  if (activeKey.value === 'warehouse') {
    guideToMvpWorkflow('warehouse')
    return
  }
  if (!activeTaskId.value) {
    await createProductTaskAndRefresh()
  }
  productFileInputRef.value?.click()
}

const handleChatUpload = files => {
  if (activeKey.value === 'quote' && files?.length) {
    userMessages.value.push({
      id: `user-upload-${Date.now()}`,
      role: 'user',
      text: `上传 ${files.length} 个询价文件，请识别客户需求并推进报价任务。`
    })
  }
  if (activeKey.value === 'purchase' && files?.length) {
    userMessages.value.push({
      id: `user-upload-${Date.now()}`,
      role: 'user',
      text: `上传 ${files.length} 个采购清单文件，请识别采购需求并推进询价比价流程。`
    })
  }
  uploadSelectedFiles(files, activeKey.value)
}

const handleRemoveUploadFile = fileId => {
  chatUploadFiles.value = chatUploadFiles.value.filter(file => file.id !== fileId)
}

const handleProductFileChange = event => {
  handleNativeFileChange(event, 'item')
}

const handleQuoteFileChange = event => {
  handleNativeFileChange(event, 'quote')
}

const handleFinanceFileChange = event => {
  handleNativeFileChange(event, 'finance')
}

const handlePurchaseFileChange = event => {
  handleNativeFileChange(event, 'purchase')
}

function handleNativeFileChange(event, moduleKey) {
  const files = Array.from(event.target.files || [])
  if (files.length) uploadSelectedFiles(files, moduleKey)
  event.target.value = ''
}

async function uploadSelectedFiles(files, moduleKey = activeKey.value) {
  const uploadFiles = Array.from(files || [])
  if (!uploadFiles.length) return

  if (moduleKey === 'planning') {
    guideToMvpWorkflow('planning', uploadFiles)
    return
  }
  if (moduleKey === 'warehouse') {
    guideToMvpWorkflow('warehouse', uploadFiles)
    return
  }

  for (const file of uploadFiles) {
    const fileItem = addUploadFile(file)
    const validationMessage = validateUploadFile(file, moduleKey)
    if (validationMessage) {
      updateUploadFile(fileItem.id, { status: 'error', message: validationMessage })
      ElMessage.error(validationMessage)
      continue
    }

    updateUploadFile(fileItem.id, { status: 'uploading', message: '正在上传并解析...' })
    try {
      if (moduleKey === 'item') {
        await uploadProductFile(file, fileItem.id)
      } else if (moduleKey === 'quote') {
        await uploadQuoteFile(file, fileItem.id)
      } else if (moduleKey === 'finance') {
        await uploadFinanceAssistantFile(file, fileItem.id)
      } else if (moduleKey === 'purchase') {
        updateUploadFile(fileItem.id, { status: 'done', message: '已加入采购助手会话，等待 AI 解析采购行' })
        pushUploadAssistantMessage(`已接收采购清单 ${file.name}，请在中间工作台按“需求解析 -> 商品匹配 -> 供应商询价 -> 平台比价 -> 采购单草稿”推进。`)
      }
    } catch (error) {
      const message = error?.response?.data?.message || error.message || '上传失败'
      updateUploadFile(fileItem.id, { status: 'error', message })
      ElMessage.error(message)
    }
  }
}

async function uploadProductFile(file, fileId) {
  itemUploading.value = true
  try {
    if (!activeTaskId.value) {
      await createProductTaskAndRefresh()
    }
    if (!activeTaskId.value) {
      throw new Error('创建商品导入任务失败')
    }
    const overview = await uploadProductImportFile({ taskId: activeTaskId.value, file })
    applyProductOverview(overview)
    activeStepIndex.value = getStepIndexByTaskStatus(overview?.task)
    itemWorkbenchView.value = 'import'
    updateUploadFile(fileId, { status: 'done', message: '商品资料已解析' })
    pushUploadAssistantMessage(`已上传并解析商品资料「${file.name}」，共识别 ${overview?.task?.totalRows || 0} 行。请在工作台检查字段映射和校验结果。`)
    ElMessage.success('商品资料已上传并解析')
  } finally {
    itemUploading.value = false
  }
}

async function uploadQuoteFile(file, fileId) {
  quoteUploading.value = true
  try {
    const initialized = await ensureQuoteDraft()
    const quoteId = initialized?.quote?.id || quoteOverview.value?.quote?.id
    if (!quoteId) {
      throw new Error('请先选择客户并初始化报价草稿')
    }
    quoteOverview.value = await uploadQuoteRfq({ quoteId, file })
    selectedQuoteId.value = quoteId
    activeSessionId.value = `quote-${quoteId}`
    activeStepIndex.value = 1
    await refreshQuoteList()
    await loadQuotePhase4()
    const lineCount = quoteOverview.value?.lines?.length || 0
    updateUploadFile(fileId, { status: 'done', message: '询价资料已解析' })
    pushUploadAssistantMessage(`已上传 RFQ「${file.name}」，识别到 ${lineCount} 行客户需求。工作台已进入第 2 步“客户与商品确认”，请确认客户和商品后再进入数量与价格确认。`)
    ElMessage.success('询价资料已上传并解析')
  } finally {
    quoteUploading.value = false
  }
}

async function uploadFinanceAssistantFile(file, fileId) {
  financeUploading.value = true
  try {
    const purpose = getFinanceUploadPurpose()
    const record = await uploadFinanceFile({ file, purpose })
    activeStepIndex.value = Math.max(activeStepIndex.value, 1)
    updateUploadFile(fileId, { status: 'done', message: record?.parseSummary || '财务文件已识别' })
    pushUploadAssistantMessage(`已上传财务文件「${record?.originalName || file.name}」，用途为 ${purpose}。${record?.parseSummary || '系统已生成识别记录，可继续匹配或复核。'}`)
    ElMessage.success('财务文件已上传并生成识别记录')
  } finally {
    financeUploading.value = false
  }
}

function getFinanceUploadPurpose() {
  const stepKey = activeStep.value?.key
  if (stepKey === 'invoice') return 'invoice'
  if (stepKey === 'risk') return 'statement'
  if (stepKey === 'match' || stepKey === 'reconcile') return 'cashflow'
  return 'finance'
}

function handleMvpEntry(entry) {
  if (!entry?.route) return
  router.push(entry.route)
}

function guideToMvpWorkflow(moduleKey, files = []) {
  const entries = moduleKey === 'planning'
    ? [
        '进入订单池选择待排订单',
        '执行齐套检查确认 BOM、库存和产能风险',
        '到生产资料维护 BOM 与工艺路线'
      ]
    : [
        '进入库存台账确认可用量、批次和库位',
        '查看库存流水追踪来源单据和调整记录',
        '在盘点/调整入口处理差异并保留审批说明'
      ]
  const route = moduleKey === 'planning' ? '/knowflow/erp/planning' : '/knowflow/erp/warehouse'
  const title = moduleKey === 'planning' ? '排产助手已切换到 MVP 排产工作流' : '仓库助手已切换到 MVP 仓储工作流'
  const fileText = files.length ? `已收到 ${files.length} 个文件；当前 MVP 先按业务入口推进，不生成临时上传任务。` : ''

  files.forEach(file => {
    const fileItem = addUploadFile(file)
    updateUploadFile(fileItem.id, { status: 'done', message: '已转入 MVP 业务入口处理' })
  })
  pushUploadAssistantMessage(`${title}。${fileText}${entries.join('；')}。`)
  ElMessage.success(title)
  router.push(route)
}

function markFilesBlocked(files, message) {
  files.forEach(file => {
    const fileItem = addUploadFile(file)
    updateUploadFile(fileItem.id, { status: 'blocked', message })
  })
  pushUploadAssistantMessage(message)
  ElMessage.info(message)
}

function addUploadFile(file) {
  const fileItem = {
    id: `${Date.now()}-${Math.random().toString(16).slice(2)}`,
    name: file.name,
    size: file.size,
    status: 'pending',
    message: '等待上传'
  }
  chatUploadFiles.value = [fileItem, ...chatUploadFiles.value].slice(0, 8)
  return fileItem
}

function updateUploadFile(fileId, patch) {
  chatUploadFiles.value = chatUploadFiles.value.map(file => (
    file.id === fileId ? { ...file, ...patch } : file
  ))
}

function validateUploadFile(file, moduleKey) {
  if (!file || file.size <= 0) return '上传文件不能为空'
  if (file.size > MAX_UPLOAD_SIZE) return '文件大小必须在 10MB 以内'
  const accept = uploadConfigs[moduleKey]?.accept || ''
  if (!accept) return ''
  const ext = `.${(file.name.split('.').pop() || '').toLowerCase()}`
  const allowed = accept.split(',').map(item => item.trim().toLowerCase()).filter(Boolean)
  if (!allowed.includes(ext)) {
    return `当前助手不支持 ${ext || '该'} 文件类型`
  }
  return ''
}

function pushUploadAssistantMessage(text) {
  userMessages.value.push({
    id: `assistant-upload-${Date.now()}-${Math.random().toString(16).slice(2)}`,
    role: 'assistant',
    text
  })
}

async function ensureQuoteDraft() {
  if (quoteOverview.value?.quote?.id) {
    return quoteOverview.value
  }
  return initializeQuoteFromSelectedCustomer({ allowFallback: true })
}

async function loadQuoteWorkspace() {
  if (activeKey.value !== 'quote') return
  quoteLoading.value = true
  try {
    const [customers, quotes, strategies, templates] = await Promise.all([
      getQuoteCustomers(),
      getQuotes(),
      getQuoteStrategies(),
      getQuoteTemplates()
    ])
    quoteCustomers.value = customers || []
    quoteList.value = quotes || []
    quoteStrategies.value = strategies || []
    quoteTemplates.value = templates || []
    if (route.query.quoteId && !quoteOverview.value?.quote?.id) {
      await handleQuoteSelect(Number(route.query.quoteId))
    } else if (route.query.customerId && !quoteCustomerId.value && !quoteOverview.value?.quote?.id) {
      quoteCustomerId.value = Number(route.query.customerId)
      await applyQuoteCustomerDefaults(quoteCustomerId.value)
    }
  } catch (error) {
    console.error(error)
    ElMessage.warning('报价真实数据暂不可用，请确认后端服务和 ERP 数据库')
  } finally {
    quoteLoading.value = false
  }
}

async function loadQuotePhase4() {
  const quoteId = quoteOverview.value?.quote?.id
  if (!quoteId) return
  try {
    quoteOverview.value = await getQuote(quoteId)
  } catch (error) {
    console.warn('报价详情刷新失败', error)
  }
}

async function handleQuoteSelect(quoteId) {
  if (!quoteId) {
    selectedQuoteId.value = null
    quoteOverview.value = null
    quotePiDraft.value = null
    quotePhase4Dashboard.value = null
    quoteShareLink.value = null
    quoteStrategySimulation.value = null
    quoteCustomerId.value = null
    return
  }
  quoteLoading.value = true
  try {
    quoteOverview.value = await getQuote(quoteId)
    quotePiDraft.value = null
    selectedQuoteId.value = quoteId
    activeSessionId.value = `quote-${quoteId}`
    applyQuoteToControls()
    await loadQuotePhase4()
  } catch (error) {
    console.error(error)
    ElMessage.error('加载报价单失败')
  } finally {
    quoteLoading.value = false
  }
}

function applyQuoteToControls() {
  const quote = quoteOverview.value?.quote
  if (!quote) return
  quoteStrategy.value = (quote.pricingStrategy || 'cost_plus').replaceAll('_', '-')
  quoteCurrency.value = quote.currency || 'CNY'
  targetMargin.value = Number(quote.targetMargin || 18)
  taxIncluded.value = quote.taxIncluded !== false
  quoteCustomerId.value = quote.customerId || quoteOverview.value?.customer?.id || null
}

async function applyQuoteCustomerDefaults(customerId) {
  if (!customerId) return null
  try {
    const customerOverview = await getQuoteCustomer(customerId)
    const profile = customerOverview?.quoteProfile
    if (profile) {
      quoteCurrency.value = profile.defaultCurrency || quoteCurrency.value || 'CNY'
      targetMargin.value = Number(profile.defaultTargetMargin || targetMargin.value || 18)
      quoteForm.currency = profile.defaultCurrency || quoteForm.currency || 'CNY'
      quoteForm.targetMargin = Number(profile.defaultTargetMargin || quoteForm.targetMargin || 18)
      quoteForm.validDays = Number(profile.defaultValidDays || quoteForm.validDays || 14)
      quoteForm.paymentTerms = profile.defaultPaymentTerms || quoteForm.paymentTerms
      quoteForm.deliveryTerms = profile.defaultDeliveryTerms || quoteForm.deliveryTerms
    }
    return customerOverview
  } catch (error) {
    console.warn('加载客户报价档案失败', error)
    return null
  }
}

async function handleQuoteCustomerChange(customerId) {
  await applyQuoteCustomerDefaults(customerId)
}

async function handleQuoteFormCustomerChange(customerId) {
  await applyQuoteCustomerDefaults(customerId)
}

function normalizeQuoteStrategy(strategy) {
  return (strategy || 'cost-plus').replaceAll('-', '_')
}

function resetQuoteWorkspace() {
  selectedQuoteId.value = null
  quoteCustomerId.value = null
  quoteOverview.value = null
  quotePiDraft.value = null
  quotePhase4Dashboard.value = null
  quoteShareLink.value = null
  quoteStrategySimulation.value = null
  quoteDrawerVisible.value = false
  quoteLineDrawerVisible.value = false
  quoteStrategy.value = 'cost-plus'
  quoteCurrency.value = 'CNY'
  targetMargin.value = 18
  taxIncluded.value = true
  activeStepIndex.value = 0
}

async function initializeQuoteFromSelectedCustomer(options = {}) {
  if (quoteOverview.value?.quote?.id) {
    return quoteOverview.value
  }
  const customerId = quoteCustomerId.value
  if (!customerId) {
    ElMessage.info('\u8bf7\u5148\u9009\u62e9\u5ba2\u6237\uff0c\u518d\u521d\u59cb\u5316\u62a5\u4ef7')
    return null
  }
  quoteLoading.value = true
  try {
    const selectedCustomer = quoteCustomers.value.find(customer => customer.id === customerId)
    const customerOverview = await applyQuoteCustomerDefaults(customerId)
    const profile = customerOverview?.quoteProfile
    quoteOverview.value = await createQuote({
      customerId,
      customerName: selectedCustomer?.customerName || '待识别客户',
      quoteTitle: `${selectedCustomer?.customerName || 'RFQ 自动识别'} 报价草稿`,
      currency: quoteCurrency.value || profile?.defaultCurrency || 'CNY',
      pricingStrategy: normalizeQuoteStrategy(quoteStrategy.value),
      targetMargin: targetMargin.value || profile?.defaultTargetMargin || 18,
      validDays: profile?.defaultValidDays || 14,
      paymentTerms: profile?.defaultPaymentTerms,
      deliveryTerms: profile?.defaultDeliveryTerms,
      taxIncluded: taxIncluded.value
    })
    selectedQuoteId.value = quoteOverview.value?.quote?.id || null
    quoteCustomerId.value = quoteOverview.value?.customer?.id || customerId
    activeSessionId.value = selectedQuoteId.value ? `quote-${selectedQuoteId.value}` : ''
    quotePiDraft.value = null
    applyQuoteToControls()
    await refreshQuoteList()
    await loadQuotePhase4()
    ElMessage.success(customerId ? '已按客户初始化报价' : '已自动创建报价草稿，正在等待 RFQ 解析')
    return quoteOverview.value
  } catch (error) {
    console.error(error)
    ElMessage.error('\u521d\u59cb\u5316\u62a5\u4ef7\u5931\u8d25')
    return null
  } finally {
    quoteLoading.value = false
  }
}

function openQuoteDrawer() {
  quoteForm.customerId = quoteCustomerId.value || null
  quoteForm.customerName = ''
  quoteForm.quoteTitle = ''
  quoteForm.currency = quoteCurrency.value || 'CNY'
  quoteForm.targetMargin = targetMargin.value || 18
  quoteForm.validDays = 14
  quoteForm.paymentTerms = '月结 30 天'
  quoteForm.deliveryTerms = '华南仓发货'
  if (quoteForm.customerId) {
    applyQuoteCustomerDefaults(quoteForm.customerId)
  }
  quoteDrawerVisible.value = true
}

async function saveQuoteDraft() {
  quoteLoading.value = true
  try {
    let customerId = quoteForm.customerId
    let customerName = quoteForm.customerName?.trim()
    if (!customerId && !customerName) {
      ElMessage.warning('请先选择客户，或输入新客户名称')
      return
    }
    if (!customerId && customerName) {
      const customerOverview = await createQuoteCustomer({
        customerCode: `CUST-${Date.now()}`,
        customerName,
        customerLevel: 'B',
        region: '未分区',
        ownerName: '销售人员',
        defaultCurrency: quoteForm.currency,
        defaultTargetMargin: quoteForm.targetMargin,
        defaultPaymentTerms: quoteForm.paymentTerms,
        defaultDeliveryTerms: quoteForm.deliveryTerms
      })
      customerId = customerOverview?.customer?.id
      customerName = customerOverview?.customer?.customerName || customerName
    }
    const selectedCustomer = quoteCustomers.value.find(customer => customer.id === customerId)
    quoteOverview.value = await createQuote({
      customerId,
      customerName: selectedCustomer?.customerName || customerName || '未命名客户',
      quoteTitle: quoteForm.quoteTitle || `${selectedCustomer?.customerName || customerName || '客户'} RFQ 报价`,
      currency: quoteForm.currency,
      pricingStrategy: normalizeQuoteStrategy(quoteStrategy.value),
      targetMargin: quoteForm.targetMargin,
      validDays: quoteForm.validDays,
      paymentTerms: quoteForm.paymentTerms,
      deliveryTerms: quoteForm.deliveryTerms,
      taxIncluded: taxIncluded.value
    })
    selectedQuoteId.value = quoteOverview.value?.quote?.id || null
    activeSessionId.value = selectedQuoteId.value ? `quote-${selectedQuoteId.value}` : ''
    quoteDrawerVisible.value = false
    quotePiDraft.value = null
    applyQuoteToControls()
    await refreshQuoteList()
    ElMessage.success('报价单已创建')
  } catch (error) {
    console.error(error)
    ElMessage.error('创建报价单失败')
  } finally {
    quoteLoading.value = false
  }
}

async function refreshQuoteList() {
  quoteList.value = await getQuotes()
  quoteCustomers.value = await getQuoteCustomers()
}

function openLineDrawer(row = null) {
  if (!quoteOverview.value?.quote?.id) {
    ElMessage.info('\u8bf7\u5148\u9009\u62e9\u5ba2\u6237\u5e76\u521d\u59cb\u5316\u62a5\u4ef7\u5355')
    return
  }
  quoteLineForm.id = row?.id || null
  quoteLineForm.customerItemDesc = row?.customerItemDesc || ''
  quoteLineForm.customerPartNo = row?.customerPartNo || ''
  quoteLineForm.quantity = Number(row?.quantity || 1)
  quoteLineForm.unit = row?.unit || 'PCS'
  quoteLineForm.costPrice = row?.costPrice == null ? null : Number(row.costPrice)
  quoteLineForm.unitPrice = row?.unitPrice == null ? null : Number(row.unitPrice)
  quoteLineForm.discountRate = row?.discountRate == null ? 0 : Number(row.discountRate)
  quoteLineForm.remark = row?.remark || ''
  quoteLineDrawerVisible.value = true
}

async function saveQuoteLine() {
  const quoteId = quoteOverview.value?.quote?.id
  if (!quoteId) return
  quoteLoading.value = true
  try {
    const data = {
      customerItemDesc: quoteLineForm.customerItemDesc,
      customerPartNo: quoteLineForm.customerPartNo,
      quantity: quoteLineForm.quantity,
      unit: quoteLineForm.unit,
      costPrice: quoteLineForm.costPrice,
      unitPrice: quoteLineForm.unitPrice,
      discountRate: quoteLineForm.discountRate,
      remark: quoteLineForm.remark
    }
    if (quoteLineForm.id) {
      quoteOverview.value = await updateQuoteLine({ quoteId, lineId: quoteLineForm.id, data })
    } else {
      quoteOverview.value = await addQuoteLine({ quoteId, data })
    }
    quoteLineDrawerVisible.value = false
    activeStepIndex.value = Math.max(activeStepIndex.value, 1)
    await refreshQuoteList()
    ElMessage.success('报价明细已保存')
  } catch (error) {
    console.error(error)
    ElMessage.error('保存报价明细失败')
  } finally {
    quoteLoading.value = false
  }
}

async function handleDeleteQuoteLine(row) {
  const quoteId = quoteOverview.value?.quote?.id
  if (!quoteId || !row?.id) return
  try {
    await ElMessageBox.confirm('删除后该报价明细会从当前报价单移除，合计金额也会重新计算。确认删除吗？', '删除报价明细', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  quoteLoading.value = true
  try {
    quoteOverview.value = await deleteQuoteLine({ quoteId, lineId: row.id })
    await refreshQuoteList()
    ElMessage.success('报价明细已删除')
  } catch (error) {
    console.error(error)
    ElMessage.error('删除报价明细失败')
  } finally {
    quoteLoading.value = false
  }
}

async function handleMatchQuoteProducts() {
  const quoteId = quoteOverview.value?.quote?.id
  if (!quoteId) return
  quoteLoading.value = true
  try {
    quoteOverview.value = await matchQuoteProducts(quoteId)
    await refreshQuoteList()
    ElMessage.success('已生成候选商品并自动选择最高分')
  } catch (error) {
    console.error(error)
    ElMessage.error('商品匹配失败，请确认商品资料库已有可匹配数据')
  } finally {
    quoteLoading.value = false
  }
}

async function handleSelectQuoteCandidate(row, candidateId) {
  const quoteId = quoteOverview.value?.quote?.id
  if (!quoteId || !row?.id || !candidateId) return
  quoteLoading.value = true
  try {
    quoteOverview.value = await selectQuoteMatchCandidate({
      quoteId,
      lineId: row.id,
      candidateId,
      data: { operatorName: 'sales' }
    })
    await refreshQuoteList()
    ElMessage.success('已应用人工选择的候选商品')
  } catch (error) {
    console.error(error)
    ElMessage.error('候选商品应用失败，请确认报价版本未锁定')
  } finally {
    quoteLoading.value = false
  }
}

async function handleMarkTemporaryQuoteProduct(row) {
  const quoteId = quoteOverview.value?.quote?.id
  if (!quoteId || !row?.id) return
  quoteLoading.value = true
  try {
    quoteOverview.value = await markTemporaryQuoteProduct({
      quoteId,
      lineId: row.id,
      data: {
        productName: row.customerItemDesc || row.productName || '临时商品',
        productCode: row.productCode || `TMP-${row.lineNo || Date.now()}`,
        costPrice: row.costPrice,
        operatorName: 'sales'
      }
    })
    await refreshQuoteList()
    ElMessage.success('已将该行标记为临时商品')
  } catch (error) {
    console.error(error)
    ElMessage.error('标记临时商品失败')
  } finally {
    quoteLoading.value = false
  }
}

async function handleRecalculateQuote() {
  const quoteId = quoteOverview.value?.quote?.id
  if (!quoteId) return
  quoteLoading.value = true
  try {
    quoteOverview.value = await calculateQuotePrice({
      quoteId,
      data: {
        strategy: normalizeQuoteStrategy(quoteStrategy.value),
        targetMargin: targetMargin.value,
        taxIncluded: taxIncluded.value
      }
    })
    await refreshQuoteList()
    ElMessage.success('报价已重新计算')
  } catch (error) {
    console.error(error)
    ElMessage.error('重新计算失败，请检查成本和商品匹配')
  } finally {
    quoteLoading.value = false
  }
}

async function handleSubmitQuoteApproval() {
  const quoteId = quoteOverview.value?.quote?.id
  if (!quoteId) return
  quoteLoading.value = true
  try {
    quoteOverview.value = await submitQuoteApproval(quoteId)
    await refreshQuoteList()
    ElMessage.success('报价已提交审批')
  } catch (error) {
    console.error(error)
    ElMessage.error('提交审批失败，请先完成报价计算和风险校验')
  } finally {
    quoteLoading.value = false
  }
}

async function handleExportQuote(format = 'pdf') {
  const quoteId = quoteOverview.value?.quote?.id
  if (!quoteId) return
  quoteLoading.value = true
  try {
    const type = format === 'pptx' ? 'pptx' : format
    const template = quoteTemplates.value.find(t => t.templateType === type)?.templateCode
    quoteOverview.value = await exportQuote({ quoteId, data: { format, templateCode: template } })
    const file = quoteOverview.value?.files?.[0]
    if (file?.id) {
      await downloadQuoteFile({ quoteId, fileId: file.id })
    }
    await refreshQuoteList()
    ElMessage.success(`已生成 ${format.toUpperCase()} 报价文件`)
  } catch (error) {
    console.error(error)
    ElMessage.error('导出报价文件失败，请确认报价已审批通过')
  } finally {
    quoteLoading.value = false
  }
}

async function createDemoQuote() {
  quoteLoading.value = true
  try {
    const customerOverview = await createQuoteCustomer({
      customerCode: `DEMO-${Date.now()}`,
      customerName: '华南客户 A',
      customerLevel: 'A',
      region: '华南制造业',
      ownerName: '销售一组',
      defaultCurrency: quoteCurrency.value,
      defaultTargetMargin: targetMargin.value,
      defaultPaymentTerms: '月结 30 天',
      defaultDeliveryTerms: '华南仓发货'
    })
    quoteOverview.value = await createQuote({
      quoteTitle: '华南客户 A RFQ',
      customerId: customerOverview.customer.id,
      currency: quoteCurrency.value,
      pricingStrategy: normalizeQuoteStrategy(quoteStrategy.value),
      targetMargin: targetMargin.value,
      taxIncluded: taxIncluded.value
    })
    const quoteId = quoteOverview.value.quote.id
    const demoLines = [
      { customerItemDesc: '塑胶外壳 A', customerPartNo: 'CUS-A-001', quantity: 5000, unit: 'PCS', costPrice: 8.4 },
      { customerItemDesc: '控制面板 B', customerPartNo: 'CUS-B-102', quantity: 1000, unit: 'PCS', costPrice: 18.6 },
      { customerItemDesc: '包装彩盒', customerPartNo: 'PKG-BOX', quantity: 5000, unit: 'PCS', costPrice: 1.1 }
    ]
    for (const line of demoLines) {
      quoteOverview.value = await addQuoteLine({ quoteId, data: line })
    }
    selectedQuoteId.value = quoteId
    activeSessionId.value = `quote-${quoteId}`
    activeStepIndex.value = 1
    await refreshQuoteList()
    ElMessage.success('开发演示报价已创建')
  } catch (error) {
    console.error(error)
    ElMessage.error('创建演示报价失败')
  } finally {
    quoteLoading.value = false
  }
  return quoteOverview.value
}

async function goNextQuoteStep() {
  try {
    quoteLoading.value = true
    let quoteId = quoteOverview.value?.quote?.id

    if (activeStep.value.key === 'upload') {
      if (!quoteId || !quoteLines.value.length) {
        ElMessage.info('请先在右侧 AI 对话框上传 RFQ 文件，解析出需求行后再进入下一步')
        return
      }
      activeStepIndex.value = 1
      ElMessage.success('RFQ 已识别，进入客户与商品确认')
      return
    }

    if (!quoteId) {
      ElMessage.info('请先上传 RFQ 或新建报价草稿')
      return
    }

    if (activeStep.value.key === 'confirm') {
      if (!quoteLines.value.length) {
        ElMessage.info('还没有客户需求行，请先上传 RFQ 或手动新增明细')
        return
      }
      quoteOverview.value = await matchQuoteProducts(quoteId)
      await loadQuotePhase4()
      if (quoteMatchedCount.value < quoteLines.value.length) {
        activeStepIndex.value = 1
        ElMessage.warning('还有商品未确认，请选择候选商品或编辑为临时商品')
        return
      }
      activeStepIndex.value = 2
      ElMessage.success('客户与商品已确认，进入数量与价格确认')
    } else if (activeStep.value.key === 'price') {
      quoteOverview.value = await calculateQuotePrice({
        quoteId,
        data: {
          strategy: normalizeQuoteStrategy(quoteStrategy.value),
          targetMargin: targetMargin.value,
          taxIncluded: taxIncluded.value
        }
      })
      activeStepIndex.value = 3
      await loadQuotePhase4()
      ElMessage.success('已保存数量与价格，进入审批输出')
    } else if (activeStep.value.key === 'output') {
      quoteOverview.value = await submitQuoteApproval(quoteId)
      await loadQuotePhase4()
      ElMessage.success('已提交审批，审批通过后可导出报价文件')
    }
    await refreshQuoteList()
  } catch (error) {
    console.error(error)
    ElMessage.error(error?.response?.data?.message || error.message || '\u52a8\u4f5c\u6267\u884c\u5931\u8d25')
  } finally {
    quoteLoading.value = false
  }
}

async function goNextFinanceStep() {
  try {
    if (activeStep.value.key === 'documents') {
      await getFinanceMatchSuggestions({ scope: 'current-week' })
      activeStepIndex.value = 1
      ElMessage.success('已调用 MySQL 财务流水匹配建议接口')
      return
    }
    if (activeStep.value.key === 'match') {
      const draft = await createFinanceReconciliation({
        cashflowNos: ['BK-20260501001', 'PAY-24019'],
        operatorName: '谢捷'
      })
      await confirmFinanceReconciliation(draft.reconciliationId)
      activeStepIndex.value = 2
      ElMessage.success('已创建并确认核销草稿')
      return
    }
    if (activeStep.value.key === 'reconcile') {
      const approval = await createFinanceApproval({
        approvalType: 'payment',
        sourceNo: 'PAY-24019',
        amount: 92400,
        reason: '重复付款风险复核后提交审批',
        applicantName: '财务人员'
      })
      await approveFinanceApproval({ approvalId: approval.id, data: { approverName: '财务主管' } })
      activeStepIndex.value = 3
      ElMessage.success('已完成付款审批模拟并写入 MySQL')
      return
    }
    if (activeStep.value.key === 'invoice') {
      activeStepIndex.value = 4
      ElMessage.success('发票校验结果已进入风险跟进')
      return
    }
    await createFinanceExport({ exportType: 'finance_daily', createdBy: '谢捷' })
    ElMessage.success('已生成财务日报导出任务')
  } catch (error) {
    if (activeStepIndex.value < current.value.steps.length - 1) {
      activeStepIndex.value += 1
    }
    ElMessage.warning('财务真实接口暂不可用，已保持前端流程继续演示')
  }
}

async function loadProductMvp() {
  if (activeKey.value !== 'item') return
  itemLoading.value = true
  try {
    const sessions = await getProductAssistantSessions()
    const itemAssistant = assistants.find(assistant => assistant.key === 'item')
    itemAssistant.sessions = sessions.map(mapProductSession)
    activeSessionId.value = itemAssistant.sessions[0]?.id || ''
    await loadProductTasks(activeSessionId.value || null)
    await loadProductGovernance()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载商品助手数据失败')
  } finally {
    itemLoading.value = false
  }
}

async function loadProductTasks(sessionId) {
  const tasks = await getProductImportTasks(sessionId ? { sessionId } : {})
  itemTasks.value = tasks
  if (!tasks.length) {
    activeTaskId.value = null
    itemOverview.value = null
    applyProductSteps(null)
    return
  }
  activeTaskId.value = tasks[0].id
  const overview = await getProductImportTask(activeTaskId.value)
  applyProductOverview(overview)
}

function switchItemView(view) {
  itemWorkbenchView.value = view
  if (view === 'governance') {
    loadProductGovernance()
  }
}

async function loadProductGovernance() {
  try {
    itemGovernance.value = await getProductGovernanceSummary()
  } catch (error) {
    itemGovernance.value = {}
    console.warn('商品治理概览暂不可用', error)
  }
}

async function openImportTask(task) {
  activeTaskId.value = task.id
  const overview = await getProductImportTask(task.id)
  applyProductOverview(overview)
  itemWorkbenchView.value = 'import'
  activeStepIndex.value = getStepIndexByTaskStatus(overview.task)
}

function viewTaskProducts(task) {
  router.push({ path: '/knowflow/erp/products', query: { sourceTaskId: task.id } })
}

function handleViewCurrentTaskProducts() {
  if (activeTaskId.value) {
    router.push({ path: '/knowflow/erp/products', query: { sourceTaskId: activeTaskId.value } })
    return
  }
  router.push('/knowflow/erp/products')
}

function handleProductRowAction(row) {
  if (activeStep.value.key === 'mapping') {
    openMappingEditor(row)
    return
  }
  openRowEditor(row)
}

function openMappingEditor(row) {
  Object.assign(mappingForm, {
    id: row.id,
    sourceColumn: row.source,
    targetField: row.targetField || '',
    transformRule: row.transformRule || ''
  })
  mappingDrawerVisible.value = true
}

async function saveMapping() {
  if (!activeTaskId.value || !mappingForm.id) return
  mappingSaving.value = true
  try {
    const overview = await updateProductImportMapping({
      taskId: activeTaskId.value,
      mappingId: mappingForm.id,
      data: {
        targetField: mappingForm.targetField,
        mappingStatus: 'manual',
        transformRule: mappingForm.transformRule
      }
    })
    applyProductOverview(overview)
    mappingDrawerVisible.value = false
    ElMessage.success('字段映射已更新')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存字段映射失败')
  } finally {
    mappingSaving.value = false
  }
}

function openRowEditor(row) {
  const raw = row.raw || row
  Object.assign(rowForm, {
    id: raw.id,
    productCode: raw.productCode || '',
    productName: raw.productName || '',
    productType: raw.productType || '',
    categoryName: raw.categoryName || '',
    specModel: raw.specModel || '',
    unit: raw.unit || '',
    material: raw.material || '',
    color: raw.color || '',
    customerPartNo: raw.customerPartNo || '',
    supplierPartNo: raw.supplierPartNo || '',
    salePrice: raw.salePrice || '',
    errorSummary: raw.errorSummary || ''
  })
  rowDrawerVisible.value = true
}

async function saveRow() {
  if (!activeTaskId.value || !rowForm.id) return
  rowSaving.value = true
  try {
    const overview = await updateProductImportRow({
      taskId: activeTaskId.value,
      rowId: rowForm.id,
      data: {
        productCode: rowForm.productCode,
        productName: rowForm.productName,
        productType: rowForm.productType,
        categoryName: rowForm.categoryName,
        specModel: rowForm.specModel,
        unit: rowForm.unit,
        material: rowForm.material,
        color: rowForm.color,
        customerPartNo: rowForm.customerPartNo,
        supplierPartNo: rowForm.supplierPartNo,
        salePrice: rowForm.salePrice
      }
    })
    applyProductOverview(overview)
    rowDrawerVisible.value = false
    ElMessage.success('商品草稿行已修正并重新校验')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存商品草稿行失败')
  } finally {
    rowSaving.value = false
  }
}

async function loadProductAiSuggestions() {
  if (!activeTaskId.value) {
    ElMessage.info('请先创建或打开商品导入任务')
    return
  }
  try {
    if (activeStep.value.key === 'mapping') {
      itemAiSuggestions.value = await getProductAiMappingSuggestions(activeTaskId.value)
    } else {
      itemAiSuggestions.value = await getProductAiFixSuggestions(activeTaskId.value)
    }
    ElMessage.success('已生成商品助手结构化建议')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '生成 AI 建议失败')
  }
}

async function createProductTaskAndRefresh() {
  itemLoading.value = true
  try {
    const overview = await createProductImportTask({
      sessionId: activeSessionId.value || undefined,
      taskName: `商品资料导入 ${new Date().toLocaleString()}`
    })
    applyProductOverview(overview)
    await loadProductMvp()
    activeTaskId.value = overview.task.id
    applyProductOverview(overview)
    activeStepIndex.value = 0
    ElMessage.success('已创建商品导入任务')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '创建任务失败')
  } finally {
    itemLoading.value = false
  }
}

async function goNextProductStep() {
  if (!activeTaskId.value) {
    await createProductTaskAndRefresh()
    return
  }
  try {
    let overview
    if (activeStepIndex.value === 1) {
      // 字段映射 → 商品校验
      overview = await validateProductImportTask(activeTaskId.value)
    } else if (activeStepIndex.value === 2) {
      // 商品校验 → 直接确认并导入
      await confirmProductImportTask(activeTaskId.value)
      overview = await importProductImportTask(activeTaskId.value)
      ElMessage.success('已写入 product 商品主表')
    } else if (activeStepIndex.value === 3) {
      // 导入完成：跳转商品列表
      router.push({ path: '/knowflow/erp/products', query: { sourceTaskId: activeTaskId.value } })
      return
    } else {
      // 上传资料阶段：刷新任务
      overview = await getProductImportTask(activeTaskId.value)
    }
    if (overview) {
      applyProductOverview(overview)
      if (activeStepIndex.value < 3) {
        activeStepIndex.value += 1
      }
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '操作失败')
  }
}

function getItemPhase() {
  const t = itemOverview.value?.task || {}
  if (t.id) return productPhaseFromTask(t)

  if (activeKey.value === 'item' && activeStepIndex.value >= 0) {
    const map = ['idle', 'mapping', 'validating', 'completed']
    return map[activeStepIndex.value] || 'idle'
  }

  return 'idle'
}

function productPhaseFromTask(t) {
  if (t.status === 'imported' || t.status === 'completed') return 'completed'
  if (t.status === 'confirmed') return 'confirming'
  if (t.status === 'validated' || t.currentStep === 'confirm') return 'confirming'
  if (t.currentStep === 'validate' || (t.totalRows > 0 && t.status !== 'mapping')) return 'validating'
  if (t.currentStep === 'mapping' || t.status === 'mapping' || t.status === 'parsing') return 'mapping'
  return 'idle'
}

async function handleSaveMapping({ mappingId, targetField }) {
  if (!activeTaskId.value || !mappingId) return
  itemLoading.value = true
  try {
    const overview = await updateProductImportMapping({
      taskId: activeTaskId.value,
      mappingId: mappingId,
      data: {
        targetField: targetField,
        mappingStatus: targetField ? 'manual' : 'ignored',
        transformRule: ''
      }
    })
    applyProductOverview(overview)
    ElMessage.success('字段映射已更新')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存字段映射失败')
  } finally {
    itemLoading.value = false
  }
}

async function handleResetMapping() {
  if (!activeTaskId.value) return
  itemLoading.value = true
  try {
    const overview = await getProductImportTask(activeTaskId.value)
    applyProductOverview(overview)
    ElMessage.success('已重新加载字段映射')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '重新识别失败')
  } finally {
    itemLoading.value = false
  }
}

async function handleReValidate() {
  if (!activeTaskId.value) return
  itemLoading.value = true
  try {
    const overview = await validateProductImportTask(activeTaskId.value)
    applyProductOverview(overview)
    ElMessage.success('已重新校验')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '校验失败')
  } finally {
    itemLoading.value = false
  }
}

async function handleRunDedup() {
  if (!activeTaskId.value) return
  itemLoading.value = true
  try {
    const overview = await runProductDedupCheck(activeTaskId.value)
    applyProductOverview(overview)
    const count = (overview?.rows || []).filter(row => row.aiDedupStatus === 'suspect').length
    ElMessage.success(count > 0 ? `语义判重完成，发现 ${count} 行疑似重复` : '语义判重完成，未发现疑似重复')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '语义判重失败')
  } finally {
    itemLoading.value = false
  }
}

async function handleDedupDecision(payload) {
  if (!activeTaskId.value || !payload?.rowId) return
  const actionText = {
    update_existing: '更新已有商品',
    merge_batch: '合并本批重复行',
    create_new: '作为新商品导入',
    not_duplicate: '标记为非重复',
    skip: '跳过该行'
  }[payload.decisionType] || '处理判重候选'
  try {
    await ElMessageBox.confirm(`确认要将该候选判定为「${actionText}」吗？`, '判重人工决策', {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      type: payload.decisionType === 'skip' ? 'warning' : 'info'
    })
  } catch {
    return
  }
  itemLoading.value = true
  try {
    const overview = await decideProductDedupCandidate({
      taskId: activeTaskId.value,
      data: {
        ...payload,
        operatorId: 0,
        operatorName: '商品主管',
        reason: actionText
      }
    })
    applyProductOverview(overview)
    ElMessage.success('判重决策已保存并重新校验')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '判重决策失败')
  } finally {
    itemLoading.value = false
  }
}

async function handleRunCleanup() {
  if (!activeTaskId.value) return
  itemLoading.value = true
  try {
    const overview = await runProductAiCleanup(activeTaskId.value)
    applyProductOverview(overview)
    const count = (overview?.rows || []).filter(row => row.aiNormalizedJson).length
    ElMessage.success(count > 0 ? `AI 清洗完成，已标准化 ${count} 行` : 'AI 清洗完成，暂无需要标准化的数据')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || 'AI 清洗失败')
  } finally {
    itemLoading.value = false
  }
}

async function handleRestoreCleanup({ rowId, fieldName }) {
  if (!activeTaskId.value || !rowId) return
  itemLoading.value = true
  try {
    const overview = await restoreProductCleanup({
      taskId: activeTaskId.value,
      rowId,
      fieldName
    })
    applyProductOverview(overview)
    ElMessage.success('已还原 AI 清洗结果')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '还原 AI 清洗失败')
  } finally {
    itemLoading.value = false
  }
}

async function handleApplyErrorFix(error) {
  if (!activeTaskId.value || !error?.id) return
  itemLoading.value = true
  try {
    const overview = await applyProductErrorFix({
      taskId: activeTaskId.value,
      errorId: error.id
    })
    applyProductOverview(overview)
    ElMessage.success('AI 修复已应用并重新校验')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || err.message || 'AI 修复失败')
  } finally {
    itemLoading.value = false
  }
}

function handleBackStep() {
  const phase = getItemPhase()
  if (phase === 'confirming') {
    ElMessage.info('如需修正错误行，请前往商品资料页面编辑具体商品')
  } else if (phase === 'validating') {
    ElMessage.info('如需调整字段映射，请重新上传文件')
  }
}

async function handleConfirmImport() {
  if (!activeTaskId.value) return
  try {
    await ElMessageBox.confirm(
      '确认后将正式写入商品主表，此操作不可撤销。是否继续？',
      '二次确认',
      { confirmButtonText: '确认写入', cancelButtonText: '返回修正', type: 'warning' }
    )
    await goNextProductStep()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '确认失败')
    }
  }
}

function handleDownloadFailed() {
  const failedRows = buildFailedProductCsvRows()
  if (!failedRows.length) {
    ElMessage.warning('当前任务没有可下载的失败行')
    return
  }

  const header = ['行号', '商品编码', '商品名称', '错误摘要', '建议修复']
  const csvRows = [header, ...failedRows].map(row => row.map(escapeCsvCell).join(','))
  const csvContent = `\uFEFF${csvRows.join('\r\n')}`
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  const taskNo = itemOverview.value?.task?.taskNo || activeTaskId.value || 'current'
  link.href = url
  link.download = `product-import-failed-rows-${taskNo}.csv`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
  ElMessage.success(`已下载 ${failedRows.length} 条失败行`)
}

function buildFailedProductCsvRows() {
  const overview = itemOverview.value || {}
  const rows = overview.rows || []
  const errors = (overview.errors || []).filter(error => error.resolved !== true)
  const rowById = new Map(rows.map(row => [row.id, row]))
  const grouped = new Map()

  errors.forEach(error => {
    const key = error.rowId || `error-${error.id}`
    if (!grouped.has(key)) {
      grouped.set(key, { row: rowById.get(error.rowId) || null, errors: [] })
    }
    grouped.get(key).errors.push(error)
  })

  rows
    .filter(row => row.rowStatus === 'error' || row.errorSummary)
    .forEach(row => {
      if (!grouped.has(row.id)) {
        grouped.set(row.id, { row, errors: [] })
      }
    })

  return Array.from(grouped.values()).map(({ row, errors: rowErrors }) => {
    const errorSummary = rowErrors.length
      ? rowErrors.map(error => error.errorMessage || error.errorType || error.fieldName || '校验失败').join('；')
      : row?.errorSummary || row?.rowStatus || '导入失败'
    const suggestion = rowErrors.length
      ? rowErrors.map(error => error.suggestion || error.fixExplanation || '请补齐或修正该行后重新导入').join('；')
      : '请补齐或修正该行后重新导入'

    return [
      row?.rowIndex ?? '',
      row?.productCode || '',
      row?.productName || '',
      errorSummary,
      suggestion
    ]
  })
}

function escapeCsvCell(value) {
  const text = String(value ?? '')
  if (/[",\r\n]/.test(text)) {
    return `"${text.replace(/"/g, '""')}"`
  }
  return text
}

async function handleNewTask() {
  await createProductTaskAndRefresh()
}

function applyProductOverview(overview) {
  itemOverview.value = overview
  activeTaskId.value = overview?.task?.id || activeTaskId.value
  itemAiSuggestions.value = []
  if (activeKey.value === 'item') {
    activeStepIndex.value = getStepIndexByTaskStatus(overview?.task || {})
  }
  applyProductSteps(overview)
}

function applyProductSteps(overview) {
  const itemAssistant = assistants.find(assistant => assistant.key === 'item')
  itemAssistant.steps = buildProductSteps(overview)
}

function getStepIndexByTaskStatus(task = {}) {
  if (task.status === 'imported' || task.status === 'completed') return 3
  if (task.status === 'confirmed' || task.status === 'validated' || task.currentStep === 'confirm') return 2
  if (task.totalRows > 0 || task.currentStep === 'validate') return 2
  if (task.currentStep === 'mapping' || task.status === 'mapping' || task.status === 'parsing') return 1
  return 0
}

function buildProductSteps(overview) {
  const task = overview?.task || {}
  const files = overview?.files || []
  const mappings = overview?.mappings || []
  const rows = overview?.rows || []
  const errors = overview?.errors || []
  const errorRisks = errors.length
    ? errors.slice(0, 5).map(error => ({
        level: error.errorLevel === 'error' ? 'danger' : 'warning',
        title: error.fieldName || error.errorType,
        text: error.errorMessage
      }))
    : [{ level: 'info', title: '真实数据', text: '当前步骤数据来自 MySQL，未使用静态模拟导入结果。' }]

  return [
    {
      key: 'upload',
      title: '上传资料',
      subtitle: 'Excel / CSV / PDF / PPT / 图片',
      detail: '接收商品资料文件，记录来源、格式、大小和解析状态。',
      state: files.length ? 'done' : 'active',
      stateText: files.length ? '已上传' : '待上传',
      metrics: [
        { label: '文件数', value: String(files.length), hint: '来自 erp_ai_file' },
        { label: '总行数', value: String(task.totalRows || 0), hint: '解析后统计' },
        { label: '当前任务', value: task.taskNo || '-', hint: task.status || '未创建' }
      ],
      tableTitle: '文件接收清单',
      columns: [
        { prop: 'name', label: '文件名', width: 170 },
        { prop: 'type', label: '类型', width: 90 },
        { prop: 'size', label: '大小', width: 90 },
        { prop: 'status', label: '解析状态', width: 120 }
      ],
      rows: files.map(file => ({
        name: file.originalName,
        type: file.fileType,
        size: formatBytes(file.fileSize),
        status: file.parseStatus
      })),
      risks: files.length ? [{ level: 'info', title: '上传完成', text: '结构化表格、本地文档文本和图片 OCR 会统一进入 AI 商品抽取。' }] : [{ level: 'warning', title: '等待上传', text: '请上传 Excel、CSV、PDF、PPT 或商品资料图片。' }],
      actions: ['上传商品资料', '查看任务详情']
    },
    {
      key: 'mapping',
      title: '字段映射',
      subtitle: '源字段映射',
      detail: '后端根据表头自动映射 ERP 商品字段，后续可增加 AI 字段推断。',
      state: mappings.length ? 'done' : 'active',
      stateText: mappings.length ? '已识别' : '待识别',
      metrics: [
        { label: '字段数', value: String(mappings.length), hint: '来自 product_import_mapping' },
        { label: '已映射', value: String(mappings.filter(item => item.targetField).length), hint: '目标 ERP 字段' },
        { label: '忽略字段', value: String(mappings.filter(item => !item.targetField).length), hint: '可后续人工调整' }
      ],
      tableTitle: '字段映射表',
      columns: [
        { prop: 'source', label: '源文件列', width: 140 },
        { prop: 'target', label: 'ERP 字段', width: 140 },
        { prop: 'confidence', label: '置信度', width: 90 },
        { prop: 'status', label: '状态', width: 110 }
      ],
      rows: mappings.map(mapping => ({
        id: mapping.id,
        source: mapping.sourceColumn,
        targetField: mapping.targetField || '',
        target: mapping.targetFieldName || mapping.targetField || '-',
        confidence: `${mapping.confidence || 0}%`,
        status: mapping.mappingStatus,
        mappingStatus: mapping.mappingStatus,
        transformRule: mapping.transformRule || ''
      })),
      rowAction: '调整',
      risks: mappings.length ? [{ level: 'info', title: '字段映射', text: '未映射字段不会写入商品主表，可人工调整后重新校验。' }] : [{ level: 'warning', title: '无字段', text: '上传并解析资料后才会生成字段映射。' }],
      actions: ['重新上传', '重新校验']
    },
    {
      key: 'validate',
      title: '商品校验',
      subtitle: '必填 / 重复',
      detail: '校验商品编码、名称、单位和重复商品，错误行不能导入 product。',
      state: errors.length ? 'warning' : rows.length ? 'done' : 'active',
      stateText: errors.length ? '存在风险' : rows.length ? '校验通过' : '待校验',
      metrics: [
        { label: '商品行', value: String(task.totalRows || rows.length), hint: '来自 product_import_row' },
        { label: '可导入', value: String(task.validRows || 0), hint: '无阻断错误' },
        { label: '错误行', value: String(task.errorRows || 0), hint: '需修正' }
      ],
      tableTitle: '商品草稿行',
      columns: commonItemColumns,
      rows: rows.map(row => ({
        id: row.id,
        code: row.productCode || '-',
        name: row.productName || '-',
        type: row.productType || '-',
        spec: row.specModel || '-',
        status: row.rowStatus,
        raw: row
      })),
      rowAction: '修正',
      risks: errorRisks,
      actions: ['执行校验', '查看错误']
    },
    {
      key: 'write',
      title: '导入完成',
      subtitle: '写入 product',
      detail: '把已确认的商品草稿写入 MySQL 的 product 商品主表。',
      state: task.status === 'imported' ? 'done' : 'active',
      stateText: task.status === 'imported' ? '已写入' : '待写入',
      metrics: [
        { label: '已导入', value: String(task.importedCount || 0), hint: 'product 表记录' },
        { label: '失败', value: String(task.failedCount || 0), hint: '写入失败行' },
        { label: '审计', value: task.id ? '开启' : '-', hint: 'product_import_audit_log' }
      ],
      tableTitle: '写入结果预览',
      columns: commonItemColumns,
      rows: rows.map(row => ({
        id: row.id,
        code: row.productCode || '-',
        name: row.productName || '-',
        type: row.productType || '-',
        spec: row.specModel || '-',
        status: row.importedProductId ? `已写入 #${row.importedProductId}` : row.rowStatus,
        raw: row
      })),
      risks: [{ level: 'warning', title: '正式写入', text: '该步骤会真实新增或更新 MySQL product 表。' }],
      actions: ['确认写入', '查看审计日志']
    }
  ]
}

function mapProductSession(session) {
  return {
    id: session.id,
    title: session.title,
    status: session.status,
    time: formatDateTime(session.updatedAt || session.createdAt)
  }
}

function formatBytes(value) {
  const bytes = Number(value || 0)
  if (bytes < 1024) return `${bytes}B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)}KB`
  return `${(bytes / 1024 / 1024).toFixed(1)}MB`
}

function formatDateTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

function baseStep(key, title, subtitle, detail, state = 'active') {
  return {
    key,
    title,
    subtitle,
    detail,
    state,
    stateText: state === 'warning' ? '需确认' : '进行中',
    metrics: [
      { label: '任务数', value: '12', hint: '当前范围' },
      { label: '风险项', value: state === 'warning' ? '3' : '1', hint: '需人工确认' },
      { label: '完成度', value: '68%', hint: '前端模拟' }
    ],
    tableTitle: title + '明细',
    columns: [
      { prop: 'object', label: '业务对象', width: 140 },
      { prop: 'source', label: '来源', width: 120 },
      { prop: 'result', label: 'AI 结果', width: 150 },
      { prop: 'status', label: '状态', width: 100 }
    ],
    rows: [],
    risks: [
      { level: state === 'warning' ? 'warning' : 'info', title: '人工确认', text: '关键业务动作需要用户确认后才能写入 ERP。' }
    ],
    actions: ['查看来源', '让 AI 解释', '标记为已确认']
  }
}

function buildQuoteWorkflowSteps() {
  const progressIndex = getQuoteProgressIndex()
  return makeQuoteSteps().map((step, index) => {
    const isActive = index === activeStepIndex.value
    const isDone = progressIndex > index
    const isBlocked = index > progressIndex && index > activeStepIndex.value
    return {
      ...step,
      state: isDone ? 'done' : isBlocked ? 'warning' : step.state,
      stateText: isDone ? '已完成' : isActive ? '当前任务' : isBlocked ? '等待上一步' : '待处理'
    }
  })
}

function getQuoteProgressIndex() {
  const status = quoteOverview.value?.quote?.quoteStatus || ''
  const hasQuote = !!quoteOverview.value?.quote?.id
  const hasDemand = quoteLines.value.length > 0
  const hasConfirmedProduct = quoteMatchedCount.value === quoteLines.value.length && quoteLines.value.length > 0
  const hasPrice = quotePricedCount.value > 0 || Number(quoteOverview.value?.quote?.totalAmount || 0) > 0 || ['priced', 'pending_approval', 'approved', 'sent', 'exported'].includes(status)
  const hasOutput = ['pending_approval', 'approved', 'sent', 'exported'].includes(status) || (quoteOverview.value?.approvals || []).length > 0
  if (hasOutput) return 3
  if (hasPrice) return 3
  if (hasConfirmedProduct || ['customer_product_confirmed', 'priced'].includes(status)) return 2
  if (hasQuote && hasDemand) return 1
  return 0
}

function makeQuoteSteps() {
  return [
    quoteStep({
      key: 'upload',
      title: '上传识别',
      subtitle: 'RFQ / 聊天上传',
      detail: '从聊天框上传 RFQ 示例文件，AI 创建报价草稿并识别客户需求。',
      metrics: [
        { label: '入口', value: '聊天框', hint: '上传文件即进入解析' },
        { label: '草稿', value: '自动', hint: '无客户也可先建草稿' },
        { label: '下一步', value: '客户与商品确认', hint: '解析完成后自动进入' }
      ],
      tableTitle: '报价启动工作台',
      rows: [],
      quoteTitle: '上传与识别',
      quoteHint: '第一步只处理 RFQ 接收和 AI 识别，不做价格确认和正式导出',
      quoteCards: [
        { label: '文件', value: '等待上传', hint: 'RFQ / Excel / PDF / 图片', level: 'warning' },
        { label: '报价草稿', value: '自动创建', hint: '生成 quote_id', level: 'normal' },
        { label: 'AI 任务', value: '识别需求', hint: '抽取客户需求行', level: 'normal' }
      ],
      approvals: [
        { title: '上传入口', text: '请从右侧 AI 对话框或顶部按钮上传客户 RFQ 示例文件。', level: 'info' },
        { title: '客户可后补', text: '未选择客户时会先创建待识别客户草稿，解析后再补齐客户档案。', level: 'warning' }
      ],
      actions: ['上传询价文件', '选择客户', '新建报价草稿']
    }),
    quoteStep({
      key: 'confirm',
      title: '客户与商品确认',
      subtitle: '客户 / ERP 商品',
      detail: '确认客户、联系人、报价基础信息和 ERP 商品匹配结果，完成后进入数量与价格确认。',
      metrics: [
        { label: '客户', value: quoteOverview.value?.quote?.customerName || '待确认', hint: quoteOverview.value?.customer?.customerLevel || '客户档案可后补' },
        { label: '商品行', value: quoteLines.value.length, hint: `${quoteMatchedCount.value} 行已确认商品` },
        { label: '待处理', value: Math.max(quoteLines.value.length - quoteMatchedCount.value, 0), hint: '未确认商品会阻断下一步' }
      ],
      tableTitle: '客户与商品信息',
      rows: [
        { item: '华南客户 A', demand: '月结 30 天 / CNY', match: '客户信息待确认', cost: '-', price: '-', margin: '-', status: '客户' },
        { item: '塑胶外壳 A', demand: '客户料号 CUS-A-001', match: 'ERP 商品待确认', cost: '-', price: '-', margin: '-', status: '商品' }
      ],
      quoteTitle: '客户与商品',
      quoteHint: '这一页合并确认客户和商品信息，不修改报价单价',
      quoteCards: [
        { label: '客户信息', value: quoteOverview.value?.quote?.customerName || '待确认', hint: '客户可后补', level: 'normal' },
        { label: '商品确认', value: `${quoteMatchedCount.value}/${quoteLines.value.length}`, hint: '匹配或临时商品', level: quoteMatchedCount.value === quoteLines.value.length ? 'normal' : 'warning' },
        { label: '报价基础', value: quoteCurrency.value, hint: `${taxIncluded.value ? '含税' : '未税'} / ${targetMargin.value}% 毛利`, level: 'normal' }
      ],
      state: 'warning',
      approvals: [
        { title: '商品确认', text: '未匹配商品需要选择候选或编辑为临时商品后才能进入价格确认。', level: 'warning' },
        { title: '客户信息', text: '客户名称、币种、税率和付款条件可先用默认值，后续再补齐客户档案。', level: 'info' }
      ],
      actions: ['确认客户', '选择商品', '进入数量与价格确认']
    }),
    quoteStep({
      key: 'price',
      title: '数量与价格确认',
      subtitle: '数量 / 单价',
      detail: '确认报价数量、报价单价、折扣、税率和交期，修改后重新计算金额和毛利。',
      metrics: [
        { label: '目标毛利', value: '18%', hint: '成本加成策略' },
        { label: '低毛利行', value: '1', hint: '需主管审批' },
        { label: '报价合计', value: '￥68,420', hint: '含税预估' }
      ],
      tableTitle: '报价数量与价格',
      rows: [
        { item: '塑胶外壳 A', demand: '5,000 PCS', match: 'PL-HSG-22', cost: '￥8.40', price: '￥10.20', margin: '17.6%', status: '可报价' },
        { item: '控制面板 B', demand: '1,000 PCS', match: '临时商品', cost: '￥18.60', price: '￥22.80', margin: '18.4%', status: '草稿' },
        { item: '包装彩盒', demand: '5,000 PCS', match: 'PK-BOX-008', cost: '￥1.10', price: '￥1.26', margin: '12.7%', status: '需审批' }
      ],
      quoteTitle: '数量与价格',
      quoteHint: '这一页可以修改报价数量、报价单价、折扣、税率和交期',
      quoteCards: [
        { label: '平均毛利', value: '17.9%', hint: '接近目标毛利', level: 'normal' },
        { label: '历史价偏差', value: '+3.2%', hint: '同客户 90 天内', level: 'normal' },
        { label: '低毛利提醒', value: '1 行', hint: '包装彩盒需审批', level: 'danger' }
      ],
      priceBands: [
        { name: '成本加成建议', source: '标准成本 + 18% 目标毛利', score: 78, value: '￥68,420' },
        { name: '历史报价参考', source: '同客户近 90 天报价', score: 66, value: '￥66,280 - ￥70,100' },
        { name: '阶梯价', source: '5k 数量档', score: 72, value: '￥67,910' }
      ],
      approvals: [
        { title: '主管审批', text: '包装彩盒毛利低于目标 5.3%，导出前需审批。', level: 'warning' },
        { title: '价格依据', text: '报价引用标准成本、历史成交价和当前库存覆盖率。', level: 'info' }
      ],
      actions: ['改数量', '改单价', '进入审批输出']
    }),
    quoteStep({
      key: 'output',
      title: '审批输出',
      subtitle: 'PDF / PPT / Excel',
      detail: '提交审批、查看审批状态，并导出客户报价文件。',
      metrics: [
        { label: '输出格式', value: '2', hint: 'PDF / Excel' },
        { label: '审批状态', value: '待提交', hint: '1 个毛利审批项' },
        { label: '版本', value: 'V1', hint: '当前报价草稿' }
      ],
      tableTitle: '审批与输出包',
      rows: [
        { item: '客户报价单.pdf', demand: '正式报价模板', match: '待审批', cost: '-', price: '￥68,420', margin: '17.9%', status: '可生成' },
        { item: '报价明细.xlsx', demand: '内部成本明细', match: '含计算依据', cost: '已隐藏客户版', price: '￥68,420', margin: '17.9%', status: '可导出' },
        { item: '方案报价.pptx', demand: '销售展示版', match: '含图片与条款', cost: '-', price: '￥68,420', margin: '17.9%', status: '可生成' }
      ],
      quoteTitle: '审批与导出',
      quoteHint: '这一页只处理审批和报价文件导出',
      quoteCards: [
        { label: '客户版', value: 'PDF', hint: '隐藏成本与毛利', level: 'normal' },
        { label: '内部版', value: 'Excel', hint: '保留计算依据', level: 'normal' },
        { label: '审批', value: quoteOverview.value?.quote?.quoteStatus || '待提交', hint: '风险报价需审批', level: 'warning' }
      ],
      approvals: [
        { title: '发送前确认', text: '导出正式 PDF 前需要销售主管审批低毛利行。', level: 'warning' },
        { title: '审计记录', text: '系统会记录来源文件、策略、人工调整和导出版本。', level: 'info' }
      ],
      actions: ['提交审批', '导出 PDF', '导出 Excel']
    })
  ]
}

function quoteStep(config) {
  const step = baseStep(config.key, config.title, config.subtitle, config.detail, config.state)
  step.stateText = config.state === 'done' ? '已完成' : config.state === 'warning' ? '需确认' : '进行中'
  step.metrics = config.metrics
  step.tableTitle = config.tableTitle
  step.columns = [
    { prop: 'item', label: '客户需求 / 文件', width: 150 },
    { prop: 'demand', label: '数量 / 条件', width: 130 },
    { prop: 'match', label: '匹配结果', width: 150 },
    { prop: 'cost', label: '成本', width: 90 },
    { prop: 'price', label: '建议价', width: 110 },
    { prop: 'margin', label: '毛利', width: 90 },
    { prop: 'status', label: '状态', width: 100 }
  ]
  step.rows = config.rows
  step.risks = config.approvals || [
    { level: config.state === 'warning' ? 'danger' : 'info', title: '人工确认', text: '报价关键字段、低毛利和未匹配商品必须由业务人员确认。' },
    { level: 'warning', title: '价格依据', text: '正式报价需要保留成本、历史价、客户等级和人工调整记录。' }
  ]
  step.actions = config.actions
  step.quoteTitle = config.quoteTitle
  step.quoteHint = config.quoteHint
  step.quoteCards = config.quoteCards
  step.priceBands = config.priceBands || [
    { name: '成本加成建议', source: '标准成本 + 目标毛利', score: 70, value: '待计算' },
    { name: '历史报价参考', source: '同客户 / 同商品', score: 52, value: '待匹配' },
    { name: '库存现货价', source: '可用库存与呆滞库存', score: 36, value: '待确认' }
  ]
  step.preview = config.preview || {
    no: 'QT-20260501-001',
    validUntil: '2026-05-15',
    total: '￥68,420',
    status: config.state === 'warning' ? '存在阻断项' : '草稿预览',
    note: '含 13% 税，月结 30 天，华南仓发货'
  }
  step.approvals = config.approvals || [
    { title: '报价边界', text: 'AI 可生成建议价，但正式发送必须人工确认。', level: 'info' },
    { title: '风险控制', text: '成本缺失、毛利过低和未匹配商品会阻断正式导出。', level: 'warning' }
  ]
  return step
}

function makePlanStep(key, title, subtitle, detail, state) {
  const step = baseStep(key, title, subtitle, detail, state)
  step.columns = [
    { prop: 'object', label: '订单 / 工序', width: 150 },
    { prop: 'source', label: '设备 / 产线', width: 120 },
    { prop: 'result', label: '计划结果', width: 170 },
    { prop: 'status', label: '风险', width: 100 }
  ]

  const planData = {
    orders: {
      stateText: '待选择',
      metrics: [
        { label: '待排订单', value: '18', hint: '含 3 个急单' },
        { label: '目标准交率', value: '96%', hint: '优先 A 类客户' },
        { label: '计划周期', value: '6 天', hint: '05-02 至 05-08' }
      ],
      tableTitle: '订单池与优先级',
      rows: [
        { object: 'SO-24018 / 外壳胶件', source: '华南客户 A', result: '05-06 交付 / 3200 PCS', status: '急单' },
        { object: 'SO-24019 / 控制面板', source: '华东客户 B', result: '05-08 交付 / 1800 PCS', status: '正常' },
        { object: 'SO-24022 / 包装套件', source: '出口客户 C', result: '05-07 交付 / 5000 PCS', status: '锁定' }
      ],
      risks: [
        { level: 'warning', title: '急单占用', text: 'SO-24018 会抢占注塑 A 线 14 小时，可能影响 SO-24019 首件时间。' },
        { level: 'info', title: '排产目标', text: '当前目标为保交期，系统会优先保障交期近、客户等级高、已锁定订单。' }
      ],
      actions: ['筛选订单池', '锁定关键订单', '读取工艺路线'],
      explain: '先按客户等级、交期和锁定状态排序，再把可齐套订单放入本周有限产能窗口。急单会优先进入注塑 A 线，但保留喷涂缓冲。',
      readinessSummary: '3 类输入待确认',
      readiness: [
        { name: '订单池', detail: '18 张销售订单，已排除 2 张未审批订单', status: '可用', level: 'ok' },
        { name: '工艺路线', detail: '注塑、喷涂、组装路线已匹配', status: '完整', level: 'ok' },
        { name: '约束条件', detail: '急单锁定、喷涂线不加班、周日停机', status: '待确认', level: 'warn' }
      ]
    },
    kit: {
      stateText: '存在缺口',
      metrics: [
        { label: '齐套订单', value: '15/18', hint: '3 单需处理' },
        { label: '缺料项', value: '4', hint: 'ABS / 色粉 / 彩盒' },
        { label: '瓶颈资源', value: '1', hint: '喷涂 B 线' }
      ],
      tableTitle: 'BOM 齐套检查',
      rows: [
        { object: 'SO-24018 / ABS 原料', source: 'BOM 1.2 KG/件', result: '库存 4.2T / 需求 3.8T', status: '齐套' },
        { object: 'SO-24022 / 包装彩盒', source: '采购 PO-8826', result: '05-05 到货 / 缺 900 PCS', status: '缺料' },
        { object: '喷涂 B 线', source: '设备日历', result: '05-03 负荷 94%', status: '瓶颈' }
      ],
      risks: [
        { level: 'danger', title: '包装彩盒缺料', text: 'SO-24022 预计缺 900 PCS，若采购不提前到货，组装工序需后移 0.8 天。' },
        { level: 'warning', title: '喷涂线瓶颈', text: '喷涂 B 线 05-03 已接近满负荷，插单会造成 2 张普通订单延期。' }
      ],
      actions: ['生成缺料清单', '通知采购催料', '复算瓶颈负荷'],
      explain: '齐套检查发现包装彩盒和色粉存在短缺，排程会先安排已齐套订单，并把缺料订单放在预计到货后。',
      readinessSummary: '15 单可直接排产',
      readiness: [
        { name: 'ABS 原料', detail: '库存覆盖 110%，可满足急单', status: '齐套', level: 'ok' },
        { name: '包装彩盒', detail: '缺 900 PCS，采购预计 05-05 到货', status: '缺料', level: 'danger' },
        { name: '喷涂 B 线', detail: '05-03 负荷 94%，换色 3 次', status: '瓶颈', level: 'warn' }
      ]
    },
    schedule: {
      stateText: '初版完成',
      metrics: [
        { label: '准交率', value: '94.6%', hint: '较手工方案 +6.1%' },
        { label: '设备利用率', value: '87%', hint: '注塑 A 线 91%' },
        { label: '延期风险', value: '2 单', hint: '均为普通优先级' }
      ],
      tableTitle: '初版排程结果',
      rows: [
        { object: 'SO-24018 / 注塑', source: '注塑 A 线', result: '05-02 08:00 - 05-02 22:00', status: '锁定' },
        { object: 'SO-24018 / 喷涂', source: '喷涂 B 线', result: '05-03 09:00 - 05-03 18:30', status: '瓶颈' },
        { object: 'SO-24019 / 组装', source: '组装 2 线', result: '05-04 13:00 - 05-05 11:00', status: '正常' }
      ],
      risks: [
        { level: 'warning', title: '普通订单延期', text: 'SO-24026 和 SO-24031 预计各延期 0.5 天，可通过晚班或外协消除。' },
        { level: 'info', title: '换线优化', text: '同色喷涂订单被合并到连续窗口，预计减少 2 次换色。' }
      ],
      actions: ['查看排程依据', '生成备选方案', '进入人工调整'],
      explain: '初版方案把急单前置，喷涂按颜色合批，组装按物料齐套时间顺排；延期风险集中在低优先级普通订单。',
      readinessSummary: '准交率 94.6%',
      readiness: [
        { name: '交期', detail: '16 单准时，2 单低优先级延期', status: '可接受', level: 'warn' },
        { name: '换线', detail: '喷涂换色由 5 次降到 3 次', status: '优化', level: 'ok' },
        { name: '缓冲', detail: '05-06 预留 6 小时异常缓冲', status: '已预留', level: 'ok' }
      ]
    },
    adjust: {
      stateText: '复算中',
      metrics: [
        { label: '手动调整', value: '3', hint: '锁定 1 / 换线 2' },
        { label: '准交率', value: '96.2%', hint: '加班后提升' },
        { label: '加班小时', value: '6h', hint: '喷涂 B 线' }
      ],
      tableTitle: '调整影响复算',
      rows: [
        { object: 'SO-24018 / 喷涂', source: '喷涂 B 线', result: '锁定 05-03 上午窗口', status: '锁定' },
        { object: 'SO-24022 / 组装', source: '组装 1 线', result: '改到 05-05 采购到货后', status: '缺料后置' },
        { object: 'SO-24026 / 喷涂', source: '外协喷涂', result: '释放 4 小时瓶颈产能', status: '建议' }
      ],
      risks: [
        { level: 'warning', title: '加班确认', text: '喷涂 B 线建议 05-03 加班 6 小时，需要车间主管确认。' },
        { level: 'info', title: '外协建议', text: 'SO-24026 可外协喷涂，成本增加 3.2%，但可消除延期。' }
      ],
      actions: ['应用调整', '对比原方案', '撤销上次拖拽'],
      explain: '人工锁定急单后，系统建议把普通喷涂订单转外协，并用 6 小时晚班覆盖瓶颈窗口。',
      readinessSummary: '3 项变更待确认',
      readiness: [
        { name: '急单锁定', detail: 'SO-24018 工序时间不再自动移动', status: '已锁定', level: 'ok' },
        { name: '晚班产能', detail: '喷涂 B 线 05-03 增加 6h', status: '待批', level: 'warn' },
        { name: '外协', detail: 'SO-24026 喷涂外协，成本 +3.2%', status: '待确认', level: 'warn' }
      ]
    },
    publish: {
      stateText: '待发布',
      metrics: [
        { label: '发布工单', value: '24', hint: '覆盖 18 张订单' },
        { label: '需通知', value: '4 组', hint: '生产 / 采购 / 仓储 / 销售' },
        { label: '审计记录', value: '完整', hint: '保留调整原因' }
      ],
      tableTitle: '发布影响确认',
      rows: [
        { object: '生产管理', source: '已确认排程', result: '生成 24 个派工基础任务', status: '待同步' },
        { object: '采购任务', source: '缺料清单', result: '催交包装彩盒 900 PCS', status: '待通知' },
        { object: '销售交期', source: '排程复算', result: '2 单需发送交期风险提醒', status: '待确认' }
      ],
      risks: [
        { level: 'warning', title: '发布后影响', text: '计划发布后会同步生产、采购和仓储任务，建议确认缺料与加班审批。' },
        { level: 'info', title: '审计记录', text: '系统会记录排产目标、人工调整项、AI 建议和最终发布人。' }
      ],
      actions: ['发布生产计划', '下载排产单', '同步生产管理'],
      explain: '发布前需要确认加班、外协、缺料催交和销售延期提醒。确认后将生成车间派工基础数据。',
      readinessSummary: '4 类影响',
      readiness: [
        { name: '生产', detail: '24 个工序任务同步给生产管理模块', status: '待发布', level: 'ok' },
        { name: '采购', detail: '1 条缺料催交任务', status: '待通知', level: 'warn' },
        { name: '销售', detail: '2 张订单需说明延期风险', status: '待确认', level: 'warn' }
      ]
    }
  }

  const ganttRows = [
    {
      resource: '注塑 A 线',
      load: '91% 负荷',
      blocks: [
        { id: 'a-1', title: 'SO-24018 注塑', time: '05-02 08:00', left: 4, width: 22, level: 'locked' },
        { id: 'a-2', title: 'SO-24019 注塑', time: '05-03 08:30', left: 32, width: 18, level: 'normal' },
        { id: 'a-3', title: 'SO-24031 注塑', time: '05-05 09:00', left: 66, width: 16, level: 'normal' }
      ]
    },
    {
      resource: '喷涂 B 线',
      load: '瓶颈 94%',
      blocks: [
        { id: 'b-1', title: '同色合批', time: '05-03 09:00', left: 29, width: 25, level: 'warning' },
        { id: 'b-2', title: '晚班加班', time: '05-03 18:30', left: 55, width: 12, level: 'overtime' }
      ]
    },
    {
      resource: '组装 2 线',
      load: '82% 负荷',
      blocks: [
        { id: 'c-1', title: 'SO-24019 组装', time: '05-04 13:00', left: 48, width: 18, level: 'normal' },
        { id: 'c-2', title: 'SO-24022 组装', time: '05-05 14:00', left: 70, width: 18, level: 'danger' }
      ]
    }
  ]

  Object.assign(step, planData[key], {
    ganttTitle: key === 'orders' || key === 'kit' ? '排产预览' : '生产计划甘特图',
    ganttHint: '按设备 / 产线展示工序时间窗',
    ganttRows
  })
  return step
}

function makeFinanceStep(key, title, subtitle, detail, state) {
  const step = baseStep(key, title, subtitle, detail, state)
  step.columns = [
    { prop: 'object', label: '往来 / 单据', width: 150 },
    { prop: 'source', label: '来源', width: 130 },
    { prop: 'result', label: '金额 / 建议', width: 160 },
    { prop: 'status', label: '风险', width: 110 }
  ]
  const financeData = {
    documents: {
      stateText: '待选择',
      metrics: [
        { label: '应收余额', value: '￥428,600', hint: '含逾期 ￥86,000' },
        { label: '应付余额', value: '￥236,400', hint: '7 天内到期' },
        { label: '待核销', value: '12 笔', hint: '收款 8 / 付款 4' }
      ],
      tableTitle: '应收应付单据',
      rows: [
        { object: '华南客户 A / SO-24018', source: '销项发票 INV-240511', result: '应收 ￥126,000', status: '逾期 5 天' },
        { object: '华东客户 B / SO-24019', source: '未开票销售出库', result: '应收 ￥86,000', status: '待开票' },
        { object: 'ABS 供应商 / PO-8821', source: '进项发票 PINV-8812', result: '应付 ￥92,400', status: '待付款' }
      ],
      risks: [
        { level: 'warning', title: '逾期应收', text: '华南客户 A 已超过账期 5 天，建议生成催收提醒。' },
        { level: 'info', title: '开票缺口', text: '华东客户 B 已出库未开票，需要先确认发票状态。' }
      ],
      actions: ['筛选应收', '筛选应付', '生成待办']
    },
    match: {
      stateText: '建议已生成',
      metrics: [
        { label: '匹配成功', value: '9 笔', hint: '置信度 > 90%' },
        { label: '待确认', value: '3 笔', hint: '摘要或尾差需确认' },
        { label: '金额差异', value: '￥328', hint: '手续费 / 尾差' }
      ],
      tableTitle: '收付款流水匹配建议',
      rows: [
        { object: '银行流水 BK-20260501001', source: '华南客户 A', result: '匹配 SO-24018 / 98%', status: '可核销' },
        { object: '银行流水 BK-20260501008', source: '华东客户 B', result: '疑似预收款 / 74%', status: '需确认' },
        { object: '付款单 PAY-24019', source: 'ABS 供应商', result: '匹配 PO-8821 / 96%', status: '待审批' }
      ],
      risks: [
        { level: 'warning', title: '低置信匹配', text: '华东客户 B 流水摘要未带订单号，建议人工确认后再核销。' },
        { level: 'info', title: '匹配依据', text: 'AI 使用往来单位、金额、日期、摘要、订单号和发票号综合匹配。' }
      ],
      actions: ['接受匹配', '拆分流水', '标记预收']
    },
    reconcile: {
      stateText: '需确认',
      metrics: [
        { label: '核销金额', value: '￥218,400', hint: '本次建议' },
        { label: '尾差', value: '￥128', hint: '需记录原因' },
        { label: '审批项', value: '2', hint: '付款 / 大额' }
      ],
      tableTitle: '核销草稿',
      rows: [
        { object: 'REC-240501 / 华南客户 A', source: 'SO-24018 + INV-240511', result: '核销 ￥126,000', status: '待确认' },
        { object: 'REC-240502 / 华东客户 B', source: '预收款', result: '暂挂 ￥36,000', status: '需说明' },
        { object: 'PAY-24019 / ABS 供应商', source: 'PO-8821 + PINV-8812', result: '付款 ￥92,400', status: '需审批' }
      ],
      risks: [
        { level: 'danger', title: '关键动作', text: '核销、付款审批、红冲作废不能由 AI 自动完成，必须人工确认。' },
        { level: 'warning', title: '尾差说明', text: '￥128 差异建议记录为银行手续费，确认前需财务复核。' }
      ],
      actions: ['确认核销草稿', '填写差异原因', '提交付款审批']
    },
    invoice: {
      stateText: '校验中',
      metrics: [
        { label: '销项发票', value: '18 张', hint: '2 张待开' },
        { label: '进项发票', value: '11 张', hint: '1 张待收' },
        { label: '异常发票', value: '3 张', hint: '红冲 / 缺票' }
      ],
      tableTitle: '发票状态校验',
      rows: [
        { object: 'INV-240511 / 华南客户 A', source: 'SO-24018', result: '已开票 ￥126,000', status: '正常' },
        { object: 'SO-24019 / 华东客户 B', source: '销售出库', result: '未开票 ￥86,000', status: '缺票' },
        { object: 'PINV-8812 / ABS 供应商', source: 'PO-8821', result: '已收票 ￥92,400', status: '待勾稽' }
      ],
      risks: [
        { level: 'warning', title: '发票缺失', text: '华东客户 B 销售出库未开票，影响应收确认和客户对账。' },
        { level: 'info', title: '红冲作废', text: '红冲、作废必须进入审批和审计，不允许自动处理。' }
      ],
      actions: ['生成开票清单', '标记收票', '提交红冲审批']
    },
    risk: {
      stateText: '待跟进',
      metrics: [
        { label: '逾期应收', value: '￥86,000', hint: '2 家客户' },
        { label: '重复付款风险', value: '1 笔', hint: '同供应商同金额' },
        { label: '日报', value: '可生成', hint: '含审计摘要' }
      ],
      tableTitle: '财务风险队列',
      rows: [
        { object: '华南客户 A', source: '账龄 35 天', result: '建议今日催收', status: '逾期' },
        { object: 'ABS 供应商', source: 'PAY-24019 / PAY-24022', result: '同金额 ￥92,400', status: '重复风险' },
        { object: '华东客户 B', source: '出库未开票', result: '影响核销', status: '缺票' }
      ],
      risks: [
        { level: 'danger', title: '重复付款', text: '同一供应商 7 天内存在同金额付款申请，需主管复核。' },
        { level: 'warning', title: '催收建议', text: '建议按客户等级生成催收话术，并保留沟通记录。' }
      ],
      actions: ['生成催收清单', '生成付款风险报告', '导出财务日报']
    }
  }
  Object.assign(step, financeData[key])
  return step
}

function makeWarehouseStep(key, title, subtitle, detail, state) {
  const step = baseStep(key, title, subtitle, detail, state)
  step.columns = [
    { prop: 'object', label: '单据 / 商品', width: 140 },
    { prop: 'source', label: '库位 / 批次', width: 130 },
    { prop: 'result', label: '数量', width: 110 },
    { prop: 'status', label: '校验', width: 110 }
  ]
  step.rows = [
    { object: 'PO-8821 / ABS 原料', source: 'A-01-03 / B2405', result: '500 KG', status: '可入库' },
    { object: 'SO-7742 / 外壳胶件', source: 'B-03-01 / L0501', result: '1200 PCS', status: '库存不足' },
    { object: '盘点差异 / 包装彩盒', source: 'C-02-08', result: '-32 PCS', status: '需审批' }
  ]
  step.risks = [
    { level: state === 'warning' ? 'danger' : 'warning', title: '库存风险', text: '外壳胶件可用库存不足，不能直接生成销售出库。' },
    { level: 'info', title: '审计要求', text: '库存调整必须保留原因、审批人和调整前后余额。' }
  ]
  step.actions = ['推荐库位', '查看来源单据', '生成库存流水']
  return step
}
</script>

<style scoped>
.erp-ai-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 64px);
  min-height: calc(100vh - 64px);
}

.hidden-file-input {
  display: none;
}

.assistant-layout {
  display: grid;
  grid-template-columns: var(--session-column-width, 280px) 4px minmax(520px, 1fr) 4px var(--chat-column-width, 392px);
  flex: 1;
  min-height: 0;
  background: transparent;
  border: 0;
  border-radius: 0;
  box-shadow: none;
  overflow: hidden;
}

.session-column,
.chat-column {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
  background: linear-gradient(180deg, #fbfdff 0, #f4f8fc 100%);
  border: 1px solid #d8e3f0;
}

.session-column {
  border-right: 0;
  border-radius: 18px 0 0 18px;
}

.chat-column {
  border-left: 0;
  border-radius: 0 18px 18px 0;
}

.column-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 72px;
  padding: 0 18px;
  background: rgba(255, 255, 255, 0.88);
  border-bottom: 1px solid #e2e8f0;
}

.column-header strong {
  display: block;
  color: #0f172a;
  font-size: 15px;
}

.column-header span {
  display: block;
  margin-top: 2px;
  color: #64748b;
  font-size: 12px;
}

.session-search,
.new-session {
  width: calc(100% - 32px);
  margin: 12px 16px 0;
}

.session-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-height: 0;
  padding: 12px 16px 16px;
  overflow-y: auto;
}

.session-item {
  padding: 12px;
  text-align: left;
  background: #fff;
  border: 1px solid #dbe3ef;
  border-radius: 8px;
}

.session-item.active {
  background: #ecfdf5;
  border-color: #14b8a6;
}

.session-title {
  display: block;
  color: #0f172a;
  font-weight: 700;
}

.session-meta {
  display: flex;
  justify-content: space-between;
  margin-top: 8px;
  color: #64748b;
}

.resize-handle {
  position: relative;
  background: #e5edf6;
  cursor: col-resize;
}

.resize-handle::before {
  position: absolute;
  top: 12px;
  bottom: 12px;
  left: 1px;
  width: 2px;
  content: '';
  background: #cbd5e1;
  border-radius: 999px;
  transition: background 0.15s ease, width 0.15s ease, left 0.15s ease;
}

.resize-handle:hover::before {
  left: 0;
  width: 4px;
  background: #3b82f6;
}

:global(body.erp-ai-resizing) {
  cursor: col-resize;
  user-select: none;
}

.workbench {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  background: #fff;
  border-top: 1px solid #d8e3f0;
  border-bottom: 1px solid #d8e3f0;
}

.workbench-header {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  justify-content: space-between;
  min-height: 112px;
  padding: 20px 22px 18px;
  background: linear-gradient(135deg, #ffffff 0, #f8fbff 58%, #eef6ff 100%);
  border-bottom: 1px solid #e2eaf3;
}

.workbench-header > div:first-child {
  flex: 1;
  min-width: 0;
  padding-top: 2px;
}

.eyebrow {
  color: #0f766e;
  font-size: 12px;
  font-weight: 800;
}

.workbench-header h1,
.stage-header h2 {
  margin: 3px 0 4px;
  color: #0f172a;
  font-size: 22px;
  line-height: 1.2;
}

.stage-header h2 {
  font-size: 16px;
}

.workbench-header p,
.stage-header p {
  color: #64748b;
  font-size: 13px;
  line-height: 1.5;
}

.workbench-header p {
  max-width: 680px;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  flex-shrink: 0;
  gap: 10px;
  align-items: flex-start;
  justify-content: flex-end;
  padding-top: 2px;
}

.erp-ai-page.purchase-mode .workbench-header {
  flex-direction: column;
}

.erp-ai-page.purchase-mode .header-actions {
  width: 100%;
  justify-content: flex-start;
}

.stage-card {
  min-height: 0;
  padding: 18px 22px 24px;
  overflow-y: auto;
  background: #f3f7fb;
}

.stage-header {
  display: flex;
  gap: 20px;
  align-items: flex-start;
  justify-content: space-between;
  padding: 14px 18px;
  background: #fff;
  border: 1px solid #e3ebf5;
  border-radius: 8px;
  box-shadow: none;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 14px;
}

.mvp-entry-panel {
  margin: 0 22px 14px;
  padding: 14px;
  background: #fff;
  border: 1px solid #dbe3ef;
  border-radius: 8px;
}

.mvp-entry-head {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}

.mvp-entry-head strong,
.mvp-entry-head span,
.mvp-entry-card strong,
.mvp-entry-card span {
  display: block;
}

.mvp-entry-head strong {
  margin-top: 4px;
  color: #0f172a;
  font-size: 15px;
}

.mvp-entry-head > span {
  max-width: 420px;
  color: #64748b;
  font-size: 13px;
  line-height: 1.5;
  text-align: right;
}

.mvp-entry-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.mvp-entry-card {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
  min-width: 0;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.mvp-entry-card div {
  min-width: 0;
}

.mvp-entry-card strong {
  color: #0f172a;
  font-size: 14px;
}

.mvp-entry-card span {
  margin-top: 6px;
  color: #475569;
  font-size: 12px;
  line-height: 1.5;
}

.metric-card {
  padding: 14px 16px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  box-shadow: none;
}

.metric-card span,
.metric-card small {
  display: block;
  color: #64748b;
}

.metric-card strong {
  display: block;
  margin: 4px 0;
  color: #0f172a;
  font-size: 18px;
}

.planning-board {
  margin-top: 16px;
}

.planning-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.workshop-select {
  width: 132px;
}

.goal-tabs {
  display: inline-flex;
  gap: 4px;
  padding: 3px;
  background: #e2e8f0;
  border-radius: 8px;
}

.goal-tabs button {
  min-height: 28px;
  padding: 0 10px;
  color: #475569;
  font-weight: 700;
  background: transparent;
  border: 0;
  border-radius: 6px;
}

.goal-tabs button.active {
  color: #0f766e;
  background: #fff;
}

.planning-content {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 14px;
  margin-top: 12px;
}

.gantt-panel,
.readiness-panel {
  min-width: 0;
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.gantt-scale {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  margin-left: 118px;
  color: #64748b;
  font-size: 12px;
}

.gantt-rows {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 8px;
}

.gantt-row {
  display: grid;
  grid-template-columns: 108px minmax(0, 1fr);
  gap: 10px;
  align-items: center;
}

.resource-name strong,
.resource-name small {
  display: block;
}

.resource-name strong {
  color: #0f172a;
  font-size: 13px;
}

.resource-name small {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.timeline {
  position: relative;
  min-height: 48px;
  overflow: hidden;
  background:
    repeating-linear-gradient(
      90deg,
      #f8fafc 0,
      #f8fafc calc(16.666% - 1px),
      #e2e8f0 calc(16.666% - 1px),
      #e2e8f0 16.666%
    );
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.gantt-block {
  position: absolute;
  top: 7px;
  min-width: 64px;
  height: 34px;
  padding: 4px 8px;
  color: #fff;
  text-align: left;
  background: #2563eb;
  border: 0;
  border-radius: 7px;
  box-shadow: 0 3px 8px rgba(15, 23, 42, 0.08);
}

.gantt-block strong,
.gantt-block small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.gantt-block strong {
  font-size: 12px;
}

.gantt-block small {
  margin-top: 1px;
  font-size: 11px;
  opacity: 0.9;
}

.gantt-block.locked {
  background: #0f766e;
}

.gantt-block.warning {
  background: #d97706;
}

.gantt-block.overtime {
  background: #7c3aed;
}

.gantt-block.danger {
  background: #dc2626;
}

.readiness-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.readiness-item {
  display: flex;
  gap: 10px;
  align-items: center;
  justify-content: space-between;
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.readiness-item strong,
.readiness-item span {
  display: block;
}

.readiness-item strong {
  color: #0f172a;
  font-size: 13px;
}

.readiness-item span {
  margin-top: 3px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.4;
}

.readiness-item em {
  flex-shrink: 0;
  color: #0f766e;
  font-size: 12px;
  font-style: normal;
  font-weight: 800;
}

.readiness-item.warn em {
  color: #d97706;
}

.readiness-item.danger em {
  color: #dc2626;
}

.explain-box {
  margin-top: 12px;
  padding: 12px;
  background: #eff6ff;
  border: 1px solid #bfdbfe;
  border-radius: 8px;
}

.explain-box strong {
  color: #1d4ed8;
  font-size: 13px;
}

.explain-box p {
  margin-top: 6px;
  color: #334155;
  font-size: 13px;
  line-height: 1.6;
}

.quote-board {
  margin-top: 14px;
}

.quote-workflow-board {
  display: block;
}

.quote-real-workbench {
  padding: 14px;
  margin-bottom: 12px;
  background: #fff;
  border: 1px solid #dbeafe;
  border-radius: 8px;
}

.quote-workflow-shell {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 0;
}

.quote-real-head {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: flex-start;
  margin-bottom: 12px;
}

.quote-workflow-head {
  margin-bottom: 0;
}

.quote-real-head strong,
.quote-real-head small {
  display: block;
}

.quote-real-head strong {
  margin-top: 4px;
  color: #0f172a;
  font-size: 16px;
}

.quote-real-head small {
  margin-top: 4px;
  color: #64748b;
}

.quote-real-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
}

.quote-picker {
  width: 280px;
}

.quote-workflow-metrics {
  grid-template-columns: repeat(4, minmax(0, 1fr));
  margin-top: 0;
}

.quote-lines-table {
  width: 100%;
}

.candidate-select {
  width: 100%;
}

.candidate-select small {
  display: block;
  color: #64748b;
  font-size: 11px;
  line-height: 16px;
}

.muted-cell {
  color: #94a3b8;
  font-size: 12px;
}

.quote-real-footer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
}

.quote-real-footer span {
  margin-left: auto;
  color: #64748b;
  font-size: 12px;
}

.quote-workflow-controls {
  margin-top: 0;
}

.quote-step-workbench {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 14px;
  align-items: start;
}

.quote-step-main,
.quote-step-side {
  min-width: 0;
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.quote-intro-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.quote-intro-card {
  min-height: 96px;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.quote-intro-card strong,
.quote-intro-card span {
  display: block;
}

.quote-intro-card strong {
  color: #0f172a;
  font-size: 14px;
}

.quote-intro-card span {
  margin-top: 8px;
  color: #475569;
  font-size: 13px;
  line-height: 1.55;
}

.quote-upload-empty {
  display: grid;
  justify-items: start;
  gap: 8px;
  margin-top: 12px;
  padding: 16px;
  background: #f0f9ff;
  border: 1px dashed #7dd3fc;
  border-radius: 8px;
}

.quote-upload-empty strong {
  color: #0f172a;
  font-size: 15px;
}

.quote-upload-empty span {
  color: #475569;
  font-size: 13px;
}

.quote-source-list {
  display: grid;
  gap: 8px;
  margin-top: 12px;
}

.quote-source-list article {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.quote-source-list strong,
.quote-source-list span {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.quote-source-list strong {
  color: #0f172a;
  font-size: 13px;
}

.quote-source-list span {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.quote-workflow-actions {
  margin-top: 0;
}

.quote-phase4-panel {
  padding: 14px;
  margin: 12px 0;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.phase4-metrics {
  display: grid;
  grid-template-columns: repeat(5, minmax(120px, 1fr));
  gap: 10px;
  margin: 12px 0;
}

.phase4-metrics article {
  padding: 10px 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
}

.phase4-metrics span,
.phase4-metrics small,
.share-link-box small,
.simulation-box small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.phase4-metrics strong {
  display: block;
  margin: 4px 0;
  color: #0f172a;
  font-size: 20px;
}

.phase4-tabs {
  border-radius: 6px;
  overflow: hidden;
}

.phase4-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.phase4-subtable {
  margin-top: 10px;
}

.simulation-box,
.share-link-box {
  display: grid;
  gap: 4px;
  margin: 10px 0;
  padding: 10px 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
}

.quote-form :deep(.el-select),
.quote-form :deep(.el-input-number) {
  width: 100%;
}

.quote-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  align-items: center;
  padding: 14px 16px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.quote-customer {
  flex: 1;
  min-width: 220px;
}

.quote-customer span,
.quote-customer small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.quote-customer strong {
  display: block;
  margin: 3px 0;
  color: #0f172a;
  font-size: 14px;
}

.toolbar-controls {
  display: flex;
  gap: 16px;
  align-items: flex-end;
}

.control-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.control-item > span {
  font-size: 12px;
  color: #64748b;
}

.quote-select {
  width: 144px;
}

.currency-select {
  width: 124px;
}

.margin-input {
  width: 118px;
}

.quote-implementation {
  margin-top: 10px;
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.implementation-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.implementation-item {
  position: relative;
  min-height: 112px;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.implementation-item span,
.implementation-item small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.implementation-item strong {
  display: block;
  margin: 6px 0;
  color: #0f172a;
  font-size: 13px;
  line-height: 1.4;
}

.implementation-item em {
  position: absolute;
  right: 10px;
  bottom: 10px;
  padding: 2px 8px;
  color: #0f766e;
  font-size: 12px;
  font-style: normal;
  font-weight: 800;
  background: #ecfdf5;
  border: 1px solid #99f6e4;
  border-radius: 999px;
}

.quote-live-status {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 10px;
}

.quote-live-status div {
  padding: 12px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.quote-live-status span,
.quote-live-status small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.quote-live-status strong {
  display: block;
  margin: 5px 0;
  color: #0f172a;
  font-size: 15px;
}

.quote-content {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 14px;
  margin-top: 10px;
}

.quote-panel,
.quote-preview {
  min-width: 0;
  padding: 14px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.quote-cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.quote-card {
  padding: 11px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.quote-card.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}

.quote-card.danger {
  background: #fef2f2;
  border-color: #fecaca;
}

.quote-card span,
.quote-card small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.quote-card strong {
  display: block;
  margin: 5px 0;
  color: #0f172a;
  font-size: 16px;
}

.price-band-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 12px;
}

.price-band {
  display: grid;
  grid-template-columns: 132px minmax(0, 1fr) auto;
  gap: 10px;
  align-items: center;
  padding: 10px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.price-band strong,
.price-band small {
  display: block;
}

.price-band strong {
  color: #0f172a;
  font-size: 13px;
}

.price-band small {
  margin-top: 3px;
  color: #64748b;
  font-size: 12px;
}

.price-band em {
  color: #0f766e;
  font-style: normal;
  font-weight: 800;
}

.band-bar {
  height: 8px;
  overflow: hidden;
  background: #e2e8f0;
  border-radius: 999px;
}

.band-bar span {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #0f766e, #2563eb);
}

.preview-head {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.preview-head div,
.preview-total {
  padding: 11px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.preview-head span,
.preview-total span,
.preview-total small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.preview-head strong,
.preview-total strong {
  display: block;
  margin-top: 5px;
  color: #0f172a;
  font-size: 14px;
}

.preview-total {
  margin-top: 10px;
}

.preview-total strong {
  font-size: 20px;
}

.approval-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 12px;
}

.approval-list article {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.approval-list article.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}

.approval-list article.danger {
  background: #fef2f2;
  border-color: #fecaca;
}

.approval-list strong,
.approval-list span {
  display: block;
}

.approval-list strong {
  color: #0f172a;
  font-size: 13px;
}

.approval-list span {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.45;
}

.product-row-form {
  padding-right: 12px;
}

.work-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: 14px;
  margin-top: 14px;
}

.item-view-tabs {
  display: inline-flex;
  gap: 4px;
  margin-top: 16px;
  padding: 4px;
  background: #e2e8f0;
  border-radius: 8px;
}

.item-view-tabs button {
  min-height: 32px;
  padding: 0 14px;
  color: #475569;
  font-weight: 700;
  background: transparent;
  border: 0;
  border-radius: 6px;
}

.item-view-tabs button.active {
  color: #0f766e;
  background: #fff;
  box-shadow: 0 1px 2px rgb(15 23 42 / 8%);
}

.product-library {
  margin-top: 14px;
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.product-governance,
.task-governance {
  margin-top: 14px;
}

.governance-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.governance-summary article {
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.governance-summary span,
.governance-summary small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.governance-summary strong {
  display: block;
  margin: 8px 0 4px;
  color: #0f172a;
  font-size: 24px;
}

.governance-grid,
.task-governance {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.governance-grid {
  margin-top: 14px;
}

.governance-subtable {
  margin-top: 12px;
}

.suggestion-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 140px;
  margin-bottom: 12px;
  overflow: auto;
}

.suggestion-list article {
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.suggestion-list article.danger {
  background: #fef2f2;
  border-color: #fecaca;
}

.suggestion-list article.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}

.suggestion-list article.success {
  background: #ecfdf5;
  border-color: #99f6e4;
}

.suggestion-list strong,
.suggestion-list span {
  display: block;
}

.suggestion-list strong {
  color: #0f172a;
  font-size: 13px;
}

.suggestion-list span {
  margin-top: 4px;
  color: #475569;
  font-size: 12px;
  line-height: 1.5;
}

.empty-mvp {
  display: flex;
  flex-direction: column;
  gap: 12px;
  align-items: flex-start;
  margin-top: 16px;
  padding: 24px;
  background: #f8fafc;
  border: 1px dashed #94a3b8;
  border-radius: 8px;
}

.empty-mvp strong {
  color: #0f172a;
  font-size: 18px;
}

.empty-mvp span {
  color: #64748b;
  line-height: 1.6;
}

.panel {
  min-width: 0;
  padding: 12px 14px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.panel-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  color: #64748b;
}

.panel-title strong {
  color: #0f172a;
}

.risk-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.risk-item {
  padding: 10px;
  border: 1px solid #dbe3ef;
  border-radius: 8px;
  background: #f8fafc;
}

.risk-item.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}

.risk-item.danger {
  background: #fef2f2;
  border-color: #fecaca;
}

.risk-item strong {
  color: #0f172a;
}

.risk-item p {
  margin-top: 5px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}

.action-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.action-list button {
  min-height: 30px;
  padding: 0 10px;
  color: #0f766e;
  background: #ecfdf5;
  border: 1px solid #99f6e4;
  border-radius: 8px;
}

.workbench-footer {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  padding: 10px 22px;
  background: #fff;
  border-top: 1px solid #e2e8f0;
}

.chat-messages {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
  padding: 16px;
  overflow-y: auto;
}

.chat-message {
  display: flex;
  gap: 10px;
}

.chat-message.user {
  flex-direction: row-reverse;
}

.avatar {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  color: #fff;
  font-size: 13px;
  font-weight: 800;
  background: #0f766e;
  border-radius: 50%;
}

.chat-message.user .avatar {
  background: #2563eb;
}

.bubble {
  max-width: 86%;
  padding: 11px 12px;
  background: #fff;
  border: 1px solid #dbe3ef;
  border-radius: 8px;
}

.chat-message.user .bubble {
  background: #eff6ff;
  border-color: #bfdbfe;
}

.bubble strong {
  display: block;
  margin-bottom: 5px;
  color: #0f172a;
  font-size: 13px;
}

.bubble p {
  color: #334155;
  font-size: 13px;
  line-height: 1.55;
}

.ai-action-cards {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 10px;
}

.ai-action-card {
  padding: 10px 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
}

.ai-action-card.succeeded {
  border-color: #86efac;
  background: #f0fdf4;
}

.ai-action-card.cancelled,
.ai-action-card.reverted {
  border-color: #e2e8f0;
  background: #f1f5f9;
  opacity: 0.8;
}

.ai-action-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.ai-action-title {
  color: #0f172a;
  font-size: 13px;
  font-weight: 700;
}

.ai-action-desc {
  color: #334155;
  font-size: 12px;
  line-height: 1.5;
}

.ai-action-reason {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.ai-action-btns {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.quick-actions {
  padding: 0 16px 12px;
  border-bottom: 1px solid #e2e8f0;
}

.quick-actions-toggle {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  min-height: 28px;
  padding: 0;
  color: #475569;
  font-size: 12px;
  font-weight: 700;
  background: transparent;
  border: 0;
  cursor: pointer;
}

.quick-actions-toggle .el-icon {
  color: #94a3b8;
  font-size: 14px;
  transition: transform 0.15s ease;
}

.quick-actions-toggle .el-icon.collapsed {
  transform: rotate(-90deg);
}

.quick-action-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.quick-action-tags button {
  min-height: 28px;
  padding: 4px 12px;
  color: #475569;
  font-size: 12px;
  font-weight: 700;
  line-height: 18px;
  background: #f1f5f9;
  border: 0;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.15s ease, color 0.15s ease;
}

.quick-action-tags button:hover {
  color: #334155;
  background: #e2e8f0;
}

.composer {
  padding: 12px 16px 16px;
  background: #fff;
}

.composer-input-wrapper {
  position: relative;
  display: flex;
  flex-direction: column;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 8px;
  transition: border-color 0.2s;
}

.composer-input-wrapper:focus-within {
  border-color: #3b82f6;
  background: #fff;
}

:deep(.ai-chat-input .el-textarea__inner) {
  background: transparent;
  border: none;
  box-shadow: none;
  padding: 0 4px;
  color: #0f172a;
}

:deep(.ai-chat-input .el-textarea__inner:focus) {
  box-shadow: none;
}

.composer-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
  padding: 0 4px;
}

@media (max-width: 1280px) {
  .erp-ai-page {
    height: auto;
    min-height: 0;
    padding-top: 0;
  }

  .assistant-layout,
  .assistant-layout.session-collapsed,
  .assistant-layout.chat-collapsed,
  .assistant-layout.session-collapsed.chat-collapsed {
    grid-template-columns: 1fr;
    gap: 12px;
    overflow: visible;
  }

  .resize-handle {
    display: none;
  }

  .session-column,
  .chat-column,
  .workbench {
    min-height: 420px;
    border: 1px solid #d8e3f0;
    border-radius: 8px;
  }

  .metric-grid,
  .mvp-entry-grid,
  .work-grid,
  .planning-content,
  .quote-content,
  .quote-cards,
  .quote-intro-grid,
  .quote-step-workbench,
  .implementation-grid,
  .quote-live-status,
  .quote-workflow-metrics,
  .governance-summary,
  .governance-grid,
  .task-governance,
  .preview-head {
    grid-template-columns: 1fr;
  }

  .quote-real-head {
    flex-direction: column;
  }

  .quote-real-actions,
  .quote-picker {
    width: 100%;
  }

  .gantt-scale {
    margin-left: 0;
  }

  .gantt-row {
    grid-template-columns: 1fr;
  }

  .price-band {
    grid-template-columns: 1fr;
  }
}
</style>
