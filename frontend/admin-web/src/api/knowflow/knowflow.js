import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getDashboardOverview = () => {
  return request.get('/knowflow/dashboard/overview').then(unwrap)
}

export const getKnowledgeBases = params => {
  return request.get('/knowflow/kb', { params }).then(unwrap)
}

export const getKnowledgeBase = id => {
  return request.get(`/knowflow/kb/${id}`).then(unwrap)
}

export const createKnowledgeBase = data => {
  return request.post('/knowflow/kb', data).then(unwrap)
}

export const getDocuments = params => {
  return request.get('/knowflow/documents', { params }).then(unwrap)
}

export const createUploadDocument = data => {
  return request.post('/knowflow/documents/upload', data).then(unwrap)
}

export const uploadDocumentFile = ({ kbId, file }) => {
  const formData = new FormData()
  formData.append('kbId', kbId)
  formData.append('file', file)
  return request.post('/knowflow/documents/upload', formData).then(unwrap)
}

export const createUrlDocument = data => {
  return request.post('/knowflow/documents/url', data).then(unwrap)
}

export const getIngestionSteps = params => {
  return request.get('/knowflow/documents/ingestion-steps', { params }).then(unwrap)
}

export const getChunks = params => {
  return request.get('/knowflow/chunks', { params }).then(unwrap)
}

export const getChatSessions = params => {
  return request.get('/knowflow/chat/sessions', { params }).then(unwrap)
}

export const getChatMessages = params => {
  return request.get('/knowflow/chat/messages', { params }).then(unwrap)
}

export const getCitations = params => {
  return request.get('/knowflow/citations', { params }).then(unwrap)
}

export const askKnowledgeBase = data => {
  return request.post('/knowflow/chat/ask', data).then(unwrap)
}

export const getQaLogs = params => {
  return request.get('/knowflow/qa-logs', { params }).then(unwrap)
}

export const createQaLog = data => {
  return request.post('/knowflow/qa-logs', data).then(unwrap)
}

export const getQualityTasks = () => {
  return request.get('/knowflow/quality-tasks').then(unwrap)
}

export const createQualityTask = data => {
  return request.post('/knowflow/quality-tasks', data).then(unwrap)
}
