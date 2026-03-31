import axios from 'axios'
import { ElMessage } from 'element-plus'

const api = axios.create({
  baseURL: '/api',
  timeout: 60000,
})

api.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message))
    }
    return res
  },
  (error) => {
    const msg = error.response?.data?.message || error.message || '网络错误'
    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

// File API
export const fileApi = {
  upload: (file, onProgress) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/file/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: onProgress,
    })
  },
  preview: (filePath, sheetIndex = 0, maxRows = 100, headerRow = 0) =>
    api.get('/file/preview', { params: { filePath, sheetIndex, maxRows, headerRow } }),
  getSheets: (filePath) => api.get('/file/sheets', { params: { filePath } }),
  getColumns: (filePath, sheetIndex = 0) =>
    api.get('/file/columns', { params: { filePath, sheetIndex } }),
  deleteFile: (filePath) => api.delete('/file', { params: { filePath } }),
}

// Database API
export const dbApi = {
  test: (data) => api.post('/database/test', data),
  save: (data) => api.post('/database/save', data),
  list: () => api.get('/database/connections'),
  remove: (id) => api.delete(`/database/connections/${id}`),
  getTables: (connId) => api.get(`/database/tables/${connId}`),
  getTableInfo: (connId, tableName) => api.get(`/database/table-info/${connId}/${tableName}`),
  getVersion: (connId) => api.get(`/database/version/${connId}`),
}

// Table API
export const tableApi = {
  previewDDL: (data) => api.post('/table/preview-ddl', data),
  create: (data) => api.post('/table/create', data),
  validateName: (tableName) => api.post('/table/validate-name', null, { params: { tableName } }),
  executeDDL: (connectionId, ddl) => api.post('/table/execute-ddl', ddl, {
    params: { connectionId },
    headers: { 'Content-Type': 'text/plain' },
  }),
}

// Import API
export const importApi = {
  start: (data) => api.post('/import/start', data),
  cancel: (taskId) => api.post(`/import/cancel/${taskId}`),
  getProgress: (taskId) => api.get(`/import/progress/${taskId}`),
  listTasks: (page = 1, size = 20, status) =>
    api.get('/import/tasks', { params: { page, size, status } }),
  getTask: (taskId) => api.get(`/import/tasks/${taskId}`),
  retry: (taskId) => api.post(`/import/retry/${taskId}`),
}

// Log API
export const logApi = {
  list: (params) => api.get('/log/list', { params }),
  detail: (id) => api.get(`/log/detail/${id}`),
  exportUrl: (taskId) => `/api/log/export/${taskId}`,
  stats: (taskId) => api.get(`/log/stats/${taskId}`),
}

export default api
