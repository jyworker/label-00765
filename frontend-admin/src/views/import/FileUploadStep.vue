<template>
  <div class="step-card">
    <div class="card-title">上传 Excel 文件</div>
    <el-upload
      class="upload-dragger"
      drag
      :auto-upload="false"
      :show-file-list="false"
      accept=".xls,.xlsx"
      :on-change="handleFileChange"
    >
      <div v-if="!store.fileInfo" class="upload-placeholder">
        <el-icon :size="48" color="#C0C4CC"><UploadFilled /></el-icon>
        <div class="upload-text">将文件拖到此处，或<em>点击上传</em></div>
        <div class="upload-hint">支持 .xls / .xlsx 格式，最大 100MB</div>
      </div>
      <div v-else class="upload-success">
        <el-icon :size="40" color="#67C23A"><CircleCheckFilled /></el-icon>
        <div class="file-name">{{ store.fileInfo.fileName }}</div>
        <div class="file-meta">大小: {{ formatSize(store.fileInfo.fileSize) }}</div>
      </div>
    </el-upload>

    <div v-if="uploadProgress > 0 && uploadProgress < 100" style="margin-top: 16px">
      <el-progress :percentage="uploadProgress" :stroke-width="8" />
    </div>

    <!-- 工作表选择 -->
    <div v-if="sheets.length > 0" style="margin-top: 24px">
      <div class="card-title">选择工作表</div>
      <el-radio-group v-model="store.selectedSheet">
        <el-radio-button v-for="s in sheets" :key="s.index" :value="s.index">
          {{ s.name }} ({{ s.rows }} 行)
        </el-radio-button>
      </el-radio-group>
    </div>

    <!-- 表头行号配置 -->
    <div v-if="store.fileInfo" style="margin-top: 24px">
      <div class="card-title">表头设置</div>
      <div class="header-row-config">
        <span class="config-label">表头所在行（从第1行开始计数）：</span>
        <el-input-number v-model="headerRowDisplay" :min="1" :max="50" size="default" @change="onHeaderRowChange" />
        <span class="config-hint">如果 Excel 前几行是标题/说明，请设置为实际表头所在行号</span>
      </div>
    </div>

    <!-- 数据预览 -->
    <div v-if="previewData" style="margin-top: 24px">
      <div class="card-title">
        数据预览 (前 {{ previewData.rows.length }} 行 / 共 {{ previewData.totalRows }} 行)
      </div>
      <el-table :data="previewData.rows" border stripe max-height="400" size="small">
        <el-table-column v-for="h in previewData.headers" :key="h" :prop="h" :label="h" min-width="120" show-overflow-tooltip />
      </el-table>

      <div style="margin-top: 16px">
        <div class="card-title">列统计信息</div>
        <el-table :data="previewData.columnStats" border size="small">
          <el-table-column prop="name" label="列名" width="150" />
          <el-table-column prop="inferredType" label="推断类型" width="120">
            <template #default="{ row }">
              <el-tag size="small" type="info">{{ row.inferredType }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="nonNullCount" label="非空数" width="100" />
          <el-table-column prop="nullCount" label="空值数" width="100" />
          <el-table-column prop="distinctCount" label="去重数" width="100" />
          <el-table-column prop="maxLength" label="最大长度" width="100" />
        </el-table>
      </div>
    </div>

    <div class="step-actions">
      <el-button type="primary" :disabled="!store.fileInfo" @click="store.nextStep()">
        下一步 <el-icon><ArrowRight /></el-icon>
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useImportStore } from '@/stores/import'
import { fileApi } from '@/api'

const store = useImportStore()
const uploadProgress = ref(0)
const sheets = ref([])
const previewData = ref(null)
const headerRowDisplay = ref(1)

async function handleFileChange(uploadFile) {
  if (!uploadFile.raw) return
  const file = uploadFile.raw
  if (file.size > 100 * 1024 * 1024) {
    ElMessage.error('文件大小不能超过 100MB')
    return
  }
  try {
    uploadProgress.value = 0
    const res = await fileApi.upload(file, (e) => {
      uploadProgress.value = Math.round((e.loaded / e.total) * 100)
    })
    store.fileInfo = res.data
    uploadProgress.value = 100
    ElMessage.success('文件上传成功')
    const sheetsRes = await fileApi.getSheets(res.data.filePath)
    sheets.value = sheetsRes.data
    loadPreview()
  } catch (e) {
    uploadProgress.value = 0
    ElMessage.error('文件上传失败: ' + (e.message || '未知错误'))
  }
}

function onHeaderRowChange(val) {
  store.headerRow = val - 1
  loadPreview()
}

async function loadPreview() {
  if (!store.fileInfo) return
  try {
    const res = await fileApi.preview(store.fileInfo.filePath, store.selectedSheet, 100, store.headerRow)
    previewData.value = res.data
  } catch (e) {
    ElMessage.error('加载预览失败: ' + (e.message || '未知错误'))
  }
}

watch(() => store.selectedSheet, loadPreview)

function formatSize(bytes) {
  if (!bytes) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  let i = 0; let size = bytes
  while (size >= 1024 && i < units.length - 1) { size /= 1024; i++ }
  return size.toFixed(1) + ' ' + units[i]
}
</script>
