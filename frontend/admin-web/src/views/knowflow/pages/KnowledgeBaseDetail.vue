<template>
  <div>
    <KfPageHeader
      :title="currentKb.name"
      :description="currentKb.description"
      eyebrow="知识库 / 文档管理"
    >
      <el-button :icon="Link" @click="webVisible = true">新增网页链接</el-button>
      <el-button :icon="Refresh" @click="rebuildVisible = true">重建索引</el-button>
      <el-button type="primary" :icon="Upload" @click="uploadVisible = true">上传文档</el-button>
    </KfPageHeader>

    <section class="summary-grid">
      <button class="summary-card" @click="openMetricDetail('documents')">
        <span>文档数</span>
        <strong>{{ currentKb.documents }}</strong>
        <small>查看文档明细</small>
      </button>
      <button class="summary-card" @click="openMetricDetail('chunks')">
        <span>Chunk 数</span>
        <strong>{{ currentKb.chunks.toLocaleString() }}</strong>
        <small>查看切片统计</small>
      </button>
      <button class="summary-card" @click="openMetricDetail('hitRate')">
        <span>命中率</span>
        <strong>{{ currentKb.hitRate ? `${currentKb.hitRate}%` : '--' }}</strong>
        <small>查看质量说明</small>
      </button>
      <button class="summary-card" @click="openMetricDetail('updated')">
        <span>最近更新</span>
        <strong>{{ currentKb.updatedAt }}</strong>
        <small>查看更新来源</small>
      </button>
      <button class="summary-card warning" @click="openMetricDetail('failed')">
        <span>失败任务</span>
        <strong>{{ failedDocumentCount }}</strong>
        <small>查看失败原因</small>
      </button>
    </section>

    <section class="ingestion-panel">
      <div class="ingestion-head">
        <div>
          <h2>入库任务</h2>
          <p>展示文档从上传、解析、切片到向量化的全过程。</p>
        </div>
        <el-button plain @click="taskDrawerVisible = true">查看任务详情</el-button>
      </div>
      <div class="ingestion-steps">
        <button
          v-for="step in ingestionStepList"
          :key="step.name"
          class="ingestion-step"
          :class="`step--${step.status}`"
          @click="taskDrawerVisible = true"
        >
          <strong>{{ step.name }}</strong>
          <span>{{ step.description }}</span>
          <el-progress :percentage="step.progress" :show-text="false" :stroke-width="5" />
        </button>
      </div>
    </section>

    <section class="table-panel">
      <div class="table-toolbar">
        <el-input v-model="keyword" placeholder="搜索文档名" :prefix-icon="Search" clearable />
        <el-select v-model="typeFilter" placeholder="类型">
          <el-option label="全部类型" value="all" />
          <el-option label="PDF" value="PDF" />
          <el-option label="Word" value="Word" />
          <el-option label="Markdown" value="Markdown" />
          <el-option label="URL" value="URL" />
        </el-select>
        <el-select v-model="statusFilter" placeholder="状态">
          <el-option label="全部状态" value="all" />
          <el-option label="已就绪" value="ready" />
          <el-option label="索引中" value="indexing" />
          <el-option label="失败" value="failed" />
          <el-option label="排队中" value="queued" />
        </el-select>
      </div>

      <el-table :data="filteredDocuments" class="document-table">
        <el-table-column prop="name" label="文档名" min-width="220">
          <template #default="{ row }">
            <div class="doc-name">
              <strong>{{ row.name }}</strong>
              <span>{{ row.size }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="type" label="类型" width="110" />
        <el-table-column prop="uploader" label="上传人" width="110" />
        <el-table-column label="状态" width="160">
          <template #default="{ row }">
            <KfStatusTag :status="row.status" :progress="row.progress" />
          </template>
        </el-table-column>
        <el-table-column prop="chunks" label="Chunk" width="100" />
        <el-table-column prop="updatedAt" label="更新时间" width="150" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openChunks(row)">查看分段</el-button>
            <el-button v-if="row.status === 'failed'" link type="warning" @click="openFailure(row)">失败原因</el-button>
            <el-button v-else link @click="reindex(row)">重建索引</el-button>
            <el-button link type="danger" @click="deleteDoc(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="uploadVisible" title="上传文档" width="620px">
      <el-form label-width="100px">
        <el-form-item label="知识库">
          <el-input :value="currentKb.name" disabled />
        </el-form-item>
        <el-form-item label="上传文件">
          <el-upload
            v-model:file-list="uploadFiles"
            drag
            action="#"
            :auto-upload="false"
            multiple
            class="upload-box"
          >
            <el-icon class="upload-icon"><UploadFilled /></el-icon>
            <div>拖拽 PDF / Word / Markdown 到这里</div>
            <small>当前真实上传并入库；Markdown / TXT 可解析，PDF / Word 会记录失败原因</small>
          </el-upload>
        </el-form-item>
        <el-form-item label="解析策略">
          <el-select v-model="uploadForm.strategy" style="width: 100%">
            <el-option label="按标题和段落自动切分" value="auto" />
            <el-option label="按固定 token 切分" value="token" />
            <el-option label="按 Markdown 标题切分" value="markdown" />
          </el-select>
        </el-form-item>
        <el-form-item label="分块参数">
          <div class="chunk-options">
            <el-input-number v-model="uploadForm.chunkSize" :min="128" :step="128" />
            <span>tokens，重叠</span>
            <el-input-number v-model="uploadForm.overlap" :min="0" :step="20" />
          </div>
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="uploadForm.autoIndex">上传后自动解析并建立索引</el-checkbox>
          <el-checkbox v-model="uploadForm.autoTest">解析完成后生成 5 个测试问题</el-checkbox>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="uploadLoading" @click="uploadVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploadLoading" @click="startUpload">开始上传</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="webVisible" title="新增网页链接" width="560px">
      <el-form label-width="110px">
        <el-form-item label="网页地址">
          <el-input v-model="webForm.url" placeholder="https://help.example.com/article/123" />
        </el-form-item>
        <el-form-item label="抓取范围">
          <el-radio-group v-model="webForm.depth">
            <el-radio label="当前页面" />
            <el-radio label="当前页面和一级子链接" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="正文规则">
          <el-checkbox v-model="webForm.cleanNav">过滤导航、广告和页脚</el-checkbox>
          <el-checkbox v-model="webForm.keepImages">保留图片说明</el-checkbox>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="webVisible = false">取消</el-button>
        <el-button type="primary" @click="startWebImport">开始抓取</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="failureVisible" title="解析失败原因" width="520px">
      <div class="failure-box">
        <strong>{{ selectedDocument?.name }}</strong>
        <p>{{ selectedDocument?.error }}</p>
        <ul>
          <li>可重试解析，适合临时网络或服务异常。</li>
          <li>可重新上传，适合文件加密、格式损坏或网页需要登录。</li>
          <li>失败任务会进入工作台风险队列。</li>
        </ul>
      </div>
      <template #footer>
        <el-button @click="failureVisible = false">关闭</el-button>
        <el-button plain>重新上传</el-button>
        <el-button type="primary" @click="failureVisible = false">重试解析</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="rebuildVisible" title="重建知识库索引" width="500px">
      <div class="failure-box">
        <strong>确定要重建 {{ currentKb.name }} 的全部索引吗？</strong>
        <p>重建期间问答仍可使用旧索引。完成后会自动切换到新索引，并生成抽样质检结果。</p>
      </div>
      <template #footer>
        <el-button @click="rebuildVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmRebuild">确认重建</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="chunkDrawerVisible" title="文档分段预览" size="460px">
      <template #default>
        <div class="chunk-doc-title">{{ selectedDocument?.name }}</div>
        <div class="chunk-controls">
          <el-input placeholder="搜索分段关键词" :prefix-icon="Search" clearable />
          <div class="chunk-meta">
            <span>分块策略：自动</span>
            <span>均值：380 tokens</span>
          </div>
        </div>
        <div class="chunk-list">
          <article v-for="chunk in chunkList" :key="chunk.id" class="chunk-card">
            <div class="chunk-head">
              <strong>Chunk #{{ chunk.id }}</strong>
              <span>第 {{ chunk.page }} 页 · {{ chunk.title }}</span>
            </div>
            <p>{{ chunk.content }}</p>
            <div class="chunk-actions">
              <el-button size="small" plain>禁用</el-button>
              <el-button size="small" type="primary" plain>编辑</el-button>
              <el-button size="small" type="success" plain>复制引用</el-button>
            </div>
          </article>
        </div>
      </template>
    </el-drawer>

    <el-drawer v-model="taskDrawerVisible" title="入库任务详情" size="420px">
      <div class="task-drawer">
        <strong>{{ activeTaskTitle }}</strong>
        <p>{{ activeTaskDescription }}</p>
        <div v-for="step in ingestionStepList" :key="step.name" class="task-step" :class="`task-step--${step.status}`">
          <span>{{ step.status === 'done' ? '✓' : step.status === 'running' ? '●' : step.status === 'failed' ? '!' : '○' }}</span>
          <div>
            <strong>{{ step.name }}</strong>
            <small>{{ step.description }}</small>
            <el-progress :percentage="step.progress" :show-text="false" :stroke-width="5" />
          </div>
        </div>
      </div>
    </el-drawer>

    <el-drawer v-model="metricDrawerVisible" :title="metricDetail.title" size="460px">
      <div class="metric-drawer">
        <div class="metric-overview">
          <span>{{ metricDetail.label }}</span>
          <strong>{{ metricDetail.value }}</strong>
          <p>{{ metricDetail.description }}</p>
        </div>

        <div v-if="metricDetail.type === 'documents'" class="metric-section">
          <h3>全部文档</h3>
          <button
            v-for="doc in documentList"
            :key="doc.id"
            class="detail-row"
            @click="openDocumentFromMetric(doc)"
          >
            <span>
              <strong>{{ doc.name }}</strong>
              <small>{{ doc.type }} · {{ doc.size }} · {{ doc.updatedAt }}</small>
            </span>
            <KfStatusTag :status="doc.status" :progress="doc.progress" />
          </button>
        </div>

        <div v-else-if="metricDetail.type === 'chunks'" class="metric-section">
          <h3>各文档切片</h3>
          <button
            v-for="doc in documentList"
            :key="doc.id"
            class="detail-row"
            @click="openDocumentFromMetric(doc)"
          >
            <span>
              <strong>{{ doc.name }}</strong>
              <small>点击查看分段内容</small>
            </span>
            <b>{{ doc.chunks }}</b>
          </button>
        </div>

        <div v-else-if="metricDetail.type === 'failed'" class="metric-section">
          <h3>失败任务</h3>
          <div v-if="failedDocuments.length === 0" class="empty-detail">
            当前没有失败任务。
          </div>
          <button
            v-for="doc in failedDocuments"
            :key="doc.id"
            class="detail-row danger"
            @click="openFailureFromMetric(doc)"
          >
            <span>
              <strong>{{ doc.name }}</strong>
              <small>{{ doc.error || '暂无失败原因' }}</small>
            </span>
            <KfStatusTag :status="doc.status" :progress="doc.progress" />
          </button>
        </div>

        <div v-else class="metric-section">
          <h3>说明</h3>
          <div class="detail-row static">
            <span>
              <strong>{{ metricDetail.title }}</strong>
              <small>{{ metricDetail.help }}</small>
            </span>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Link, Refresh, Search, Upload, UploadFilled } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import KfStatusTag from '@/components/knowflow/business/KfStatusTag.vue'
