<template>
  <div class="medical-consult-container">
    <!-- 左侧：咨询界面 -->
    <div class="consult-panel">
      <el-card class="box-card">
        <template #header>
          <div class="card-header">
            <span class="title">🏥 医疗咨询助手</span>
            <el-tag type="warning" size="small">辅助决策工具</el-tag>
          </div>
        </template>
        
        <!-- 输入表单 -->
        <el-form label-width="100px" :model="consultForm">
          <el-form-item label="专科">
            <el-select v-model="consultForm.specialty" placeholder="选择专科" style="width: 100%">
              <el-option label="内分泌科" value="内分泌科" />
              <el-option label="心内科" value="心内科" />
              <el-option label="神经内科" value="神经内科" />
              <el-option label="消化内科" value="消化内科" />
            </el-select>
          </el-form-item>
          
          <el-form-item label="患者信息">
            <el-input
              v-model="consultForm.patientInfo"
              type="textarea"
              :rows="2"
              placeholder="年龄、性别、病史、症状等（可选）"
            />
          </el-form-item>
          
          <el-form-item label="咨询问题">
            <el-input
              v-model="consultForm.question"
              type="textarea"
              :rows="3"
              placeholder="例如：2型糖尿病患者的用药方案推荐"
            />
          </el-form-item>
          
          <el-form-item>
            <el-button 
              type="primary" 
              @click="startConsult"
              :loading="isConsulting"
              :disabled="!consultForm.question"
            >
              {{ isConsulting ? '咨询中...' : '开始咨询' }}
            </el-button>
            <el-button 
              v-if="isConsulting" 
              @click="stopConsult"
            >
              停止
            </el-button>
          </el-form-item>
        </el-form>
        
        <!-- AI回答区域 -->
        <div class="answer-section" v-if="currentAnswer">
          <el-divider content-position="left">
            <span class="section-title">💡 AI建议</span>
          </el-divider>
          
          <div class="answer-content markdown-body" v-html="renderedAnswer"></div>
          
          <!-- 免责声明 -->
          <div class="disclaimer">
            <strong>⚠️ 重要提示</strong>
            <p>本建议仅供医生参考，最终诊疗方案请结合患者实际情况判断。</p>
          </div>
          
          <!-- 评价反馈 -->
          <div class="feedback-section">
            <el-divider />
            <div class="rate-container">
              <p>对本次咨询的评价：</p>
              <el-rate v-model="rating" @change="submitRating" />
            </div>
          </div>
        </div>
      </el-card>
    </div>
    
    <!-- 右侧：使用说明 -->
    <div class="history-panel">
      <el-card>
        <template #header>
          <span>📋 使用说明</span>
        </template>
        <el-timeline>
          <el-timeline-item timestamp="准备工作" type="primary">
            确保后端服务已启动
          </el-timeline-item>
          <el-timeline-item timestamp="加载知识库" type="success">
            首次使用请点击加载
            <el-button type="primary" link size="small" @click="loadKnowledgeBase">立即加载</el-button>
          </el-timeline-item>
          <el-timeline-item timestamp="开始咨询" type="warning">
            选择专科，输入问题，点击"开始咨询"
          </el-timeline-item>
          <el-timeline-item timestamp="查看结果" type="info">
            实时查看AI建议和参考文献
          </el-timeline-item>
        </el-timeline>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onBeforeUnmount } from 'vue'
import { ElMessage } from 'element-plus'
import { renderMarkdown } from '@/components/knowflow/markdown'
import { request, connectSSE } from '@/api/knowflow/index'
import { API_BASE_URL } from '@/api/knowflow/config.js'

// 表单数据
const consultForm = ref({
  specialty: '',
  patientInfo: '',
  question: ''
})

// 状态控制
const isConsulting = ref(false)
const currentAnswer = ref('')
const rating = ref(0)
let eventSource = null


// 渲染 Markdown
const renderedAnswer = computed(() => {
  if (!currentAnswer.value) return ''
  return renderMarkdown(currentAnswer.value)
})

