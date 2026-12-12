<template>
  <div class="quality-page">
    <header class="page-header">
      <div>
        <span class="eyebrow">ERP / 质量管理</span>
        <h1>{{ config.title }}</h1>
        <p>{{ config.description }}</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
        <el-button :icon="Connection" @click="router.push(config.relatedPath)">查看关联单据</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新建{{ config.shortTitle }}</el-button>
      </div>
    </header>

    <section class="flow-card">
      <article v-for="step in config.flow" :key="step.title" :class="step.level">
        <span>{{ step.module }}</span>
        <strong>{{ step.title }}</strong>
        <small>{{ step.text }}</small>
      </article>
    </section>

    <KfListFilterBar @search="applyFilters" @reset="resetFilters">
      <el-input v-model="filters.keyword" :placeholder="config.searchPlaceholder" clearable />
      <el-select v-model="filters.result" placeholder="判定结果" clearable>
        <el-option label="合格" value="合格" />
        <el-option label="让步接收" value="让步接收" />
        <el-option label="待复检" value="待复检" />
        <el-option label="不合格" value="不合格" />
        <el-option label="处理中" value="处理中" />
        <el-option label="已关闭" value="已关闭" />
      </el-select>
      <el-select v-model="filters.module" placeholder="来源模块" clearable>
        <el-option v-for="item in config.modules" :key="item" :label="item" :value="item" />
      </el-select>
    </KfListFilterBar>

    <section class="table-panel">
      <div class="panel-title">
        <div>
          <strong>{{ config.listTitle }}</strong>
          <span>{{ config.listHint }}</span>
        </div>
      </div>

      <KfPaginatedTable :data="filteredRecords" height="520" size="small" border>
        <el-table-column
          v-for="column in config.columns"
          :key="column.prop"
          :prop="column.prop"
          :label="column.label"
          :width="column.width"
          :min-width="column.minWidth"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <el-tag
              v-if="column.prop === config.resultProp || column.prop === 'closeStatus'"
              :type="resultTag(row[column.prop])"
              effect="light"
            >
              {{ row[column.prop] }}
            </el-tag>
            <span v-else>{{ row[column.prop] }}</span>
          </template>
        </el-table-column>
        <el-table-column label="关联流程" min-width="230" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.processRelation }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="warning" @click="openException(row)">异常</el-button>
            <el-button link type="primary" @click="traceLot(row)">追溯</el-button>
          </template>
        </el-table-column>
      </KfPaginatedTable>
    </section>

    <el-drawer v-model="detailVisible" :title="detailTitle" size="520px">
      <div v-if="activeRecord" class="detail-stack">
        <section class="detail-card">
          <div class="detail-title">
            <strong>基础信息</strong>
            <el-tag :type="resultTag(activeRecord[config.resultProp] || activeRecord.closeStatus)" effect="light">
              {{ activeRecord[config.resultProp] || activeRecord.closeStatus }}
            </el-tag>
          </div>
          <dl>
            <template v-for="column in config.columns" :key="column.prop">
              <dt>{{ column.label }}</dt>
              <dd>{{ activeRecord[column.prop] }}</dd>
            </template>
          </dl>
        </section>

        <section class="detail-card">
          <div class="detail-title">
            <strong>来源与影响</strong>
          </div>
          <div class="relation-chain">
            <span v-for="item in activeRecord.relations" :key="item">{{ item }}</span>
          </div>
          <p>{{ activeRecord.impact }}</p>
        </section>

        <section class="detail-card">
          <div class="detail-title">
            <strong>{{ config.detailSectionTitle }}</strong>
          </div>
          <el-table :data="activeRecord.detailItems" size="small" border>
            <el-table-column prop="name" label="项目" min-width="130" />
            <el-table-column prop="standard" label="标准 / 要求" min-width="160" />
            <el-table-column prop="actual" label="实测 / 说明" min-width="150" />
            <el-table-column prop="result" label="结果" width="90">
              <template #default="{ row }">
                <el-tag :type="resultTag(row.result)" effect="light">{{ row.result }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section class="detail-card">
          <div class="detail-title">
            <strong>审计记录</strong>
          </div>
          <div class="audit-list">
            <article v-for="item in activeRecord.audits" :key="item.time">
              <strong>{{ item.action }}</strong>
              <span>{{ item.operator }} / {{ item.time }}</span>
            </article>
          </div>
        </section>
      </div>
    </el-drawer>

    <el-dialog v-model="dialogVisible" :title="`新建${config.shortTitle}`" width="720px">
      <el-form :model="form" label-width="108px">
        <div class="form-grid">
          <el-form-item v-for="column in config.columns" :key="column.prop" :label="column.label">
            <el-input v-model="form[column.prop]" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import KfPaginatedTable from '@/components/knowflow/business/KfPaginatedTable.vue'
import KfListFilterBar from '@/components/knowflow/business/KfListFilterBar.vue'
import { computed, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Connection, Plus, Refresh } from '@element-plus/icons-vue'

const props = defineProps({
  mode: {
    type: String,
    required: true
  }
})

const router = useRouter()
const records = ref([])
const detailVisible = ref(false)
const dialogVisible = ref(false)
const activeRecord = ref(null)
const form = reactive({})
const filters = reactive({
  keyword: '',
  result: '',
  module: ''
})

const configs = {
  incoming: {
    title: '来料检验',
    shortTitle: '来料检验',
    description: '把采购到货单、供应商批次和入库放行串起来，检验结论会影响是否进入合格库存或冻结待处理。',
    relatedPath: '/knowflow/erp/warehouse',
    searchPlaceholder: '搜索检验单、到货单、供应商、商品或批次',
    listTitle: '来料检验单',
    listHint: '来源到货单进入待检区，合格后放行入库，不合格转质量异常。',
    detailSectionTitle: '检验项目',
    resultProp: 'result',
    modules: ['采购管理', '库存管理', '质量管理'],
    columns: [
      { prop: 'inspectionNo', label: '检验单号', minWidth: 150 },
      { prop: 'sourceReceipt', label: '来源到货单', minWidth: 150 },
      { prop: 'supplier', label: '供应商', minWidth: 150 },
      { prop: 'item', label: '商品', minWidth: 160 },
      { prop: 'lotNo', label: '批次', minWidth: 130 },
      { prop: 'sampleQty', label: '抽检数量', width: 95 },
      { prop: 'qualifiedQty', label: '合格数量', width: 95 },
      { prop: 'defectQty', label: '不良数量', width: 95 },
      { prop: 'inspectionItemsText', label: '检验项目', minWidth: 180 },
      { prop: 'result', label: '判定结果', width: 110 }
    ],
    flow: [
      { module: '采购', title: '采购订单', text: 'PO-260501 已到货', level: 'normal' },
      { module: '库存', title: '到货入库', text: '先入待检区并冻结', level: 'warning' },
      { module: '质量', title: '来料检验', text: '抽检尺寸、外观、材质', level: 'active' },
      { module: '库存', title: '合格放行', text: '回写入库状态', level: 'success' }
    ],
    rows: [
      {
        inspectionNo: 'IQC-260504-001',
        sourceReceipt: 'GRN-260504-011',
        supplier: '华南塑胶原料',
        item: 'ABS 原料 / ABS-001',
        lotNo: 'RM-ABS-260501',
        sampleQty: 50,
        qualifiedQty: 48,
        defectQty: 2,
        inspectionItemsText: '外观、熔指、含水率',
        result: '让步接收',
        sourceModule: '采购管理',
        processRelation: '采购订单 PO-260501 -> 到货入库 -> 来料检验 -> 库存待放行',
        relations: ['采购订单 PO-260501', '到货单 GRN-260504-011', '待检区 QC-A01', '库存批次 RM-ABS-260501'],
        impact: '合格数量可放行至原料仓，不良数量保持冻结并生成供应商扣款依据。',
        detailItems: [
          { name: '外观', standard: '无污染、无结块', actual: '2 袋轻微受潮', result: '待复检' },
          { name: '熔指', standard: '18-22 g/10min', actual: '20.3', result: '合格' },
          { name: '含水率', standard: '< 0.2%', actual: '0.18%', result: '合格' }
        ],
        audits: [
          { action: '到货单转待检', operator: '仓库收货员', time: '2026-05-04 09:10' },
          { action: '检验判定', operator: 'IQC 李敏', time: '2026-05-04 10:35' }
        ]
      },
      {
        inspectionNo: 'IQC-260504-002',
        sourceReceipt: 'GRN-260504-018',
        supplier: '精密五金供应商',
        item: 'M3 铜螺母 / HW-330',
        lotNo: 'RM-HW-260503',
        sampleQty: 80,
        qualifiedQty: 80,
        defectQty: 0,
        inspectionItemsText: '尺寸、镀层、盐雾报告',
        result: '合格',
        sourceModule: '采购管理',
        processRelation: '采购订单 PO-260516 -> 到货入库 -> 来料检验 -> 原料仓上架',
        relations: ['采购订单 PO-260516', '到货单 GRN-260504-018', '待检区 QC-B02', '入库单 IN-260504-032'],
        impact: '批次已放行，可被生产工单 WO-260505-004 领用。',
        detailItems: [
          { name: '尺寸', standard: 'M3 ±0.02', actual: '抽检均在范围内', result: '合格' },
          { name: '镀层', standard: '镀层完整', actual: '无露铜', result: '合格' },
          { name: '盐雾报告', standard: '供应商随货提供', actual: '报告已归档', result: '合格' }
        ],
        audits: [
          { action: '创建检验单', operator: '系统', time: '2026-05-04 13:20' },
          { action: '放行入库', operator: 'IQC 李敏', time: '2026-05-04 14:05' }
        ]
      }
    ]
  },
  process: {
    title: '过程检验',
    shortTitle: '过程检验',
    description: '围绕工单和工序做首件、巡检和末件检查，检验结论直接影响工单是否继续流转。',
    relatedPath: '/knowflow/erp/planning',
    searchPlaceholder: '搜索检验单、工单、工序、设备或操作人',
    listTitle: '过程检验单',
    listHint: '工序报工后触发过程检验，异常会阻断后续工序或要求返工。',
    detailSectionTitle: '工序检查项',
    resultProp: 'result',
    modules: ['生产管理', '质量管理'],
    columns: [
      { prop: 'inspectionNo', label: '检验单号', minWidth: 150 },
      { prop: 'workOrder', label: '工单', minWidth: 150 },
      { prop: 'operation', label: '工序', minWidth: 120 },
      { prop: 'equipment', label: '设备', minWidth: 150 },
      { prop: 'operator', label: '操作人', width: 110 },
      { prop: 'inspectionItemsText', label: '检验项目', minWidth: 180 },
      { prop: 'result', label: '判定结果', width: 110 },
      { prop: 'exceptionReason', label: '异常原因', minWidth: 180 }
    ],
    flow: [
      { module: '生产', title: '工单开工', text: 'WO-260504-006', level: 'normal' },
      { module: '生产', title: '工序报工', text: '注塑首件 200 PCS', level: 'warning' },
      { module: '质量', title: '过程检验', text: '首件与巡检记录', level: 'active' },
      { module: '生产', title: '流转控制', text: '合格进入下道工序', level: 'success' }
    ],
    rows: [
      {
        inspectionNo: 'PQC-260504-006',
        workOrder: 'WO-260504-006',
        operation: '010 注塑',
        equipment: '注塑机 IM-08',
        operator: '周强',
        inspectionItemsText: '首件尺寸、外观、重量',
        result: '合格',
        exceptionReason: '-',
        sourceModule: '生产管理',
        processRelation: '生产订单 MO-260504-003 -> 工单 -> 工序报工 -> 过程检验',
        relations: ['生产订单 MO-260504-003', '工单 WO-260504-006', '设备 IM-08', '报工单 OR-260504-009'],
        impact: '首件通过后，工单允许继续批量生产并进入喷涂工序。',
        detailItems: [
          { name: '长度', standard: '120 ±0.2 mm', actual: '119.96 mm', result: '合格' },
          { name: '外观', standard: '无缩水、无披锋', actual: '无明显缺陷', result: '合格' },
          { name: '单件重量', standard: '35 ±1 g', actual: '35.2 g', result: '合格' }
        ],
        audits: [
          { action: '首件送检', operator: '周强', time: '2026-05-04 10:00' },
          { action: '过程放行', operator: 'PQC 王悦', time: '2026-05-04 10:18' }
        ]
      },
      {
        inspectionNo: 'PQC-260504-009',
        workOrder: 'WO-260504-011',
        operation: '020 喷涂',
        equipment: '喷涂线 SP-02',
        operator: '何琳',
        inspectionItemsText: '膜厚、色差、附着力',
        result: '不合格',
        exceptionReason: '色差超过客户样板范围',
        sourceModule: '生产管理',
        processRelation: '工序报工 -> 过程检验 -> 异常处理 -> 返工确认',
        relations: ['生产订单 MO-260504-007', '工单 WO-260504-011', '喷涂线 SP-02', '异常单 QN-260504-004'],
        impact: '该工单暂停流转，已要求生产调整油漆批次并复检。',
        detailItems: [
          { name: '膜厚', standard: '18-22 um', actual: '20 um', result: '合格' },
          { name: '色差', standard: 'DeltaE < 1.5', actual: 'DeltaE 2.4', result: '不合格' },
          { name: '附着力', standard: '百格 4B 以上', actual: '5B', result: '合格' }
        ],
        audits: [
          { action: '巡检发现异常', operator: 'PQC 王悦', time: '2026-05-04 15:30' },
          { action: '工单暂停', operator: '生产主管', time: '2026-05-04 15:42' }
        ]
      }
    ]
  },
  finished: {
    title: '成品检验',
    shortTitle: '成品检验',
    description: '面向生产订单和成品批次做出货前检验，结论影响完工入库、库存可用状态和销售发货。',
    relatedPath: '/knowflow/erp/warehouse',
    searchPlaceholder: '搜索检验单、生产订单、成品批次或商品',
    listTitle: '成品检验单',
    listHint: '完工批次经成品检验后，合格数量进入可发库存，不良数量进入异常处理。',
    detailSectionTitle: '成品检查项',
    resultProp: 'result',
    modules: ['生产管理', '库存管理', '质量管理', '销售管理'],
    columns: [
      { prop: 'inspectionNo', label: '检验单号', minWidth: 150 },
      { prop: 'productionOrder', label: '生产订单', minWidth: 150 },
      { prop: 'finishedLot', label: '成品批次', minWidth: 150 },
      { prop: 'inspectionItemsText', label: '检验项目', minWidth: 190 },
      { prop: 'qualifiedQty', label: '合格数量', width: 95 },
      { prop: 'defectQty', label: '不良数量', width: 95 },
      { prop: 'result', label: '判定结果', width: 110 }
    ],
    flow: [
      { module: '生产', title: '生产订单', text: 'MO-260504-003', level: 'normal' },
      { module: '库存', title: '完工入库', text: '成品进入待检', level: 'warning' },
      { module: '质量', title: '成品检验', text: '功能、外观、包装', level: 'active' },
      { module: '销售', title: '出货放行', text: '影响发货批次', level: 'success' }
    ],
    rows: [
      {
        inspectionNo: 'FQC-260504-003',
        productionOrder: 'MO-260504-003',
        finishedLot: 'FG-CASE-260504',
        inspectionItemsText: '功能、外观、包装、标签',
        qualifiedQty: 980,
        defectQty: 20,
        result: '待复检',
        sourceModule: '库存管理',
        processRelation: '生产订单 -> 完工入库 -> 成品检验 -> 销售出库',
        relations: ['生产订单 MO-260504-003', '完工入库 FG-IN-260504-005', '成品批次 FG-CASE-260504', '销售订单 SO-260430-018'],
        impact: '合格数量可预留给销售订单，20 PCS 外观轻微划伤等待复检确认。',
        detailItems: [
          { name: '功能测试', standard: '100% 通电通过', actual: '抽检通过', result: '合格' },
          { name: '外观', standard: 'A级面无划伤', actual: '20 PCS 轻微划伤', result: '待复检' },
          { name: '包装标签', standard: '客户标签模板 V3', actual: '一致', result: '合格' }
        ],
        audits: [
          { action: '完工批次转待检', operator: '仓库入库员', time: '2026-05-04 16:10' },
          { action: '成品检验登记', operator: 'FQC 陈珊', time: '2026-05-04 17:00' }
        ]
      },
      {
        inspectionNo: 'FQC-260504-004',
        productionOrder: 'MO-260503-009',
        finishedLot: 'FG-KIT-260503',
        inspectionItemsText: '装配、附件、跌落抽测',
        qualifiedQty: 500,
        defectQty: 0,
        result: '合格',
        sourceModule: '销售管理',
        processRelation: '完工入库 -> 成品检验 -> 库存可用 -> 出库发货',
        relations: ['生产订单 MO-260503-009', '完工入库 FG-IN-260504-002', '出库单 OUT-260505-006', '客户 远东电子'],
        impact: '批次已放行，允许销售出库单按先进先出规则分配。',
        detailItems: [
          { name: '装配', standard: '无松动', actual: '抽检正常', result: '合格' },
          { name: '附件', standard: '说明书、电源线齐套', actual: '齐套', result: '合格' },
          { name: '跌落抽测', standard: '1m 包装跌落无损', actual: '通过', result: '合格' }
        ],
        audits: [
          { action: '成品检验', operator: 'FQC 陈珊', time: '2026-05-04 09:45' },
          { action: '出货放行', operator: '质量主管', time: '2026-05-04 10:20' }
        ]
      }
    ]
  },
  exceptions: {
    title: '异常处理',
    shortTitle: '异常处理',
    description: '承接来料、过程和成品检验的不合格记录，跟踪责任部门、临时处置、根因分析、纠正措施和关闭状态。',
    relatedPath: '/knowflow/erp/quality/lot-traceability',
    searchPlaceholder: '搜索异常单、来源检验、异常类型或责任部门',
    listTitle: '质量异常单',
    listHint: '质量异常不能由 AI 自动关闭，必须记录处置结果、责任部门和审计动作。',
    detailSectionTitle: '处置动作',
    resultProp: 'closeStatus',
    modules: ['采购管理', '生产管理', '库存管理', '质量管理'],
    columns: [
      { prop: 'exceptionNo', label: '异常单号', minWidth: 150 },
      { prop: 'sourceInspection', label: '来源检验', minWidth: 150 },
      { prop: 'exceptionType', label: '异常类型', minWidth: 130 },
      { prop: 'ownerDept', label: '责任部门', width: 110 },
      { prop: 'temporaryAction', label: '临时处置', minWidth: 180 },
      { prop: 'rootCause', label: '根因分析', minWidth: 180 },
      { prop: 'correctiveAction', label: '纠正措施', minWidth: 180 },
      { prop: 'closeStatus', label: '关闭状态', width: 110 }
    ],
    flow: [
      { module: '质量', title: '检验不合格', text: '来源 IQC/PQC/FQC', level: 'warning' },
      { module: '质量', title: '异常处理', text: '隔离、评审、纠正', level: 'active' },
      { module: '责任部门', title: '根因纠正', text: '采购或生产执行', level: 'normal' },
      { module: '来源单据', title: '关闭回写', text: '放行、返工或退货', level: 'success' }
    ],
    rows: [
      {
        exceptionNo: 'QN-260504-004',
        sourceInspection: 'PQC-260504-009',
        exceptionType: '过程色差',
        ownerDept: '喷涂车间',
        temporaryAction: '暂停 WO-260504-011 并隔离 300 PCS',
        rootCause: '油漆批次混用，调色参数未同步',
        correctiveAction: '更换油漆批次，更新喷涂参数卡并复检',
        closeStatus: '处理中',
        sourceModule: '生产管理',
        processRelation: '过程检验 -> 异常处理 -> 返工复检 -> 工单恢复',
        relations: ['过程检验 PQC-260504-009', '工单 WO-260504-011', '设备 SP-02', '隔离库位 HOLD-02'],
        impact: '工单暂停流转，相关成品批次暂不可完工入库。',
        detailItems: [
          { name: '隔离', standard: '异常批次单独冻结', actual: '已移至 HOLD-02', result: '合格' },
          { name: '根因', standard: '责任部门确认', actual: '喷涂参数未更新', result: '合格' },
          { name: '复检', standard: 'DeltaE < 1.5', actual: '等待复检', result: '待复检' }
        ],
        audits: [
          { action: '创建异常单', operator: 'PQC 王悦', time: '2026-05-04 15:45' },
          { action: '责任部门接收', operator: '喷涂主管', time: '2026-05-04 16:05' }
        ]
      },
      {
        exceptionNo: 'QN-260504-002',
        sourceInspection: 'IQC-260504-001',
        exceptionType: '来料受潮',
        ownerDept: '供应商质量',
        temporaryAction: '不良数量冻结，合格数量让步接收',
        rootCause: '供应商运输防潮包装不足',
        correctiveAction: '要求供应商补充防潮袋并提交 8D 报告',
        closeStatus: '已关闭',
        sourceModule: '采购管理',
        processRelation: '来料检验 -> 异常处理 -> 供应商纠正 -> 入库放行',
        relations: ['来料检验 IQC-260504-001', '到货单 GRN-260504-011', '供应商 华南塑胶原料', '库存批次 RM-ABS-260501'],
        impact: '合格数量已入库，不良数量等待供应商换货。',
        detailItems: [
          { name: '临时处置', standard: '冻结不良数量', actual: '2 袋冻结', result: '合格' },
          { name: '供应商回复', standard: '提交纠正措施', actual: '8D 报告已收', result: '合格' },
          { name: '关闭确认', standard: '质量主管确认', actual: '已确认', result: '合格' }
        ],
        audits: [
          { action: '供应商纠正', operator: 'SQE 赵一', time: '2026-05-04 11:20' },
          { action: '关闭异常', operator: '质量主管', time: '2026-05-04 14:50' }
        ]
      }
    ]
  }
}

const config = computed(() => configs[props.mode] || configs.incoming)
const filteredRecords = computed(() =>
  records.value.filter(row => {
    const keywordMatched = !filters.keyword.trim() || JSON.stringify(row).includes(filters.keyword.trim())
    const resultMatched = !filters.result || row[config.value.resultProp] === filters.result || row.closeStatus === filters.result
    const moduleMatched = !filters.module || row.sourceModule === filters.module
    return keywordMatched && resultMatched && moduleMatched
  })
)
const detailTitle = computed(() => activeRecord.value ? `${config.value.shortTitle}详情：${activeRecord.value.inspectionNo || activeRecord.value.exceptionNo}` : `${config.value.shortTitle}详情`)

watch(
  () => props.mode,
  () => {
    records.value = clone(config.value.rows)
    resetFilters()
  },
  { immediate: true }
)

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function resetFilters() {
  filters.keyword = ''
  filters.result = ''
  filters.module = ''
}

function applyFilters() {
  ElMessage.success('筛选条件已应用')
}

function openDetail(row) {
  activeRecord.value = row
  detailVisible.value = true
}

function openCreate() {
  Object.keys(form).forEach(key => delete form[key])
  config.value.columns.forEach(column => {
    form[column.prop] = ''
  })
  form[config.value.resultProp] = form[config.value.resultProp] || '待复检'
  dialogVisible.value = true
}

function saveForm() {
  const created = {
    ...clone(form),
    sourceModule: '质量管理',
    processRelation: config.value.flow.map(step => step.title).join(' -> '),
    relations: config.value.flow.map(step => `${step.module} ${step.title}`),
    impact: '新建单据已进入质量处理队列，后续会依据判定结果回写来源业务单据。',
    detailItems: [
      { name: '默认检查项', standard: '按检验规范执行', actual: '待录入', result: form[config.value.resultProp] || '待复检' }
    ],
    audits: [
      { action: '新建单据', operator: '质量员', time: '2026-05-04 18:00' }
    ]
  }
  records.value.unshift(created)
  dialogVisible.value = false
  ElMessage.success('质量单据已保存')
}

function openException(row) {
  if (props.mode === 'exceptions') {
    openDetail(row)
    return
  }
  router.push({
    path: '/knowflow/erp/quality/exceptions',
    query: { source: row.inspectionNo }
  })
}

function traceLot(row) {
  router.push({
    path: '/knowflow/erp/quality/lot-traceability',
    query: {
      lot: row.lotNo || row.finishedLot || 'FG-CASE-260504'
    }
  })
}

function resultTag(value) {
  if (value === '合格' || value === '已关闭') return 'success'
  if (value === '让步接收' || value === '待复检' || value === '处理中') return 'warning'
  if (value === '不合格') return 'danger'
  return 'info'
}
</script>

<style scoped>
.quality-page {
  display: grid;
  gap: 16px;
  padding: 8px 18px 28px;
}

.page-header,
.filter-panel,
.table-panel,
.flow-card article,
.detail-card {
  background: #fff;
  border: 1px solid #e1e9f2;
  border-radius: 8px;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.04);
}

