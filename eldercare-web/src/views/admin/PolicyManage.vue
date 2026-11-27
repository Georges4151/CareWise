<template>
  <div>
    <h2 class="ec-page-title">政策管理</h2>

    <div class="ec-card">
      <div class="ec-toolbar">
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="query.categoryId" placeholder="全部分类" clearable filterable style="width: 180px">
          <el-option v-for="item in flatCategories" :key="item.id" :label="item.label" :value="item.id" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="标题关键词" clearable style="width: 220px" @keydown.enter="handleSearch" />
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
        <el-button @click="handleReset">重置</el-button>
        <div class="ec-toolbar-spacer" />
        <el-button type="primary" @click="openDialog()">
          <el-icon><Plus /></el-icon>
          新增政策
        </el-button>
      </div>

      <el-table v-loading="loading || formLoading" :data="records" border stripe>
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="分类" width="140">
          <template #default="{ row }">{{ categoryName(row.categoryId) }}</template>
        </el-table-column>
        <el-table-column label="地区" width="140">
          <template #default="{ row }">{{ [row.province, row.city].filter(Boolean).join(' / ') || '全国' }}</template>
        </el-table-column>
        <el-table-column prop="publishOrg" label="发布单位" width="150" show-overflow-tooltip />
        <el-table-column prop="publishDate" label="发布日期" width="120" />
        <el-table-column label="来源" width="90">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.sourceType === 2 ? '爬虫' : '人工' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="浏览量" width="90" />
        <el-table-column label="更新时间" width="170">
          <template #default="{ row }">{{ formatTime(row.updateTime || row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="[0, 1, 3].includes(row.status)" link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button v-if="row.status === 0" link type="warning" @click="openDialog(row)">提交审核</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="handleAuditPass(row)">通过</el-button>
            <el-button v-if="row.status === 1" link type="danger" @click="handleAuditReject(row)">驳回</el-button>
            <el-button v-if="row.status === 2" link type="warning" @click="handleOffline(row)">下架</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="ec-pager">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadData"
          @size-change="handleSearch"
        />
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑政策' : '新增政策'"
      width="780px"
      top="6vh"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="200" show-word-limit placeholder="请输入政策标题" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="分类" prop="categoryId">
              <el-select v-model="form.categoryId" filterable placeholder="请选择分类" style="width: 100%">
                <el-option v-for="item in flatCategories" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布单位" prop="publishOrg">
              <el-input v-model="form.publishOrg" maxlength="100" placeholder="如：市民政局" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="省份" prop="province">
              <el-input v-model="form.province" maxlength="50" placeholder="留空表示全国" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="城市" prop="city">
              <el-input v-model="form.city" maxlength="50" placeholder="留空表示全省" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="发布日期" prop="publishDate">
              <el-date-picker
                v-model="form.publishDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="生效日期" prop="effectiveDate">
          <el-date-picker
            v-model="form.effectiveDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择生效日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="摘要" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="官方原文" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="5" placeholder="请输入政策官方原文" />
        </el-form-item>
        <el-form-item label="口语化解读" prop="interpret">
          <el-input v-model="form.interpret" type="textarea" :rows="4" placeholder="用大白话解读政策" />
        </el-form-item>
        <el-form-item label="原文链接" prop="sourceUrl">
          <el-input v-model="form.sourceUrl" maxlength="500" placeholder="https://" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button :loading="submitting" @click="handleSave(0)">保存草稿</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSave(1)">保存并提交审核</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="政策详情" size="560px">
      <div v-loading="detailLoading">
        <el-alert
          v-if="detailTip"
          class="dialog-alert"
          type="info"
          :closable="false"
          show-icon
          :title="detailTip"
        />
        <el-descriptions v-if="detailData" :column="1" border size="small">
          <el-descriptions-item label="标题">{{ detailData.title || '-' }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ categoryName(detailData.categoryId) }}</el-descriptions-item>
          <el-descriptions-item label="地区">
            {{ [detailData.province, detailData.city].filter(Boolean).join(' / ') || '全国' }}
          </el-descriptions-item>
          <el-descriptions-item label="发布单位">{{ detailData.publishOrg || '-' }}</el-descriptions-item>
          <el-descriptions-item label="发布日期">{{ detailData.publishDate || '-' }}</el-descriptions-item>
          <el-descriptions-item label="生效日期">{{ detailData.effectiveDate || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ statusText(detailData.status) }}</el-descriptions-item>
          <el-descriptions-item label="浏览量">{{ detailData.viewCount || 0 }}</el-descriptions-item>
          <el-descriptions-item label="摘要">{{ detailData.summary || '-' }}</el-descriptions-item>
          <el-descriptions-item label="官方原文">
            <div class="detail-text">{{ detailData.content || '暂无原文' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="口语化解读">
            <div class="detail-text">{{ detailData.interpret || '暂无解读' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="原文链接">
            <a v-if="detailData.sourceUrl" :href="detailData.sourceUrl" target="_blank" rel="noreferrer">
              {{ detailData.sourceUrl }}
            </a>
            <span v-else>-</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  auditAdminPolicy,
  createAdminPolicy,
  getAdminPolicyDetail,
  listAdminPolicies,
  offlineAdminPolicy,
  updateAdminPolicy
} from '@/api/adminPolicy'
import { listPolicyCategories } from '@/api/policy'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const categories = ref([])

const query = reactive({
  status: null,
  categoryId: null,
  keyword: '',
  page: 1,
  size: 10
})

const statusOptions = [
  { label: '草稿', value: 0 },
  { label: '待审核', value: 1 },
  { label: '已发布', value: 2 },
  { label: '已下架', value: 3 }
]

const dialogVisible = ref(false)
const submitting = ref(false)
const formLoading = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  title: '',
  categoryId: null,
  province: '',
  city: '',
  publishOrg: '',
  publishDate: '',
  effectiveDate: '',
  summary: '',
  content: '',
  interpret: '',
  sourceUrl: ''
})

const rules = {
  title: [{ required: true, message: '请输入政策标题', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择政策分类', trigger: 'change' }]
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detailData = ref(null)
const detailTip = ref('')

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

function categoryName(id) {
  const match = flatCategories.value.find((item) => item.id === id)
  return match ? match.label.trim() : '-'
}

function statusText(status) {
  return statusOptions.find((item) => item.value === status)?.label || '-'
}

function statusTagType(status) {
  if (status === 2) {
    return 'success'
  }
  if (status === 1) {
    return 'warning'
  }
  if (status === 3) {
    return 'info'
  }
  return ''
}

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

async function loadCategories() {
  try {
    categories.value = (await listPolicyCategories()) || []
  } catch (e) {
    categories.value = []
  }
}

async function loadData() {
  loading.value = true
  try {
    const data = await listAdminPolicies({
      status: query.status,
      categoryId: query.categoryId,
      keyword: query.keyword.trim() || undefined,
      page: query.page,
      size: query.size
    })
    records.value = (data && data.records) || []
    total.value = (data && data.total) || 0
  } catch (e) {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.page = 1
  loadData()
}

function handleReset() {
  Object.assign(query, { status: null, categoryId: null, keyword: '', page: 1 })
  loadData()
}

async function openDialog(row) {
  if (formLoading.value) {
    return
  }
  if (row) {
    formLoading.value = true
    let detail = null
    try {
      detail = await getAdminPolicyDetail(row.id)
    } catch (e) {
      return
    } finally {
      formLoading.value = false
    }
    fillForm(detail || row)
  } else {
    resetForm()
  }
  dialogVisible.value = true
}

function fillForm(data) {
  if (!data) {
    return
  }
  Object.assign(form, {
    id: data.id,
    title: data.title || '',
    categoryId: data.categoryId || null,
    province: data.province || '',
    city: data.city || '',
    publishOrg: data.publishOrg || '',
    publishDate: toDateText(data.publishDate),
    effectiveDate: toDateText(data.effectiveDate),
    summary: data.summary || '',
    content: data.content || '',
    interpret: data.interpret || '',
    sourceUrl: data.sourceUrl || ''
  })
}

function toDateText(value) {
  if (!value) {
    return ''
  }
  const d = dayjs(value)
  return d.isValid() ? d.format('YYYY-MM-DD') : String(value)
}

function resetForm() {
  Object.assign(form, {
    id: null,
    title: '',
    categoryId: null,
    province: '',
    city: '',
    publishOrg: '',
    publishDate: '',
    effectiveDate: '',
    summary: '',
    content: '',
    interpret: '',
    sourceUrl: ''
  })
  if (formRef.value) {
    formRef.value.clearValidate()
  }
}

async function handleSave(status) {
  if (!formRef.value) {
    return
  }
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  const payload = {
    title: form.title,
    categoryId: form.categoryId,
    province: form.province || null,
    city: form.city || null,
    publishOrg: form.publishOrg || null,
    publishDate: form.publishDate || null,
    effectiveDate: form.effectiveDate || null,
    summary: form.summary || null,
    content: form.content || null,
    interpret: form.interpret || null,
    sourceUrl: form.sourceUrl || null,
    status
  }
  try {
    if (form.id) {
      await updateAdminPolicy(form.id, payload)
      ElMessage.success(status === 1 ? '已保存并提交审核' : '政策修改成功')
    } else {
      await createAdminPolicy(payload)
      ElMessage.success(status === 1 ? '已提交审核' : '政策草稿已保存')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    submitting.value = false
  }
}

async function handleAuditPass(row) {
  try {
    await ElMessageBox.confirm(`确定审核通过「${row.title}」吗？通过后将对外发布。`, '审核通过', {
      confirmButtonText: '通过',
      cancelButtonText: '取消',
      type: 'success'
    })
  } catch (e) {
    return
  }
  try {
    await auditAdminPolicy(row.id, { pass: true })
    ElMessage.success('审核通过')
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

async function handleAuditReject(row) {
  let reason = ''
  try {
    const result = await ElMessageBox.prompt('请输入驳回原因', '审核驳回', {
      confirmButtonText: '驳回',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputValidator: (value) => (value && value.trim() ? true : '驳回原因不能为空')
    })
    reason = result.value.trim()
  } catch (e) {
    return
  }
  try {
    await auditAdminPolicy(row.id, { pass: false, reason })
    ElMessage.success('已驳回')
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

async function handleOffline(row) {
  try {
    await ElMessageBox.confirm(`确定下架「${row.title}」吗？下架后用户将无法查看。`, '下架政策', {
      confirmButtonText: '下架',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await offlineAdminPolicy(row.id)
    ElMessage.success('政策已下架')
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

async function openDetail(row) {
  detailVisible.value = true
  detailData.value = { ...row }
  detailTip.value = ''
  detailLoading.value = true
  try {
    detailData.value = { ...row, ...(await getAdminPolicyDetail(row.id)) }
  } catch (e) {
    detailTip.value = '详情加载失败，当前仅展示列表字段'
  } finally {
    detailLoading.value = false
  }
}

onMounted(async () => {
  await loadCategories()
  await loadData()
})
</script>

<style scoped>
.dialog-alert {
  margin-bottom: 12px;
}

.detail-text {
  white-space: pre-wrap;
  line-height: 1.7;
  max-height: 260px;
  overflow-y: auto;
}
</style>
