<template>
  <div class="connections-view">
    <div class="card">
      <div class="card-title">
        <span>数据库连接管理</span>
        <el-button type="primary" size="small" @click="showDialog = true">
          <el-icon><Plus /></el-icon>
          新建连接
        </el-button>
      </div>

      <el-table :data="connections" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="连接名称" min-width="150" />
        <el-table-column prop="dbType" label="类型" width="100">
          <template #default="{ row }">
            <el-tag size="small">{{ row.dbType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="地址" min-width="200">
          <template #default="{ row }">{{ row.host }}:{{ row.port }}</template>
        </el-table-column>
        <el-table-column prop="dbName" label="数据库" width="150" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="lastTestTime" label="最后测试" width="170" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" link @click="testConn(row)">测试</el-button>
            <el-popconfirm title="确定删除此连接？" @confirm="deleteConn(row.id)">
              <template #reference>
                <el-button type="danger" size="small" link>删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新建连接对话框 -->
    <el-dialog v-model="showDialog" title="新建数据库连接" width="600px" destroy-on-close>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="连接名称" prop="name">
          <el-input v-model="form.name" placeholder="如: 生产环境MySQL" />
        </el-form-item>
        <el-form-item label="数据库类型" prop="dbType">
          <el-radio-group v-model="form.dbType">
            <el-radio-button value="MYSQL">MySQL</el-radio-button>
            <el-radio-button value="ORACLE">Oracle</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="主机地址" prop="host">
          <div class="host-port-row">
            <el-input v-model="form.host" placeholder="Docker内用mysql，本地用localhost" class="host-input" />
            <el-form-item label="端口" prop="port" class="port-item" label-width="50px">
              <el-input v-model.number="form.port" type="number" placeholder="3306" style="width: 120px" />
            </el-form-item>
          </div>
        </el-form-item>
        <el-form-item label="数据库名" prop="dbName">
          <el-input v-model="form.dbName" placeholder="数据库名称或SID" />
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="数据库用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="数据库密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveConn">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { dbApi } from '@/api'

const connections = ref([])
const loading = ref(false)
const showDialog = ref(false)
const saving = ref(false)
const formRef = ref(null)

const form = ref({
  name: '', dbType: 'MYSQL', host: 'mysql', port: 3306, dbName: '', username: 'root', password: '',
})

const rules = {
  name: [{ required: true, message: '请输入连接名称', trigger: 'blur' }],
  host: [{ required: true, message: '请输入主机地址', trigger: 'blur' }],
  port: [{ required: true, message: '请输入端口', trigger: 'blur' }],
  dbName: [{ required: true, message: '请输入数据库名', trigger: 'blur' }],
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

watch(() => form.value.dbType, (val) => {
  form.value.port = val === 'ORACLE' ? 1521 : 3306
})

async function loadConnections() {
  loading.value = true
  try {
    const res = await dbApi.list()
    connections.value = res.data
  } finally {
    loading.value = false
  }
}

async function testConn(row) {
  ElMessage.info('正在测试连接...')
  // 需要密码，这里用占位
  const res = await dbApi.test({
    name: row.name, dbType: row.dbType, host: row.host, port: row.port,
    dbName: row.dbName, username: row.username, password: '***',
  })
  if (res.data.success) {
    ElMessage.success('连接成功: ' + res.data.dbVersion)
  } else {
    ElMessage.error('连接失败: ' + res.data.error)
  }
}

async function saveConn() {
  try { await formRef.value.validate() } catch { return }
  saving.value = true
  try {
    await dbApi.save(form.value)
    ElMessage.success('保存成功')
    showDialog.value = false
    loadConnections()
  } finally {
    saving.value = false
  }
}

async function deleteConn(id) {
  await dbApi.remove(id)
  ElMessage.success('已删除')
  loadConnections()
}

onMounted(loadConnections)
</script>

<style lang="scss" scoped>
.connections-view {
  .card-title {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
}

.host-port-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  width: 100%;

  .host-input {
    flex: 1;
  }

  .port-item {
    margin-bottom: 0;
    flex-shrink: 0;
  }
}
</style>