import {
  createUploadDocument,
  createUrlDocument,
  getChunks,
  getDocuments,
  getIngestionSteps,
  getKnowledgeBase,
  uploadDocumentFile
} from '@/api/knowflow/knowflow.js'

const route = useRoute()
const keyword = ref('')
const typeFilter = ref('all')
const statusFilter = ref('all')
const uploadVisible = ref(false)
const webVisible = ref(false)
const failureVisible = ref(false)
const rebuildVisible = ref(false)
const taskDrawerVisible = ref(false)
const chunkDrawerVisible = ref(false)
const metricDrawerVisible = ref(false)
const selectedDocument = ref(null)
const activeTaskDocument = ref(null)
const selectedMetric = ref('documents')
const currentKbData = ref(null)
const documentList = ref([])
const chunkList = ref([])
const ingestionStepList = ref([])
const uploadFiles = ref([])
const uploadLoading = ref(false)
const uploadForm = ref({
  strategy: 'auto',
  chunkSize: 512,
  overlap: 100,
  autoIndex: true,
  autoTest: true
})
const webForm = ref({
  url: 'https://help.example.com/refund-policy',
  depth: '当前页面和一级子链接',
  cleanNav: true,
  keepImages: true
})

const currentKb = computed(() => currentKbData.value || { name: '', description: '', documents: 0, chunks: 0, hitRate: null, updatedAt: '' })

