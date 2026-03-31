<template>
  <div class="step-card">
    <div class="card-title">目标表配置</div>

    <el-form label-width="120px">
      <el-form-item label="新建表">
        <el-switch v-model="store.createTable" />
      </el-form-item>
      <el-form-item v-if="!store.createTable" label="选择表">
        <el-select v-model="store.targetTable" filterable placeholder="输入表名搜索" style="width: 100%" @focus="loadTables">
          <el-option v-for="t in tables" :key="t" :label="t" :value="t" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="store.createTable" label="新表名">
        <el-input v-model="store.targetTable" placeholder="输入新表名称" @blur="validateTableName" />
        <div v-if="tableNameError" class="field-error">{{ tableNameError }}</div>
      </el-form-item>
    </el-form>

    <!-- DDL 预览 -->
    <div v-if="store.createTable && ddlPreview" style="margin-top: 16px">
      <div class="card-title">建表 DDL（可手动编辑）</div>
      <el-input type="textarea" v-model="ddlPreview" :rows="14" class="ddl-preview" />
      <div style="margin-top: 12px; display: flex; gap: 8px; align-items: center">
        <el-button type="success" :loading="creatingTable" @click="executeEditedDDL">
          <el-icon><Plus /></el-icon> 执行建表
        </el-button>
        <el-button @click="previewDDL">
          <el-icon><RefreshRight /></el-icon> 重新生成
        </el-button>
        <span style="font-size: 12px; color: #909399">提示：可直接修改上方 SQL 语句，修改后点击"执行建表"</span>
      </div>
    </div>

    <!-- 已有表结构 -->
    <div v-if="!store.createTable && tableColumns.length > 0" style="margin-top: 16px">
      <div class="card-title">表结构</div>
      <el-table :data="tableColumns" border size="small">
        <el-table-column prop="name" label="列名" width="180" />
        <el-table-column prop="type" label="类型" width="120" />
        <el-table-column prop="size" label="长度" width="80" />
        <el-table-column prop="nullable" label="可空" width="80">
          <template #default="{ row }">
            <el-tag :type="row.nullable ? 'success' : 'danger'" size="small">{{ row.nullable ? '是' : '否' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remarks" label="备注" />
      </el-table>
    </div>

    <div class="step-actions">
      <el-button @click="store.prevStep()"><el-icon><ArrowLeft /></el-icon> 上一步</el-button>
      <el-button type="primary" :disabled="!store.targetTable" :loading="importing" @click="$emit('startImport')">
        <el-icon><Upload /></el-icon> 开始导入
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useImportStore } from '@/stores/import'
import { dbApi, tableApi } from '@/api'

defineEmits(['startImport'])

const store = useImportStore()
const tables = ref([])
const tableColumns = ref([])
const tableNameError = ref('')
const ddlPreview = ref('')
const creatingTable = ref(false)
const importing = ref(false)

async function loadTables() {
  if (!store.connectionId) return
  try {
    const res = await dbApi.getTables(store.connectionId)
    tables.value = res.data
  } catch (e) {
    ElMessage.error('加载表列表失败: ' + (e.message || '未知错误'))
  }
}

watch(() => store.targetTable, async (val) => {
  if (!val || store.createTable) { tableColumns.value = []; return }
  try {
    const res = await dbApi.getTableInfo(store.connectionId, val)
    tableColumns.value = res.data
  } catch (e) {
    ElMessage.error('加载表结构失败: ' + (e.message || '未知错误'))
  }
})

watch(() => store.createTable, async (val) => {
  if (val && store.targetTable && store.fileInfo) await previewDDL()
})

watch(() => store.targetTable, async () => {
  if (store.createTable && store.targetTable && store.fileInfo) await previewDDL()
})

async function validateTableName() {
  if (!store.targetTable) return
  try {
    const res = await tableApi.validateName(store.targetTable)
    if (!res.data.valid) { tableNameError.value = res.data.message }
    else { tableNameError.value = ''; if (store.createTable && store.fileInfo) await previewDDL() }
  } catch (e) {
    ElMessage.error('验证表名失败: ' + (e.message || '未知错误'))
  }
}

async function previewDDL() {
  try {
    const res = await tableApi.previewDDL({
      connectionId: store.connectionId,
      tableName: store.targetTable,
      filePath: store.fileInfo.filePath,
      sheetIndex: store.selectedSheet,
      headerRow: store.headerRow,
    })
    ddlPreview.value = res.data
  } catch (e) {
    ElMessage.error('生成DDL失败: ' + (e.message || '未知错误'))
  }
}

async function executeEditedDDL() {
  if (!ddlPreview.value || !ddlPreview.value.trim()) {
    ElMessage.warning('DDL 语句不能为空')
    return
  }
  creatingTable.value = true
  try {
    await tableApi.executeDDL(store.connectionId, ddlPreview.value)
    ElMessage.success('建表成功')
  } catch (e) {
    ElMessage.error('建表失败: ' + (e.message || '未知错误'))
  } finally {
    creatingTable.value = false
  }
}
</script>
