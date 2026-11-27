<template>
  <div>
    <h2 class="ec-page-title">公告管理</h2>

    <div class="ec-card">
      <div class="ec-toolbar">
        <el-select v-model="query.type" placeholder="全部类型" clearable style="width: 140px">
          <el-option label="政策更新" :value="1" />
          <el-option label="客服回复" :value="2" />
          <el-option label="系统公告" :value="3" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px">
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已下线" :value="2" />
        </el-select>
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
        <el-button @click="handleReset">重置</el-button>
        <div class="ec-toolbar-spacer" />
        <el-button type="primary" @click="openDialog()">
          <el-icon><Plus /></el-icon>
          新增公告
        </el-button>
      </div>

      <el-table v-loading="loading" :data="records" border stripe>
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ typeText(row.noticeType) }}</template>
        </el-table-column>
        <el-table-column label="目标角色" width="110">
          <template #default="{ row }">{{ roleText(row.targetRole) }}</template>
        </el-table-column>
        <el-table-column label="发布时间" width="170">
          <template #default="{ row }">{{ formatTime(row.publishTime) }}</template>
        </el-table-column>
        <el-table-column label="过期时间" width="170">
          <template #default="{ row }">{{ formatTime(row.expireTime) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button v-if="row.status !== 1" link type="success" @click="handlePublish(row)">发布</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑公告' : '新增公告'" width="640px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="200" show-word-limit placeholder="请输入公告标题" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="类型" prop="noticeType">
              <el-select v-model="form.noticeType" style="width: 100%">
                <el-option label="政策更新" :value="1" />
                <el-option label="客服回复" :value="2" />
                <el-option label="系统公告" :value="3" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="目标角色" prop="targetRole">
              <el-select v-model="form.targetRole" placeholder="全部角色" clearable style="width: 100%">
                <el-option label="老人用户" value="ELDERLY" />
                <el-option label="客服" value="AGENT" />
                <el-option label="管理员" value="ADMIN" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="过期时间" prop="expireTime">
          <el-date-picker
            v-model="form.expireTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            placeholder="可选，留空表示长期有效"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="请输入公告内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createAdminNotice,
  deleteAdminNotice,
  listAdminNotices,
  publishAdminNotice,
  updateAdminNotice
} from '@/api/adminSystem'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({
  type: null,
  status: null,
  page: 1,
  size: 10
})

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  title: '',
  content: '',
  noticeType: 3,
  targetRole: '',
  expireTime: '',
  status: 0
})

const rules = {
  title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
  noticeType: [{ required: true, message: '请选择公告类型', trigger: 'change' }]
}

function typeText(value) {
  return { 1: '政策更新', 2: '客服回复', 3: '系统公告' }[value] || '-'
}

function roleText(value) {
  return { ELDERLY: '老人用户', AGENT: '客服', ADMIN: '管理员' }[value] || '全部'
}

function statusText(value) {
  return { 0: '草稿', 1: '已发布', 2: '已下线' }[value] || '-'
}

function statusTagType(value) {
  return { 0: 'info', 1: 'success', 2: 'warning' }[value] || 'info'
}

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

async function loadData() {
  loading.value = true
  try {
    const data = await listAdminNotices({
      type: query.type,
      status: query.status,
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
  Object.assign(query, { type: null, status: null, page: 1 })
  loadData()
}

function openDialog(row) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      title: row.title,
      content: row.content || '',
      noticeType: row.noticeType || 3,
      targetRole: row.targetRole || '',
      expireTime: row.expireTime || '',
      status: row.status
    })
  } else {
    resetForm()
  }
  dialogVisible.value = true
}

function resetForm() {
  Object.assign(form, {
    id: null,
    title: '',
    content: '',
    noticeType: 3,
    targetRole: '',
    expireTime: '',
    status: 0
  })
  if (formRef.value) {
    formRef.value.clearValidate()
  }
}

async function handleSubmit() {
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
    content: form.content || null,
    noticeType: form.noticeType,
    targetRole: form.targetRole || null,
    expireTime: form.expireTime || null,
    status: form.status
  }
  try {
    if (form.id) {
      await updateAdminNotice(form.id, payload)
      ElMessage.success('公告修改成功')
    } else {
      await createAdminNotice(payload)
      ElMessage.success('公告草稿已保存')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    submitting.value = false
  }
}

async function handlePublish(row) {
  try {
    await ElMessageBox.confirm(`确定发布公告「${row.title}」吗？`, '发布公告', {
      confirmButtonText: '发布',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await publishAdminNotice(row.id)
    ElMessage.success('公告已发布')
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？删除后不可恢复。`, '删除公告', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteAdminNotice(row.id)
    ElMessage.success('公告已删除')
    if (records.value.length <= 1 && query.page > 1) {
      query.page -= 1
    }
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

onMounted(loadData)
</script>