const failedDocumentCount = computed(() => documentList.value.filter(doc => doc.status === 'failed').length)

const failedDocuments = computed(() => documentList.value.filter(doc => doc.status === 'failed'))

const latestDocument = computed(() => documentList.value[0] || null)

const metricDetail = computed(() => {
  const latest = latestDocument.value
  const definitions = {
    documents: {
      type: 'documents',
      title: '文档数详情',
      label: '当前知识库文档数',
      value: currentKb.value.documents,
      description: '统计当前知识库下未删除的文档记录，上传成功后会自动刷新。',
      help: '文档数来自 kf_document，按知识库过滤并排除已删除记录。'
    },
    chunks: {
      type: 'chunks',
      title: 'Chunk 数详情',
      label: '当前知识库 Chunk 数',
      value: currentKb.value.chunks?.toLocaleString?.() || currentKb.value.chunks || 0,
      description: '统计文档解析后生成的可检索分段，是 RAG 检索和引用的基础。',
      help: 'Chunk 数来自 kf_document_chunk，并与向量库中的 vector_doc_id 建立关联。'
    },
    hitRate: {
      type: 'hitRate',
      title: '命中率详情',
      label: '当前命中率',
      value: currentKb.value.hitRate ? `${currentKb.value.hitRate}%` : '--',
      description: '用于衡量问答能否命中知识库资料。当前阶段展示数据库中的知识库指标值。',
      help: '后续会由问答日志、引用数量、反馈结果和知识缺口任务共同计算。'
    },
    updated: {
      type: 'updated',
      title: '最近更新详情',
      label: '最近更新时间',
      value: currentKb.value.updatedAt,
      description: latest ? `最近更新来自《${latest.name}》。` : '暂无文档更新记录。',
      help: '最近更新时间来自知识库 updated_at，会在上传文档、生成 Chunk 或更新索引时刷新。'
    },
    failed: {
      type: 'failed',
      title: '失败任务详情',
      label: '失败任务数',
      value: failedDocumentCount.value,
      description: failedDocumentCount.value
        ? '以下文档需要查看失败原因后重试。'
        : '当前没有失败任务，入库链路处于健康状态。',
      help: '失败任务来自 kf_document.status = failed。'
    }
  }
  return definitions[selectedMetric.value] || definitions.documents
})

