<template>
  <div class="step-card">
    <div class="card-title">数据库连接配置</div>

    <div v-if="connections.length > 0" style="margin-bottom: 24px">
      <div style="margin-bottom: 8px; color: #606266">选择已保存的连接：</div>
      <el-select v-model="store.connectionId" placeholder="选择已有连接" style="width: 100%" clearable @change="onConnectionSelect">
        <el-option v-for="c in connections" :key="c.id" :label="`${c.name} (${c.dbType} - ${c.host}:${c.port})`" :value="c.id" />
      </el-select>
    </div>

    <el-divider v-if="connections.length > 0">或新建连接</el-divider>

    <el-form :model="dbForm" :rules="dbRules" ref="dbFormRef" label-width="120px">
      <el-form-item label="连接名称" prop="name">
        <el-input v-model="dbForm.name" placeholder="如: 生产环境MySQL" />
      </el-form-item>
      <el-form-item label="数据库类型" prop="dbType">
        <el-radio-group v-model="dbForm.dbType">
          <el-radio-button value="MYSQL">MySQL</el-radio-button>
          <el-radio-button value="ORACLE">Oracle</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="主机地址" prop="host">
        <div class="host-port-row">
          <el-input v-model="dbForm.host" placeholder="Docker内用mysql，本地用localhost" class="host-input" />
          <el-form-item label="端口" prop="port" class="port-item" label-width="50px">
            <el-input v-model.number="dbForm.port" type="number" placeholder="3306" style="width: 120px" />
          </el-form-item>
        </div>
      </el-form-item>
      <el-form-item label="数据库名" prop="dbName">
        <el-input v-model="dbForm.dbName" placeholder="数据库名称或SID" />
      </el-form-item>
      <el-form-item label="用户名" prop="username">
        <el-input v-model="dbForm.username" />
      </el-form-item>
      <el-form-item label="密码" prop="password">
        <el-input v-model="dbForm.password" type="password" show-password />
      </el-form-item>
      <el-form-item>
        <el-button type="warning" :loading="testing" @click="testConnection">
          <el-icon><Connection /></el-icon> 测试连接
        </el-button>
        <el-button type="success" :loading="saving" @click="saveConnection">
          <el-icon><Check /></el-icon> 保存连接
        </el-button>
      </el-form-item>
    </el-form>

    <div v-if="testResult" class="test-result" :class="{ success: testResult.success }">
      <el-icon v-if="testResult.success"><CircleCheckFilled /></el-icon>
      <el-icon v-else><CircleCloseFilled /></el-icon>
      <span v-if="testResult.success">连接成功 | {{ testResult.dbVersion }} | 响应: {{ testResult.responseTime }}</span>
      <span v-else>连接失败: {{ testResult.error }}</span>
    </div>

    <div class="step-actions">
      <el-button @click="store.prevStep()"><el-icon><ArrowLeft /></el-icon> 上一步</el-button>
      <el-button type="primary" :disabled="!store.connectionId" @click="store.nextStep()">
        下一步 <el-icon><ArrowRight /></el-icon>
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useImportStore } from '@/stores/import'
import { dbApi } from '@/api'

const store = useImportStore()
const connections = ref([])
const dbFormRef = ref(null)
const dbForm = ref({
  name: '', dbType: 'MYSQL', host: 'mysql', port: 3306, dbName: '', username: 'root', password: '',
})
const dbRules = {
  name: [{ required: true, message: '请输入连接名称', trigger: 'blur' }],
  dbType: [{ required: true, message: '请选择数据库类型', trigger: 'change' }],
  host: [{ required: true, message: '请输入主机地址', trigger: 'blur' }],
  port: [{ required: true, message: '请输入端口号', trigger: 'blur' }],
  dbName: [{ required: true, message: '请输入数据库名', trigger: 'blur' }],
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}
const testing = ref(false)
const saving = ref(false)
const testResult = ref(null)

watch(() => dbForm.value.dbType, (val) => { dbForm.value.port = val === 'ORACLE' ? 1521 : 3306 })

async function loadConnections() {
  try {
    const res = await dbApi.list()
    connections.value = res.data
  } catch (e) {
    ElMessage.error('加载连接列表失败: ' + (e.message || '未知错误'))
  }
}

function onConnectionSelect(id) { store.connectionId = id }

async function testConnection() {
  try { await dbFormRef.value.validate() } catch { return }
  testing.value = true
  testResult.value = null
  try {
    const res = await dbApi.test(dbForm.value)
    testResult.value = res.data
  } catch (e) {
    testResult.value = { success: false, error: e.message || '测试连接失败' }
  } finally {
    testing.value = false
  }
}

async function saveConnection() {
  try { await dbFormRef.value.validate() } catch { return }
  saving.value = true
  try {
    const res = await dbApi.save(dbForm.value)
    store.connectionId = res.data.id
    ElMessage.success('连接已保存')
    loadConnections()
  } catch (e) {
    ElMessage.error('保存连接失败: ' + (e.message || '未知错误'))
  } finally {
    saving.value = false
  }
}

onMounted(loadConnections)
</script>
