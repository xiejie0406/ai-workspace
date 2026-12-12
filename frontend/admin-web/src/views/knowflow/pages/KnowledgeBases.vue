<template>
  <div>
    <KfPageHeader
      title="知识库"
      description="管理企业知识库，上传文档并构建智能问答能力。"
    >
      <el-button type="primary" :icon="Plus" @click="createDialogVisible = true">新建知识库</el-button>
    </KfPageHeader>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索知识库" :prefix-icon="Search" clearable />
      <el-select v-model="category" placeholder="分类">
        <el-option label="全部分类" value="all" />
        <el-option label="售前支持" value="售前支持" />
        <el-option label="售后服务" value="售后服务" />
        <el-option label="人事制度" value="人事制度" />
        <el-option label="制造运维" value="制造运维" />
      </el-select>
      <el-select v-model="sort" placeholder="排序">
        <el-option label="最近更新" value="updated" />
        <el-option label="命中率最高" value="hitRate" />
        <el-option label="文档最多" value="documents" />
      </el-select>
    </div>

    <section v-if="!filteredKnowledgeBases.length" class="empty-kb">
      <strong>暂无匹配的知识库</strong>
      <span>可以清空筛选条件，或新建一个业务知识库。</span>
      <el-button type="primary" :icon="Plus" @click="createDialogVisible = true">新建知识库</el-button>
    </section>

    <section v-else class="kb-grid">
      <article
        v-for="kb in filteredKnowledgeBases"
        :key="kb.id"
        class="kb-card"
        @click="router.push(`/knowflow/kb/${kb.id}`)"
      >
        <div class="kb-card-head">
          <span class="kb-icon">{{ kb.icon }}</span>
          <el-dropdown @command="handleCommand">
            <el-button :icon="MoreFilled" text @click.stop />
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit">编辑信息</el-dropdown-item>
                <el-dropdown-item command="permission">权限设置</el-dropdown-item>
                <el-dropdown-item command="export">导出数据</el-dropdown-item>
                <el-dropdown-item command="delete" divided>删除</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
        <h2>{{ kb.name }}</h2>
        <p>{{ kb.description }}</p>
        <div class="kb-stats">
          <span>{{ kb.documents }} 文档</span>
          <span>{{ kb.chunks.toLocaleString() }} 分段</span>
          <span>{{ kb.hitRate ? `命中率 ${kb.hitRate}%` : '新建' }}</span>
        </div>
        <div class="kb-footer">
          <span>更新：{{ kb.updatedAt }}</span>
          <KfStatusTag :status="kb.status" />
        </div>
      </article>

      <button class="kb-card create-card" @click="createDialogVisible = true">
        <el-icon><Plus /></el-icon>
        <strong>新建知识库</strong>
        <span>为部门、业务流程或产品线创建独立知识空间</span>
      </button>
    </section>

    <el-dialog v-model="createDialogVisible" title="新建知识库" width="620px">
      <el-form label-width="92px">
        <el-form-item label="知识库名称">
          <el-input v-model="createForm.name" placeholder="例如：售后 SOP 库" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="createForm.description" type="textarea" :rows="3" placeholder="说明知识库用途和适用人群" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="createForm.category" placeholder="选择分类" style="width: 100%">
            <el-option label="售前支持" value="售前支持" />
            <el-option label="售后服务" value="售后服务" />
            <el-option label="人事制度" value="人事制度" />
            <el-option label="制造运维" value="制造运维" />
            <el-option label="财务" value="财务" />
          </el-select>
        </el-form-item>
        <el-form-item label="可见范围">
          <el-radio-group v-model="createForm.visibility">
            <el-radio label="全员可读" />
            <el-radio label="指定成员" />
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="createForm.visibility === '指定成员'" label="成员范围">
          <el-select v-model="createForm.members" multiple placeholder="选择部门或成员" style="width: 100%">
            <el-option label="客服部" value="客服部" />
            <el-option label="产品部" value="产品部" />
            <el-option label="HRBP" value="HRBP" />
            <el-option label="财务部" value="财务部" />
          </el-select>
        </el-form-item>
        <el-form-item label="解析策略">
          <el-select v-model="createForm.strategy" style="width: 100%">
            <el-option label="自动识别标题和段落" value="auto" />
            <el-option label="按固定 token 切片" value="token" />
            <el-option label="按 Markdown 标题切片" value="markdown" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建后">
          <el-checkbox v-model="createForm.openUpload">立即上传第一批文档</el-checkbox>
        </el-form-item>
      </el-form>
      <div class="dialog-preview">
        <strong>创建后会生成：</strong>
        <span>知识库空间、默认权限、解析策略、空状态引导和文档入库队列。</span>
      </div>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitCreate">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { MoreFilled, Plus, Search } from '@element-plus/icons-vue'