const activeTaskTitle = computed(() => {
  return activeTaskDocument.value?.name || latestDocument.value?.name || '暂无入库任务'
})

const activeTaskDescription = computed(() => {
  if (uploadLoading.value) {
    return '文件正在上传并进入解析、切片、向量化流程。页面会在后端返回后自动刷新任务结果。'
  }
  const doc = activeTaskDocument.value || latestDocument.value
  if (!doc) {
    return '选择文档上传后，这里会展示从上传到索引完成的全过程。'
  }
  if (doc.status === 'ready') {
    return `当前阶段：基础入库完成，已生成 ${doc.chunks || 0} 个 Chunk。`
  }
  if (doc.status === 'failed') {
    return `当前阶段：入库失败。${doc.error || '请查看失败原因后重试。'}`
  }
  if (doc.status === 'indexing') {
    return '当前阶段：向量化索引，正在写入 PgVector 并建立引用关系。'
  }
  if (doc.status === 'parsing') {
    return '当前阶段：文本解析，正在提取正文和章节结构。'
  }
  return '当前阶段：等待入库任务执行。'
})

const filteredDocuments = computed(() => {
  return documentList.value
    .filter(doc => typeFilter.value === 'all' || doc.type === typeFilter.value)
    .filter(doc => statusFilter.value === 'all' || doc.status === statusFilter.value)
    .filter(doc => !keyword.value.trim() || doc.name.includes(keyword.value.trim()))
})

