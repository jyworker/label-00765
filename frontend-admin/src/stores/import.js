import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useImportStore = defineStore('import', () => {
  // 当前步骤 0-文件上传 1-数据库配置 2-表配置 3-导入进度
  const currentStep = ref(0)

  // 上传的文件信息
  const fileInfo = ref(null)

  // 选中的工作表
  const selectedSheet = ref(0)

  // 表头行号（从0开始）
  const headerRow = ref(0)

  // 数据库连接ID
  const connectionId = ref(null)

  // 目标表名
  const targetTable = ref('')

  // 是否新建表
  const createTable = ref(false)

  // 列映射
  const columnMapping = ref({})

  // 当前任务ID
  const currentTaskId = ref(null)

  // 进度信息
  const progress = ref(null)

  function reset() {
    currentStep.value = 0
    fileInfo.value = null
    selectedSheet.value = 0
    headerRow.value = 0
    connectionId.value = null
    targetTable.value = ''
    createTable.value = false
    columnMapping.value = {}
    currentTaskId.value = null
    progress.value = null
  }

  function nextStep() {
    if (currentStep.value < 3) currentStep.value++
  }

  function prevStep() {
    if (currentStep.value > 0) currentStep.value--
  }

  return {
    currentStep,
    fileInfo,
    selectedSheet,
    headerRow,
    connectionId,
    targetTable,
    createTable,
    columnMapping,
    currentTaskId,
    progress,
    reset,
    nextStep,
    prevStep,
  }
})