import KfPageHeader from '@/components/knowflow/business/KfPageHeader.vue'
import KfStatusTag from '@/components/knowflow/business/KfStatusTag.vue'
import { createKnowledgeBase, getKnowledgeBases } from '@/api/knowflow/knowflow.js'
import { knowledgeBases } from '@/components/knowflow/mock/knowflow.js'

const router = useRouter()
const keyword = ref('')
const category = ref('all')
const sort = ref('updated')
const createDialogVisible = ref(false)
const knowledgeBaseList = ref([...knowledgeBases])
const createForm = ref({
  name: '客户服务知识库',
  description: '沉淀客服常见问题、售后流程、话术模板和异常升级规则。',
  category: '售后服务',
  visibility: '指定成员',
  members: ['客服部'],
  strategy: 'auto',
  openUpload: true
})

const filteredKnowledgeBases = computed(() => {
  const normalizedKeyword = keyword.value.trim()
  return knowledgeBaseList.value
    .filter(kb => category.value === 'all' || kb.category === category.value)
    .filter(kb => !normalizedKeyword || `${kb.name}${kb.description}`.includes(normalizedKeyword))
    .slice()
    .sort((a, b) => {
      if (sort.value === 'hitRate') return (b.hitRate || 0) - (a.hitRate || 0)
      if (sort.value === 'documents') return b.documents - a.documents
      return 0
    })
})

const handleCommand = (command) => {
  ElMessage.info(`原型操作：${command}`)
}

const submitCreate = () => {
  createKnowledgeBase(createForm.value)
    .then(kb => {
      createDialogVisible.value = false
      knowledgeBaseList.value = [kb, ...knowledgeBaseList.value]
      if (createForm.value.openUpload) {
        ElMessage.success('知识库已创建，将进入文档入库页')
        router.push(`/knowflow/kb/${kb.id}`)
        return
      }
      ElMessage.success('知识库已创建')
    })
    .catch(() => {
      createDialogVisible.value = false
      ElMessage.warning('后端暂不可用，已保留静态原型交互')
    })
}

const loadKnowledgeBases = async () => {
  try {
    knowledgeBaseList.value = await getKnowledgeBases()
  } catch (error) {
    ElMessage.warning('后端暂不可用，当前展示静态原型数据')
  }
}

onMounted(loadKnowledgeBases)
</script>

<style scoped>
.toolbar {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 180px 180px;
  gap: 12px;
  margin-bottom: 18px;
}

.kb-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.empty-kb {
  display: grid;
  justify-items: center;
  gap: 10px;
  padding: 48px 20px;
  text-align: center;
  background: #fff;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
}

.empty-kb strong {
  color: #172033;
  font-size: 18px;
}

.empty-kb span {
  color: #64748b;
}

.kb-card {
  display: flex;
  flex-direction: column;
  min-height: 236px;
  padding: 18px;
  text-align: left;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
  cursor: pointer;
}

.kb-card:hover {
  border-color: #14b8a6;
  transform: translateY(-1px);
}

.kb-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.kb-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  font-size: 22px;
  background: #f1f5f9;
  border-radius: 8px;
}

.kb-card h2 {
  margin: 16px 0 8px;
  color: #172033;
  font-size: 18px;
}

.kb-card p {
  min-height: 44px;
  margin: 0;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

.kb-stats {
  display: grid;
  grid-template-columns: 1fr;
  gap: 6px;
  margin-top: 16px;
  color: #334155;
  font-size: 13px;
  font-weight: 650;
}

.kb-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 16px;
  color: #64748b;
  font-size: 12px;
}

.create-card {
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: #0f766e;
  border: 1px dashed #14b8a6;
  background: #f0fdfa;
}

.create-card .el-icon {
  font-size: 28px;
}

.create-card span {
  max-width: 210px;
  color: #64748b;
  text-align: center;
  font-size: 13px;
}

.dialog-preview {
  padding: 12px;
  color: #475569;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.dialog-preview strong,
.dialog-preview span {
  display: block;
}

.dialog-preview span {
  margin-top: 4px;
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 1180px) {
  .kb-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .toolbar,
  .kb-grid {
    grid-template-columns: 1fr;
  }
}
</style>