const openChunks = (row) => {
  selectedDocument.value = row
  chunkDrawerVisible.value = true
  getChunks({ documentId: row.id })
    .then(data => {
      chunkList.value = data
    })
    .catch(() => {
      chunkList.value = []
    })
}

const openFailure = (row) => {
  selectedDocument.value = row
  failureVisible.value = true
}

const openMetricDetail = (type) => {
  selectedMetric.value = type
  metricDrawerVisible.value = true
}

const openDocumentFromMetric = (doc) => {
  metricDrawerVisible.value = false
  openChunks(doc)
}

const openFailureFromMetric = (doc) => {
  metricDrawerVisible.value = false
  openFailure(doc)
}

const buildUploadingSteps = (filename) => [
  { name: '文件上传', description: `正在上传《${filename}》并校验大小、格式和重复文件`, status: 'running', progress: 35 },
  { name: '文本解析', description: '等待文件保存完成后提取正文、标题和章节结构', status: 'waiting', progress: 0 },
  { name: '智能切片', description: '等待解析结果生成可检索分段', status: 'waiting', progress: 0 },
  { name: '向量化索引', description: '等待分段写入 PgVector 并建立引用关系', status: 'waiting', progress: 0 },
  { name: '抽样质检', description: '基础入库完成后执行召回和引用验证', status: 'waiting', progress: 0 }
]

const refreshDetail = async (documentId) => {
  const [kb, docs, steps] = await Promise.all([
    getKnowledgeBase(route.params.id),
    getDocuments({ kbId: route.params.id }),
    getIngestionSteps({ kbId: route.params.id, documentId })
  ])
  currentKbData.value = kb
  documentList.value = docs
  ingestionStepList.value = steps
}

const startUpload = async () => {
  const files = uploadFiles.value.map(item => item.raw).filter(Boolean)
  const displayName = files[0]?.name || '新上传文档.pdf'
  uploadLoading.value = true
  activeTaskDocument.value = {
    name: displayName,
    status: 'parsing',
    chunks: 0
  }
  ingestionStepList.value = buildUploadingSteps(displayName)
  taskDrawerVisible.value = true

  const request = files.length
    ? Promise.all(files.map(file => uploadDocumentFile({ kbId: currentKb.value.id, file })))
    : createUploadDocument({ kbId: currentKb.value.id, name: '新上传文档.pdf' }).then(doc => [doc])

  try {
    const docs = await request
    const latestDoc = docs[0]
    activeTaskDocument.value = latestDoc
    await refreshDetail(latestDoc?.id)
    uploadFiles.value = []
    uploadVisible.value = false
    ElMessage.success(files.length ? '文档已完成入库处理' : '上传任务已进入入库队列')
  } catch (error) {
    activeTaskDocument.value = {
      name: displayName,
      status: 'failed',
      chunks: 0,
      error: '上传失败，请确认后端服务和文件格式'
    }
    ingestionStepList.value = [
      { name: '文件上传', description: '上传请求失败，请检查后端服务、文件格式和大小限制', status: 'failed', progress: 30 },
      { name: '文本解析', description: '未开始', status: 'waiting', progress: 0 },
      { name: '智能切片', description: '未开始', status: 'waiting', progress: 0 },
      { name: '向量化索引', description: '未开始', status: 'waiting', progress: 0 },
      { name: '抽样质检', description: '未开始', status: 'waiting', progress: 0 }
    ]
    uploadVisible.value = false
    ElMessage.warning('上传失败，请确认后端服务和文件格式')
  } finally {
    uploadLoading.value = false
  }
}

