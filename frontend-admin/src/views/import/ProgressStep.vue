<template>
  <div class="step-card">
    <div class="card-title">导入进度</div>

    <div v-if="store.progress" class="progress-panel">
      <el-progress
        :percentage="store.progress.percentage || 0"
        :stroke-width="20"
        :status="progressStatus"
        :text-inside="true"
      />

      <div class="progress-stats">
        <div class="stat-item">
          <div class="stat-label">状态</div>
          <el-tag :type="statusTagType(store.progress.status)" size="large">{{ statusText(store.progress.status) }}</el-tag>
        </div>
        <div class="stat-item">
          <div class="stat-label">已导入</div>
          <div class="stat-value">{{ store.progress.importedRows || 0 }} / {{ store.progress.totalRows || 0 }}</div>
        </div>
        <div class="stat-item">
          <div class="stat-label">错误行</div>
          <div class="stat-value error">{{ store.progress.errorRows || 0 }}</div>
        </div>
        <div class="stat-item">
          <div class="stat-label">速度</div>
          <div class="stat-value">{{ store.progress.speed || 0 }} 行/秒</div>
        </div>
        <div class="stat-item">
          <div class="stat-label">预计剩余</div>
          <div class="stat-value">{{ store.progress.estimatedTime || '--' }}</div>
        </div>
      </div>

      <div v-if="store.progress.errorMessage" class="error-message">
        <el-alert :title="store.progress.errorMessage" type="error" show-icon :closable="false" />
      </div>

      <div class="step-actions">
        <el-button v-if="store.progress.status === 'RUNNING'" type="danger" @click="$emit('cancel')">
          <el-icon><Close /></el-icon> 取消导入
        </el-button>
        <el-button v-if="store.progress.status === 'FAILED'" type="warning" @click="$emit('retry')">
          <el-icon><RefreshRight /></el-icon> 重试
        </el-button>
        <el-button v-if="['COMPLETED', 'FAILED', 'CANCELLED'].includes(store.progress.status)" type="primary" @click="store.reset()">
          <el-icon><Plus /></el-icon> 新建导入
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useImportStore } from '@/stores/import'

defineEmits(['cancel', 'retry'])

const store = useImportStore()
const progressStatus = ref(undefined)

watch(() => store.progress?.status, (val) => {
  if (val === 'COMPLETED') progressStatus.value = 'success'
  else if (val === 'FAILED') progressStatus.value = 'exception'
  else progressStatus.value = undefined
})

function statusTagType(status) {
  return { PENDING: 'info', RUNNING: '', COMPLETED: 'success', FAILED: 'danger', CANCELLED: 'warning' }[status] || 'info'
}

function statusText(status) {
  return { PENDING: '等待中', RUNNING: '导入中', COMPLETED: '已完成', FAILED: '失败', CANCELLED: '已取消' }[status] || status
}
</script>
