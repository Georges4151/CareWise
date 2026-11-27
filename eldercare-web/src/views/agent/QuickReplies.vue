<template>
  <div>
    <h2 class="ec-page-title">快捷话术</h2>

    <div class="ec-card">
      <div class="ec-toolbar">
        <el-input v-model="keyword" placeholder="搜索标题或内容" clearable style="width: 240px" />
        <el-select v-model="categoryFilter" placeholder="全部分类" clearable style="width: 160px">
          <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
        </el-select>
        <el-button type="primary" @click="loadData">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
        <div class="ec-toolbar-spacer" />
        <el-button type="primary" @click="openDialog()">
          <el-icon><Plus /></el-icon>
          新增话术
        </el-button>
      </div>

      <el-table v-loading="loading" :data="pagedReplies" border stripe>
        <el-table-column prop="title" label="标题" min-width="160" />
        <el-table-column prop="content" label="内容" min-width="300" show-overflow-tooltip />
        <el-table-column prop="category" label="分类" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.category" size="small" effect="plain">{{ row.category }}</el-tag>
            <span v-else class="ec-text-light">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="useCount" label="使用次数" width="100" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="ec-pager">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="filteredReplies.length"
          layout="total, prev, pager, next"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑话术' : '新增话术'" width="560px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="请输入话术标题" />
        </el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select
            v-model="form.category"
            filterable
            allow-create
            default-first-option
            clearable
            placeholder="选择或输入分类"
            style="width: 100%"
          >
            <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="5" placeholder="请输入话术内容" />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
          <span class="form-tip">数值越小越靠前</span>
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
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createQuickReply, deleteQuickReply, listQuickReplies, updateQuickReply } from '@/api/agent'

const loading = ref(false)
const replies = ref([])
const keyword = ref('')
const categoryFilter = ref('')
const page = ref(1)
const size = ref(10)

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  title: '',
  content: '',
  category: '',
  sort: 0,
  status: 1
})

const rules = {
  title: [{ required: true, message: '请输入话术标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入话术内容', trigger: 'blur' }]
}

const categories = computed(() => {
  const values = replies.value.map((item) => item.category).filter(Boolean)
  return [...new Set(values)]
})

const filteredReplies = computed(() => {
  const text = keyword.value.trim()
  return replies.value.filter((item) => {
    const matchKeyword =
      !text || (item.title || '').includes(text) || (item.content || '').includes(text)
    const matchCategory = !categoryFilter.value || item.category === categoryFilter.value
    return matchKeyword && matchCategory
  })
})

const pagedReplies = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredReplies.value.slice(start, start + size.value)
})

watch([keyword, categoryFilter], () => {
  page.value = 1
})

async function loadData() {
  loading.value = true
  try {
    const data = await listQuickReplies()
    replies.value = data || []
    page.value = 1
  } catch (e) {
    replies.value = []
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      title: row.title,
      content: row.content,
      category: row.category || '',
      sort: row.sort || 0,
      status: row.status === 0 ? 0 : 1
    })
  } else {
    resetForm()
  }
  dialogVisible.value = true
}

function resetForm() {
  Object.assign(form, { id: null, title: '', content: '', category: '', sort: 0, status: 1 })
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
    content: form.content,
    category: form.category || null,
    sort: form.sort,
    status: form.status
  }
  try {
    if (form.id) {
      await updateQuickReply(form.id, payload)
      ElMessage.success('话术修改成功')
    } else {
      await createQuickReply(payload)
      ElMessage.success('话术新增成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除话术「${row.title}」吗？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteQuickReply(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

onMounted(loadData)
</script>

<style scoped>
.form-tip {
  margin-left: 10px;
  font-size: 0.8rem;
  color: var(--ec-text-light);
}
</style>