const startWebImport = () => {
  createUrlDocument({ kbId: currentKb.value.id, url: webForm.value.url })
    .then(doc => {
      activeTaskDocument.value = doc
      return refreshDetail(doc.id)
    })
    .then(() => {
      webVisible.value = false
      taskDrawerVisible.value = true
      ElMessage.success('网页抓取任务已创建')
    })
    .catch(() => {
      webVisible.value = false
      taskDrawerVisible.value = true
      ElMessage.warning('后端暂不可用，当前展示静态原型流程')
    })
}

const confirmRebuild = () => {
  rebuildVisible.value = false
  taskDrawerVisible.value = true
  ElMessage.success('知识库重建索引任务已创建')
}

const reindex = async (row) => {
  await ElMessageBox.confirm(`确定要重建《${row.name}》的索引吗？`, '重建索引', {
    type: 'warning'
  })
  ElMessage.success('已加入重建队列')
}

const deleteDoc = async (row) => {
  await ElMessageBox.confirm(`将删除《${row.name}》及所有分段和向量数据，此操作不可撤销。`, '确认删除', {
    type: 'warning',
    confirmButtonText: '确认删除',
    confirmButtonClass: 'el-button--danger'
  })
  ElMessage.success('原型操作：已删除')
}

const loadDetail = async () => {
  try {
    const [kb, docs, steps] = await Promise.all([
      getKnowledgeBase(route.params.id),
      getDocuments({ kbId: route.params.id }),
      getIngestionSteps({ kbId: route.params.id })
    ])
    currentKbData.value = kb
    documentList.value = docs
    ingestionStepList.value = steps
    activeTaskDocument.value = docs[0] || null
  } catch (error) {
    ElMessage.warning('后端暂不可用，当前展示静态原型数据')
  }
}

onMounted(loadDetail)
</script>

<style scoped>
.summary-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 18px;
}

.summary-card {
  padding: 18px;
  text-align: left;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;
}

.summary-card span {
  display: block;
  color: #64748b;
  font-size: 13px;
}

.summary-card strong {
  display: block;
  margin-top: 8px;
  color: #172033;
  font-size: 24px;
}

.summary-card small {
  display: block;
  margin-top: 8px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 700;
}

.summary-card:hover,
.summary-card:focus-visible {
  border-color: #14b8a6;
  box-shadow: 0 10px 22px rgba(15, 118, 110, 0.12);
  outline: none;
  transform: translateY(-1px);
}

.summary-card.warning strong {
  color: #b45309;
}

