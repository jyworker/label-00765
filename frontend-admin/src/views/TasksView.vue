<template>
  <div class="tasks-view">
    <div class="card">
      <div class="card-title">
        <span>导入任务列表</span>
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 160px" @change="loadTasks">
          <el-option label="等待中" value="PENDING" />
          <el-option label="导入中" value="RUNNING" />
          <el-option label="已完成" value="COMPLETED" />
          <el-option label="失败" value="FAILED" />
          <el-option label="已取消" value="CANCELLED" />
        </el-select>
      </div>

      <el-table :data="tasks" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="fileName" label="文件名" min-width="180" show-overflow-tooltip />
        <el-table-column prop="targetTable" label="目标表" width="150" />
        <el-table-column prop="dbType" label="数据库" width="90">
          <template #default="{ row }">
            <el-tag size="small">{{ row.dbType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="200">
          <template #default="{ row }">
            <el-progress
              :percentage="row.totalRows > 0 ? Math.round(row.importedRows / row.totalRows * 100) : 0"
              :status="row.status === 'COMPLETED' ? 'success' : row.status === 'FAILED' ? 'exception' : undefined"
              :stroke-width="6"
            />
            <div style="font-size: 12px; color: #909399; margin-top: 2px">
              {{ row.importedRows || 0 }} / {{ row.totalRows || 0 }}
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="speed" label="速度" width="100">
          <template #default="{ row }">{{ row.speed || 0 }} 行/秒</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'RUNNING'"
              type="danger"
              size="small"
              link
              @click="cancelTask(row.id)"
            >取消</el-button>
            <el-button
              v-if="row.status === 'FAILED'"
              type="warning"
              size="small"
              link
              @click="retryTask(row.id)"
            >重试</el-button>
            <el-button
              type="primary"
              size="small"
              link
              @click="viewLogs(row.id)"
            >日志</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="loadTasks"
          @current-change="loadTasks"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { importApi } from '@/api'

const router = useRouter()
const tasks = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)
const statusFilter = ref('')

async function loadTasks() {
  loading.value = true
  try {
    const res = await importApi.listTasks(page.value, pageSize.value, statusFilter.value || undefined)
    tasks.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

async function cancelTask(id) {
  await importApi.cancel(id)
  ElMessage.info('取消请求已发送')
  setTimeout(loadTasks, 1000)
}

async function retryTask(id) {
  await importApi.retry(id)
  ElMessage.success('重试已启动')
  setTimeout(loadTasks, 1000)
}

function viewLogs(taskId) {
  router.push({ path: '/logs', query: { taskId } })
}

function statusType(s) {
  return { PENDING: 'info', RUNNING: '', COMPLETED: 'success', FAILED: 'danger', CANCELLED: 'warning' }[s] || 'info'
}

function statusLabel(s) {
  return { PENDING: '等待中', RUNNING: '导入中', COMPLETED: '已完成', FAILED: '失败', CANCELLED: '已取消' }[s] || s
}

onMounted(loadTasks)
</script>

<style lang="scss" scoped>
.tasks-view {
  .card-title {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
}
</style>
