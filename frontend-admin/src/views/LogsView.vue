<template>
  <div class="logs-view">
    <div class="card">
      <div class="card-title">
        <span>操作日志</span>
        <div class="title-actions">
          <el-input
            v-model="taskIdFilter"
            placeholder="任务ID"
            style="width: 120px"
            clearable
            @change="loadLogs"
          />
          <el-select v-model="levelFilter" placeholder="日志级别" clearable style="width: 120px" @change="loadLogs">
            <el-option label="INFO" value="INFO" />
            <el-option label="WARN" value="WARN" />
            <el-option label="ERROR" value="ERROR" />
          </el-select>
          <el-button
            v-if="taskIdFilter"
            type="success"
            @click="exportLogs"
          >
            <el-icon><Download /></el-icon>
            导出日志 CSV
          </el-button>
          <el-button
            v-if="!taskIdFilter && total > 0"
            type="info"
            plain
            disabled
          >
            <el-icon><Download /></el-icon>
            请先筛选任务ID后导出
          </el-button>
        </div>
      </div>

      <!-- 统计卡片 -->
      <div v-if="stats && taskIdFilter" class="stats-row">
        <div class="stat-card">
          <div class="stat-num">{{ stats.total || 0 }}</div>
          <div class="stat-label">总计</div>
        </div>
        <div class="stat-card info">
          <div class="stat-num">{{ stats.info || 0 }}</div>
          <div class="stat-label">INFO</div>
        </div>
        <div class="stat-card warn">
          <div class="stat-num">{{ stats.warn || 0 }}</div>
          <div class="stat-label">WARN</div>
        </div>
        <div class="stat-card error">
          <div class="stat-num">{{ stats.error || 0 }}</div>
          <div class="stat-label">ERROR</div>
        </div>
      </div>

      <el-table :data="logs" border stripe v-loading="loading" @row-click="showDetail">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="taskId" label="任务ID" width="90" />
        <el-table-column prop="level" label="级别" width="90">
          <template #default="{ row }">
            <el-tag :type="levelType(row.level)" size="small">{{ row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="message" label="消息" min-width="300" show-overflow-tooltip />
        <el-table-column prop="rowNumber" label="行号" width="80" />
        <el-table-column prop="createdAt" label="时间" width="170" />
      </el-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          @size-change="loadLogs"
          @current-change="loadLogs"
        />
      </div>
    </div>

    <!-- 日志详情 -->
    <el-drawer v-model="drawerVisible" title="日志详情" size="480px">
      <div v-if="currentLog" class="log-detail">
        <div class="detail-row">
          <span class="label">ID:</span>
          <span>{{ currentLog.id }}</span>
        </div>
        <div class="detail-row">
          <span class="label">任务ID:</span>
          <span>{{ currentLog.taskId }}</span>
        </div>
        <div class="detail-row">
          <span class="label">级别:</span>
          <el-tag :type="levelType(currentLog.level)" size="small">{{ currentLog.level }}</el-tag>
        </div>
        <div class="detail-row">
          <span class="label">行号:</span>
          <span>{{ currentLog.rowNumber || '--' }}</span>
        </div>
        <div class="detail-row">
          <span class="label">时间:</span>
          <span>{{ currentLog.createdAt }}</span>
        </div>
        <div class="detail-row">
          <span class="label">消息:</span>
          <span>{{ currentLog.message }}</span>
        </div>
        <div v-if="currentLog.detail" class="detail-row">
          <span class="label">详情:</span>
          <pre class="detail-content">{{ currentLog.detail }}</pre>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { logApi } from '@/api'

const route = useRoute()
const logs = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)
const taskIdFilter = ref(route.query.taskId || '')
const levelFilter = ref('')
const stats = ref(null)
const drawerVisible = ref(false)
const currentLog = ref(null)

async function loadLogs() {
  loading.value = true
  try {
    const res = await logApi.list({
      taskId: taskIdFilter.value || undefined,
      level: levelFilter.value || undefined,
      page: page.value,
      size: pageSize.value,
    })
    logs.value = res.data.records
    total.value = res.data.total

    if (taskIdFilter.value) {
      const statsRes = await logApi.stats(taskIdFilter.value)
      stats.value = statsRes.data
    } else {
      stats.value = null
    }
  } finally {
    loading.value = false
  }
}

async function showDetail(row) {
  try {
    const res = await logApi.detail(row.id)
    currentLog.value = res.data
    drawerVisible.value = true
  } catch (e) {
    ElMessage.error('加载日志详情失败: ' + (e.message || '未知错误'))
  }
}

function exportLogs() {
  window.open(logApi.exportUrl(taskIdFilter.value), '_blank')
}

function levelType(level) {
  return { INFO: 'info', WARN: 'warning', ERROR: 'danger' }[level] || 'info'
}

onMounted(loadLogs)
</script>

<style lang="scss" scoped>
.logs-view {
  .card-title {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .title-actions {
    display: flex;
    gap: 8px;
    align-items: center;
  }

  .stats-row {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 16px;
    margin-bottom: 16px;

    .stat-card {
      text-align: center;
      padding: 16px;
      border-radius: 8px;
      background: #f5f7fa;

      .stat-num {
        font-size: 24px;
        font-weight: 700;
        color: #303133;
      }
      .stat-label {
        font-size: 12px;
        color: #909399;
        margin-top: 4px;
      }

      &.info { background: #ecf5ff; .stat-num { color: #409eff; } }
      &.warn { background: #fdf6ec; .stat-num { color: #e6a23c; } }
      &.error { background: #fef0f0; .stat-num { color: #f56c6c; } }
    }
  }

  .log-detail {
    .detail-row {
      padding: 12px 0;
      border-bottom: 1px solid #ebeef5;
      display: flex;
      gap: 12px;

      .label {
        color: #909399;
        min-width: 60px;
        flex-shrink: 0;
      }
    }

    .detail-content {
      background: #f5f7fa;
      padding: 12px;
      border-radius: 6px;
      font-size: 13px;
      white-space: pre-wrap;
      word-break: break-all;
      max-height: 300px;
      overflow-y: auto;
    }
  }
}
</style>