.ingestion-panel,
.table-panel {
  padding: 18px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.ingestion-panel {
  margin-bottom: 18px;
}

.ingestion-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.ingestion-head h2 {
  margin: 0;
  color: #172033;
  font-size: 17px;
}

.ingestion-head p {
  margin: 6px 0 0;
  color: #64748b;
  font-size: 13px;
}

.ingestion-steps {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
}

.ingestion-step {
  display: grid;
  gap: 8px;
  min-height: 116px;
  padding: 12px;
  text-align: left;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.ingestion-step strong {
  color: #172033;
  font-size: 14px;
}

.ingestion-step span {
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}

.step--running {
  background: #eff6ff;
  border-color: #bfdbfe;
}

.step--done {
  background: #ecfdf5;
  border-color: #a7f3d0;
}

.step--failed {
  background: #fef2f2;
  border-color: #fecaca;
}

.step--waiting {
  background: #f8fafc;
}

.table-toolbar {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 160px 160px;
  gap: 12px;
  margin-bottom: 14px;
}

.document-table {
  width: 100%;
}

.doc-name strong,
.doc-name span {
  display: block;
}

.doc-name strong {
  color: #172033;
}

.doc-name span {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.upload-box {
  width: 100%;
}

.upload-icon {
  color: #0f766e;
  font-size: 32px;
}

.chunk-options {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.failure-box {
  color: #334155;
  line-height: 1.7;
}

.failure-box p {
  color: #b91c1c;
}

.chunk-doc-title {
  margin-bottom: 14px;
  color: #172033;
  font-weight: 700;
}

.chunk-controls {
  display: grid;
  gap: 10px;
  margin-bottom: 14px;
}

.chunk-meta {
  display: flex;
  gap: 10px;
  color: #64748b;
  font-size: 12px;
}

.chunk-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.chunk-card {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.chunk-head {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.chunk-head strong {
  color: #0f766e;
  font-size: 13px;
}

.chunk-head span {
  color: #64748b;
  font-size: 12px;
}

.chunk-card p {
  color: #334155;
  font-size: 13px;
  line-height: 1.7;
}

.chunk-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.task-drawer {
  display: grid;
  gap: 14px;
}

.task-drawer > p {
  margin: 0;
  color: #64748b;
  line-height: 1.6;
}

.task-step {
  display: grid;
  grid-template-columns: 28px minmax(0, 1fr);
  gap: 10px;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.task-step > span {
  color: #0f766e;
  font-weight: 800;
}

.task-step--running {
  background: #eff6ff;
  border-color: #bfdbfe;
}

.task-step--done {
  background: #ecfdf5;
  border-color: #a7f3d0;
}

.task-step--failed {
  background: #fef2f2;
  border-color: #fecaca;
}

.task-step--failed > span {
  color: #dc2626;
}

.task-step strong,
.task-step small {
  display: block;
}

.task-step small {
  margin: 4px 0 8px;
  color: #64748b;
}

.metric-drawer {
  display: grid;
  gap: 16px;
}

.metric-overview {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.metric-overview span,
.metric-overview p {
  color: #64748b;
  font-size: 13px;
}

.metric-overview strong {
  display: block;
  margin: 8px 0;
  color: #172033;
  font-size: 26px;
}

.metric-overview p {
  margin: 0;
  line-height: 1.6;
}

.metric-section {
  display: grid;
  gap: 10px;
  max-height: 58vh;
  overflow: auto;
  padding-right: 2px;
}

.metric-section h3 {
  margin: 0;
  color: #172033;
  font-size: 15px;
}

.detail-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  width: 100%;
  padding: 12px;
  text-align: left;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
}

.detail-row.static {
  cursor: default;
}

.detail-row:not(.static):hover {
  border-color: #14b8a6;
  background: #f0fdfa;
}

.detail-row.danger:not(.static):hover {
  border-color: #fca5a5;
  background: #fef2f2;
}

.detail-row span,
.detail-row strong,
.detail-row small {
  display: block;
}

.detail-row strong {
  color: #172033;
  font-size: 13px;
}

.detail-row small {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}

.detail-row b {
  color: #0f766e;
  font-size: 18px;
}

.empty-detail {
  padding: 18px;
  color: #64748b;
  text-align: center;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
}

@media (max-width: 900px) {
  .summary-grid,
  .table-toolbar,
  .ingestion-steps {
    grid-template-columns: 1fr;
  }
}
</style>
