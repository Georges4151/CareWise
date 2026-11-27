<template>
  <div>
    <h2 class="ec-page-title">账号管理</h2>

    <div class="ec-card">
      <div class="ec-toolbar">
        <el-select v-model="query.roleCode" placeholder="全部角色" clearable style="width: 140px">
          <el-option label="老人用户" value="ELDERLY" />
          <el-option label="客服" value="AGENT" />
          <el-option label="管理员" value="ADMIN" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="账号 / 姓名 / 手机号" clearable style="width: 220px" @keydown.enter="handleSearch" />
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 120px">
          <el-option label="正常" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
        <el-button @click="handleReset">重置</el-button>
        <div class="ec-toolbar-spacer" />
        <el-button type="primary" @click="openDialog()">
          <el-icon><Plus /></el-icon>
          新增账号
        </el-button>
      </div>

      <el-table v-loading="loading" :data="records" border stripe>
        <el-table-column prop="username" label="账号" min-width="140" />
        <el-table-column prop="realName" label="姓名" min-width="110">
          <template #default="{ row }">{{ row.realName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="140">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ roleText(row.roleCode) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最后登录" width="170">
          <template #default="{ row }">{{ formatTime(row.lastLoginTime) }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link :type="row.status === 1 ? 'danger' : 'success'" @click="handleToggleStatus(row)">
              {{ row.status === 1 ? '停用' : '启用' }}
            </el-button>
            <el-button link type="warning" @click="handleResetPassword(row)">重置密码</el-button>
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

    <el-dialog v-model="dialogVisible" title="新增账号" width="560px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="角色" prop="roleCode">
          <el-radio-group v-model="form.roleCode">
            <el-radio-button value="AGENT">客服</el-radio-button>
            <el-radio-button value="ADMIN">管理员</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="账号" prop="username">
          <el-input v-model="form.username" maxlength="50" placeholder="4-50 位登录名" />
        </el-form-item>
        <el-form-item label="初始密码" prop="password">
          <el-input v-model="form.password" type="password" show-password maxlength="32" placeholder="6-32 位密码" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" maxlength="50" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="正常" inactive-text="停用" />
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
  createAdminUser,
  listAdminUsers,
  resetAdminUserPassword,
  updateAdminUserStatus
} from '@/api/adminSystem'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({
  roleCode: null,
  keyword: '',
  status: null,
  page: 1,
  size: 10
})

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const form = reactive({
  roleCode: 'AGENT',
  username: '',
  password: '',
  realName: '',
  phone: '',
  status: 1
})

const rules = {
  roleCode: [{ required: true, message: '请选择角色', trigger: 'change' }],
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { min: 4, max: 50, message: '账号长度需在 4-50 之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需在 6-32 之间', trigger: 'blur' }
  ],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

function roleText(value) {
  return { ELDERLY: '老人用户', AGENT: '客服', ADMIN: '管理员' }[value] || value || '-'
}

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

async function loadData() {
  loading.value = true
  try {
    const data = await listAdminUsers({
      roleCode: query.roleCode,
      keyword: query.keyword.trim() || undefined,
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
  Object.assign(query, { roleCode: null, keyword: '', status: null, page: 1 })
  loadData()
}

function openDialog() {
  resetForm()
  dialogVisible.value = true
}

function resetForm() {
  Object.assign(form, {
    roleCode: 'AGENT',
    username: '',
    password: '',
    realName: '',
    phone: '',
    status: 1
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
  try {
    await createAdminUser({
      roleCode: form.roleCode,
      username: form.username,
      password: form.password,
      realName: form.realName || null,
      phone: form.phone || null,
      status: form.status
    })
    ElMessage.success('账号创建成功')
    dialogVisible.value = false
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    submitting.value = false
  }
}

async function handleToggleStatus(row) {
  const nextStatus = row.status === 1 ? 0 : 1
  const action = nextStatus === 1 ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(`确定${action}账号「${row.username}」吗？`, `${action}账号`, {
      confirmButtonText: action,
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await updateAdminUserStatus(row.id, nextStatus)
    ElMessage.success(`账号已${action}`)
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

async function handleResetPassword(row) {
  try {
    await ElMessageBox.confirm(`确定重置账号「${row.username}」的密码吗？`, '重置密码', {
      confirmButtonText: '重置',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    const data = await resetAdminUserPassword(row.id, '')
    ElMessageBox.alert(
      `账号：${(data && data.username) || row.username}\n新密码：${(data && data.password) || '默认密码'}`,
      '密码重置成功',
      { confirmButtonText: '知道了' }
    )
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

onMounted(loadData)
</script>