/**
 * 加载知识库
 */
const loadKnowledgeBase = async () => {
  try {
    const { data: result } = await request.post('/medical/knowledge/load')
    if (result.success) {
      ElMessage.success(`加载成功，共 ${result.documentCount} 个文档`)
    } else {
      ElMessage.error('加载失败: ' + result.error)
    }
  } catch (e) {
    ElMessage.error('请求失败，请检查后端服务')
  }
}

/**
 * 开始咨询
 */
const startConsult = () => {
  if (!consultForm.value.question) {
    ElMessage.warning('请输入咨询问题')
    return
  }
  
  isConsulting.value = true
  currentAnswer.value = ''
  rating.value = 0
  
  // 构建请求参数
  const params = new URLSearchParams({
    question: consultForm.value.question,
    // 医生/操作人身份由服务端取若依登录用户。
  })
  
  if (consultForm.value.specialty) {
    params.append('specialty', consultForm.value.specialty)
  }
  if (consultForm.value.patientInfo) {
    params.append('patientInfo', consultForm.value.patientInfo)
  }
  
  // 创建 SSE 连接

  
  if (eventSource) {
    eventSource.close()
  }
  
  eventSource = connectSSE('/medical/consult/stream', Object.fromEntries(params))
  eventSource.onopen = () => { isConsulting.value = true }
  
  eventSource.onmessage = (event) => {
    if (event.data === '[DONE]') { isConsulting.value = false; eventSource.close(); return }
    currentAnswer.value += event.data
  }
  
  eventSource.onerror = (error) => {
    // SSE 在连接结束时也可能触发 error，需要判断
    if (eventSource.readyState === 2) {
       // 正常关闭
       isConsulting.value = false
    } else {
       console.error('SSE Error:', error)
       isConsulting.value = false
       eventSource.close()
       if (!currentAnswer.value) {
         ElMessage.error('连接中断，请检查后端服务')
       }
    }
  }
  
  // 监听自定义完成事件（如果后端发送的话）
  eventSource.addEventListener('complete', () => {
    isConsulting.value = false
    eventSource.close()
  })
}

/**
 * 停止咨询
 */
const stopConsult = () => {
  if (eventSource) {
    eventSource.close()
  }
  isConsulting.value = false
  ElMessage.info('已停止咨询')
}

/**
 * 提交评分
 */
const submitRating = () => {
  if (rating.value > 0) {
    ElMessage.success(`感谢您的评分：${rating.value} 星`)
    // TODO: 调用后端提交评分
  }
}
onBeforeUnmount(() => eventSource?.close())
</script>

<style scoped>
.medical-consult-container {
  display: flex;
  gap: 20px;
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
  height: calc(100vh - 40px);
}

.consult-panel {
  flex: 1;
  overflow-y: auto;
}

.history-panel {
  width: 300px;
  flex-shrink: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title {
  font-size: 18px;
  font-weight: bold;
}

.answer-section {
  margin-top: 30px;
}

.section-title {
  font-size: 16px;
  font-weight: bold;
  color: #409EFF;
}

.answer-content {
  background: #f5f7fa;
  padding: 20px;
  border-radius: 8px;
  line-height: 1.6;
  min-height: 100px;
}

.disclaimer {
  margin-top: 20px;
  padding: 12px;
  background: #fff3cd;
  border-left: 4px solid #ffc107;
  border-radius: 4px;
  font-size: 14px;
  color: #856404;
}

.disclaimer p {
  margin: 5px 0 0;
}

.feedback-section {
  margin-top: 20px;
  text-align: center;
}

.rate-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

/* Markdown 样式微调 */
:deep(.markdown-body) {
  background-color: transparent;
  padding: 0;
}
:deep(.markdown-body p) {
  margin-bottom: 1em;
}
:deep(.markdown-body ul) {
  padding-left: 1.5em;
  margin-bottom: 1em;
}
</style>
