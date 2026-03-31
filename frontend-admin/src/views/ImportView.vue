<template>
  <div class="import-view">
    <div class="card">
      <el-steps :active="store.currentStep" finish-status="success" align-center>
        <el-step title="上传文件" description="选择Excel文件" />
        <el-step title="数据库配置" description="配置目标数据库" />
        <el-step title="表配置" description="设置目标表" />
        <el-step title="执行导入" description="查看导入进度" />
      </el-steps>
    </div>

    <transition name="fade-slide" mode="out-in">
      <FileUploadStep v-if="store.currentStep === 0" key="step0" />
      <DbConfigStep v-else-if="store.currentStep === 1" key="step1" />
      <TableConfigStep v-else-if="store.currentStep === 2" key="step2" @start-import="startImport" />
      <ProgressStep v-else-if="store.currentStep === 3" key="step3" @cancel="cancelImport" @retry="retryImport" />
    </transition>
  </div>
</template>

<script setup>
import { onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useImportStore } from '@/stores/import'
import { importApi } from '@/api'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client/dist/sockjs'

import FileUploadStep from './import/FileUploadStep.vue'
import DbConfigStep from './import/DbConfigStep.vue'
import TableConfigStep from './import/TableConfigStep.vue'
import ProgressStep from './import/ProgressStep.vue'

const store = useImportStore()
const importing = ref(false)

let stompClient = null
let progressTimer = null

function connectWebSocket(taskId) {
  // 先断开旧连接
  disconnectWebSocket()

  try {
    stompClient = new Client({
      webSocketFactory: () => new SockJS('/api/ws'),
      reconnectDelay: 3000,
      onConnect: () => {
        stompClient.subscribe(`/topic/progress/${taskId}`, (message) => {
          try {
            const data = JSON.parse(message.body)
            store.progress = data
            if (['COMPLETED', 'FAILED', 'CANCELLED'].includes(data.status)) {
              disconnectWebSocket()
            }
          } catch (e) {
            console.warn('解析WebSocket消息失败', e)
          }
        })
      },
      onStompError: (frame) => {
        console.warn('WebSocket STOMP错误，回退到轮询', frame)
        fallbackToPolling(taskId)
      },
      onWebSocketError: () => {
        console.warn('WebSocket连接失败，回退到轮询')
        fallbackToPolling(taskId)
      },
    })
    stompClient.activate()
  } catch (e) {
    console.warn('WebSocket初始化失败，回退到轮询', e)
    fallbackToPolling(taskId)
  }
}

function disconnectWebSocket() {
  if (stompClient) {
    try { stompClient.deactivate() } catch (e) { /* ignore */ }
    stompClient = null
  }
  if (progressTimer) {
    clearInterval(progressTimer)
    progressTimer = null
  }
}

function fallbackToPolling(taskId) {
  disconnectWebSocket()
  progressTimer = setInterval(async () => {
    if (!store.currentTaskId) return
    try {
      const res = await importApi.getProgress(taskId)
      store.progress = res.data
      if (['COMPLETED', 'FAILED', 'CANCELLED'].includes(res.data.status)) {
        clearInterval(progressTimer)
        progressTimer = null
      }
    } catch (e) {
      console.warn('轮询进度失败', e)
    }
  }, 1000)
}

async function startImport() {
  importing.value = true
  try {
    const res = await importApi.start({
      filePath: store.fileInfo.filePath,
      fileName: store.fileInfo.fileName,
      fileSize: store.fileInfo.fileSize,
      sheetIndex: store.selectedSheet,
      headerRow: store.headerRow,
      dataStartRow: store.headerRow + 1,
      connectionId: store.connectionId,
      targetTable: store.targetTable,
      createTable: store.createTable,
      columnMapping: store.columnMapping,
    })
    store.currentTaskId = res.data.id
    store.nextStep()
    connectWebSocket(res.data.id)
  } catch (e) {
    ElMessage.error('启动导入失败: ' + (e.message || '未知错误'))
  } finally {
    importing.value = false
  }
}

async function cancelImport() {
  try {
    await importApi.cancel(store.currentTaskId)
    ElMessage.info('取消请求已发送')
  } catch (e) {
    ElMessage.error('取消失败: ' + (e.message || '未知错误'))
  }
}

async function retryImport() {
  try {
    await importApi.retry(store.currentTaskId)
    connectWebSocket(store.currentTaskId)
  } catch (e) {
    ElMessage.error('重试失败: ' + (e.message || '未知错误'))
  }
}

onUnmounted(() => {
  disconnectWebSocket()
})
</script>

<style lang="scss" scoped>
.import-view {
  max-width: 1000px;
  margin: 0 auto;
}

/* 步骤切换过渡动画 */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.3s ease;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateX(30px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateX(-30px);
}
</style>
