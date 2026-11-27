<template>
  <div>
    <h2 class="ec-page-title">抓取任务</h2>

    <div class="ec-card task-card">
      <div class="ec-toolbar">
        <span class="panel-title">抓取任务</span>
        <div class="ec-toolbar-spacer" />
        <el-button type="primary" @click="openTaskDialog()">
          <el-icon><Plus /></el-icon>
          新增任务
        </el-button>
      </div>

      <el-table v-loading="taskLoading" :data="tasks" border stripe>
        <el-table-column prop="taskName" label="任务名称" min-width="150" />
        <el-table-column prop="targetUrl" label="目标地址" min-width="240" show-overflow-tooltip />
        <el-table-column prop="cronExpr" label="Cron 表达式" width="150">
          <template #default="{ row }">{{ row.cronExpr || '-' }}</template>
        </el-table-column>
        <el-table-column label="最近运行" width="170">
          <template #default="{ row }">{{ formatTime(row.lastRunTime) }}</template>
        </el-table-column>
        <el-table-column prop="lastResult" label="最近结果" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.lastResult || '-' }}</template>
        </el-table-column>
        <el-table-column label="启停" width="90">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status"
              :active-value="1"
              :inactive-value="0"
              @change="(value) => handleToggleStatus(row, value)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="success" :loading="runningId === row.id" @click="handleRun(row)">立即抓取</el-button>
            <el-button link type="primary" @click="openTaskDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDeleteTask(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="ec-card draft-card">
      <div class="ec-toolbar">
        <span class="panel-title">抓取草稿</span>
        <el-select v-model="draftStatus" placeholder="全部状态" clearable style="width: 140px" @change="handleDraftSearch">
          <el-option label="未处理" :value="0" />
          <el-option label="已入库" :value="1" />
          <el-option label="已忽略" :value="2" />
        </el-select>
        <el-button @click="loadDrafts">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
        <div class="ec-toolbar-spacer" />
        <span class="ec-text-light">共 {{ draftTotal }} 条草稿</span>
      </div>

      <el-table v-loading="draftLoading" :data="drafts" border stripe>
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="draft-detail">
              <div class="draft-detail-title">原始正文</div>
              <div class="draft-detail-text">{{ row.rawContent || '暂无正文' }}</div>
              <div v-if="row.rawUrl" class="draft-detail-link">
                原文链接：
                <a :href="row.rawUrl" target="_blank" rel="noreferrer">{{ row.rawUrl }}</a>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="rawTitle" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column prop="suggestedCategory" label="建议分类" width="130">
          <template #default="{ row }">{{ row.suggestedCategory || '-' }}</template>
        </el-table-column>
        <el-table-column prop="aiSummary" label="AI 摘要" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ row.aiSummary || '-' }}</template>
        </el-table-column>
        <el-table-column label="抓取时间" width="170">
          <template #default="{ row }">{{ formatTime(row.fetchTime) }}</template>
        </el-table-column>
        <el-table-column label="处理状态" width="100">
          <template #default="{ row }">
            <el-tag :type="draftStatusType(row.handleStatus)" size="small">
              {{ draftStatusText(row.handleStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.handleStatus === 0" link type="primary" @click="openAdoptDialog(row)">采纳</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="ec-pager">
        <el-pagination
          v-model:current-page="draftPage"
          v-model:page-size="draftSize"
          :total="draftTotal"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadDrafts"
          @size-change="handleDraftSearch"
        />
      </div>
    </div>

    <el-dialog v-model="taskDialogVisible" :title="taskForm.id ? '编辑抓取任务' : '新增抓取任务'" width="620px" @closed="resetTaskForm">
      <el-form ref="taskFormRef" :model="taskForm" :rules="taskRules" label-width="110px">
        <el-form-item label="任务名称" prop="taskName">
          <el-input v-model="taskForm.taskName" maxlength="100" placeholder="如：市民政局政策列表" />
        </el-form-item>
        <el-form-item label="目标地址" prop="targetUrl">
          <el-input v-model="taskForm.targetUrl" maxlength="500" placeholder="列表页地址 https://" />
        </el-form-item>
        <el-form-item label="列表选择器" prop="listSelector">
          <el-input v-model="taskForm.listSelector" maxlength="255" placeholder="可选，CSS 选择器" />
        </el-form-item>
        <el-form-item label="详情选择器" prop="detailSelector">
          <el-input v-model="taskForm.detailSelector" maxlength="255" placeholder="可选，CSS 选择器" />
        </el-form-item>
        <el-form-item label="Cron 表达式" prop="cronExpr">
          <el-input v-model="taskForm.cronExpr" maxlength="50" placeholder="如：0 0 6 * * ?" />
        </el-form-item>
        <el-form-item label="启用" prop="status">
          <el-switch v-model="taskForm.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="taskDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="taskSubmitting" @click="handleTaskSubmit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="adoptDialogVisible" title="采纳抓取草稿" width="620px">
      <el-form ref="adoptFormRef" :model="adoptForm" :rules="adoptRules" label-width="90px">
        <el-form-item label="草稿标题">
          <span>{{ adoptForm.rawTitle }}</span>
        </el-form-item>
        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="adoptForm.categoryId" filterable placeholder="请选择政策分类" style="width: 100%">
            <el-option v-for="item in flatCategories" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="口语化解读" prop="interpret">
          <el-input v-model="adoptForm.interpret" type="textarea" :rows="4" placeholder="可选，保存为政策解读" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adoptDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="adoptSubmitting" @click="handleAdopt">确认采纳</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="runResultVisible" title="抓取结果" width="520px">
      <el-alert type="success" :closable="false" show-icon title="抓取任务执行成功，已生成待处理草稿" />
      <el-descriptions v-if="runResult" :column="1" border size="small" class="run-result">
        <el-descriptions-item label="草稿 ID">{{ runResult.draftId || '-' }}</el-descriptions-item>
        <el-descriptions-item label="标题">{{ runResult.title || '-' }}</el-descriptions-item>
        <el-descriptions-item label="识别发布时间">{{ runResult.publishDate || '未识别' }}</el-descriptions-item>
        <el-descriptions-item label="耗时">{{ runResult.costMs || 0 }} ms</el-descriptions-item>
        <el-descriptions-item label="执行日志">
          <div class="run-log">
            目标地址抓取成功，解析标题「{{ runResult.title || '' }}」，生成 1 条草稿，请前往下方草稿列表采纳。
          </div>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="runResultVisible = false">知道了</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  adoptPolicyDraft,
  createCrawlTask,
  deleteCrawlTask,
  listCrawlTasks,
  listPolicyDrafts,
  runCrawlTask,
  updateCrawlTask
} from '@/api/adminPolicy'
import { listPolicyCategories } from '@/api/policy'

const tasks = ref([])
const taskLoading = ref(false)
const runningId = ref(null)

const drafts = ref([])
const draftLoading = ref(false)
const draftTotal = ref(0)
const draftPage = ref(1)
const draftSize = ref(10)
const draftStatus = ref(null)

const categories = ref([])
const flatCategories = computed(() => {
  const result = []
  const walk = (nodes, level) => {
    (nodes || []).forEach((node) => {
      result.push({ id: node.id, label: `${'　'.repeat(level)}${node.name}` })
      walk(node.children, level + 1)
    })
  }
  walk(categories.value, 0)
  return result
})

const taskDialogVisible = ref(false)
const taskSubmitting = ref(false)
const taskFormRef = ref(null)
const taskForm = reactive({
  id: null,
  taskName: '',
  targetUrl: '',
  listSelector: '',
  detailSelector: '',
  cronExpr: '',
  status: 1
})

const taskRules = {
  taskName: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  targetUrl: [{ required: true, message: '请输入目标地址', trigger: 'blur' }]
}

const adoptDialogVisible = ref(false)
const adoptSubmitting = ref(false)
const adoptFormRef = ref(null)
const adoptForm = reactive({
  id: null,
  rawTitle: '',
  categoryId: null,
  interpret: ''
})

const adoptRules = {
  categoryId: [{ required: true, message: '请选择政策分类', trigger: 'change' }]
}

const runResultVisible = ref(false)
const runResult = ref(null)

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

function draftStatusText(status) {
  return { 0: '未处理', 1: '已入库', 2: '已忽略' }[status] || '-'
}

function draftStatusType(status) {
  return { 0: 'warning', 1: 'success', 2: 'info' }[status] || 'info'
}

async function loadTasks() {
  taskLoading.value = true
  try {
    tasks.value = (await listCrawlTasks()) || []
  } catch (e) {
    tasks.value = []
  } finally {
    taskLoading.value = false
  }
}

async function loadDrafts() {
  draftLoading.value = true
  try {
    const data = await listPolicyDrafts({
      status: draftStatus.value,
      page: draftPage.value,
      size: draftSize.value
    })
    drafts.value = (data && data.records) || []
    draftTotal.value = (data && data.total) || 0
  } catch (e) {
    drafts.value = []
    draftTotal.value = 0
  } finally {
    draftLoading.value = false
  }
}

function handleDraftSearch() {
  draftPage.value = 1
  loadDrafts()
}

async function loadCategories() {
  try {
    categories.value = (await listPolicyCategories()) || []
  } catch (e) {
    categories.value = []
  }
}

function openTaskDialog(row) {
  if (row) {
    Object.assign(taskForm, {
      id: row.id,
      taskName: row.taskName,
      targetUrl: row.targetUrl,
      listSelector: row.listSelector || '',
      detailSelector: row.detailSelector || '',
      cronExpr: row.cronExpr || '',
      status: row.status === 0 ? 0 : 1
    })
  } else {
    resetTaskForm()
  }
  taskDialogVisible.value = true
}

function resetTaskForm() {
  Object.assign(taskForm, {
    id: null,
    taskName: '',
    targetUrl: '',
    listSelector: '',
    detailSelector: '',
    cronExpr: '',
    status: 1
  })
  if (taskFormRef.value) {
    taskFormRef.value.clearValidate()
  }
}

async function handleTaskSubmit() {
  if (!taskFormRef.value) {
    return
  }
  try {
    await taskFormRef.value.validate()
  } catch (e) {
    return
  }
  taskSubmitting.value = true
  const payload = {
    taskName: taskForm.taskName,
    targetUrl: taskForm.targetUrl,
    listSelector: taskForm.listSelector || null,
    detailSelector: taskForm.detailSelector || null,
    cronExpr: taskForm.cronExpr || null,
    status: taskForm.status
  }
  try {
    if (taskForm.id) {
      await updateCrawlTask(taskForm.id, payload)
      ElMessage.success('任务修改成功')
    } else {
      await createCrawlTask(payload)
      ElMessage.success('任务新增成功')
    }
    taskDialogVisible.value = false
    loadTasks()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    taskSubmitting.value = false
  }
}

async function handleToggleStatus(row, value) {
  try {
    await updateCrawlTask(row.id, {
      taskName: row.taskName,
      targetUrl: row.targetUrl,
      listSelector: row.listSelector,
      detailSelector: row.detailSelector,
      cronExpr: row.cronExpr,
      status: value
    })
    ElMessage.success(value === 1 ? '任务已启用' : '任务已停用')
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    loadTasks()
  }
}

async function handleDeleteTask(row) {
  try {
    await ElMessageBox.confirm(`确定删除抓取任务「${row.taskName}」吗？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteCrawlTask(row.id)
    ElMessage.success('任务已删除')
    loadTasks()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

async function handleRun(row) {
  runningId.value = row.id
  try {
    const data = await runCrawlTask(row.id)
    runResult.value = data || {}
    runResultVisible.value = true
    ElMessage.success('抓取执行成功')
    loadTasks()
    handleDraftSearch()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    runningId.value = null
  }
}

function openAdoptDialog(row) {
  Object.assign(adoptForm, {
    id: row.id,
    rawTitle: row.rawTitle,
    categoryId: null,
    interpret: ''
  })
  adoptDialogVisible.value = true
}

async function handleAdopt() {
  if (!adoptFormRef.value) {
    return
  }
  try {
    await adoptFormRef.value.validate()
  } catch (e) {
    return
  }
  adoptSubmitting.value = true
  try {
    await adoptPolicyDraft(adoptForm.id, {
      categoryId: adoptForm.categoryId,
      interpret: adoptForm.interpret || null
    })
    ElMessage.success('草稿已采纳，已生成政策草稿')
    adoptDialogVisible.value = false
    loadDrafts()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    adoptSubmitting.value = false
  }
}

onMounted(async () => {
  await loadCategories()
  await loadTasks()
  await loadDrafts()
})
</script>

<style scoped>
.task-card {
  margin-bottom: 16px;
}

.draft-card {
  min-height: 360px;
}

.panel-title {
  font-weight: 600;
  font-size: 1rem;
}

.draft-detail {
  padding: 8px 20px 16px;
}

.draft-detail-title {
  font-weight: 600;
  margin-bottom: 6px;
}

.draft-detail-text {
  white-space: pre-wrap;
  line-height: 1.7;
  color: var(--ec-text-light);
  max-height: 200px;
  overflow-y: auto;
}

.draft-detail-link {
  margin-top: 8px;
  font-size: 0.85rem;
}

.run-result {
  margin-top: 14px;
}

.run-log {
  white-space: pre-wrap;
  line-height: 1.7;
}
</style>