.page-header {
  display: flex;
  gap: 18px;
  align-items: flex-start;
  justify-content: space-between;
  padding: 22px 24px;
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

.flow-card {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.flow-card article {
  min-height: 94px;
  padding: 13px;
}

.flow-card article.active {
  background: #ecfeff;
  border-color: #99f6e4;
}

.flow-card article.warning {
  background: #fff7ed;
  border-color: #fed7aa;
}

.flow-card article.success {
  background: #ecfdf5;
  border-color: #bbf7d0;
}

.flow-card span,
.flow-card small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.flow-card strong {
  display: block;
  margin: 7px 0 5px;
  color: #0f172a;
  font-size: 16px;
}

.filter-panel {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 150px 150px auto;
  gap: 10px;
  padding: 12px;
}

.table-panel {
  min-width: 0;
  padding: 12px;
}

.panel-title {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title strong {
  color: #0f172a;
}

.panel-title span {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.detail-stack {
  display: grid;
  gap: 12px;
}

.detail-card {
  padding: 12px;
}

.detail-title {
  display: flex;
  gap: 10px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

dl {
  display: grid;
  grid-template-columns: 120px minmax(0, 1fr);
  gap: 8px 12px;
  margin: 0;
}

dt {
  color: #64748b;
}

dd {
  min-width: 0;
  margin: 0;
  color: #0f172a;
  overflow-wrap: anywhere;
}

.relation-chain {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.relation-chain span {
  padding: 5px 8px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 700;
  background: #ecfeff;
  border: 1px solid #99f6e4;
  border-radius: 8px;
}

.audit-list {
  display: grid;
  gap: 8px;
}

.audit-list article {
  padding: 9px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.audit-list span {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 12px;
}

@media (max-width: 1180px) {
  .page-header {
    flex-direction: column;
  }

  .flow-card,
  .filter-panel,
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
