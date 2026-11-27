<template>
  <div>
    <h2 class="ec-page-title">未命中问题</h2>

    <div class="ec-card">
      <div class="ec-toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索未命中问题"
          clearable
          style="width: 260px"
          @keydown.enter="handleSearch"
        />
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
        <el-button @click="handleReset">重置</el-button>
        <div class="ec-toolbar-spacer" />
        <el-button @click="loadData">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </div>

      <el-table v-loading="loading" :data="records" border stripe>
        <el-table-column prop="question" label="未命中问题" min-width="300" show-overflow-tooltip />
        <el-table-column prop="askCount" label="提问次数" width="110">
          <template #default="{ row }">{{ row.askCount || 0 }}</template>
        </el-table-column>
        <el-table-column label="最近提问时间" width="180">
          <template #default="{ row }">{{ formatTime(row.lastAskTime || row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="处理状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.handleStatus === 1 ? 'success' : 'warning'" size="small">
              {{ row.handleStatus === 1 ? '已转知识' : '待处理' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.handleStatus !== 1" link type="primary" @click="openDialog(row)">转为知识</el-button>
            <span v-else class="ec-text-light">已处理</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="ec-pager">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadData"
          @size-change="handleSizeChange"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" title="转为知识条目" width="640px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="分类" prop="categoryId">
          <el-tree-select
            v-model="form.categoryId"
            :data="categoryTree"
            node-key="id"
            :props="{ label: 'name', children: 'children' }"
            check-strictly
            placeholder="请选择知识分类"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="标准问题" prop="question">
          <el-input v-model="form.question" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="标准答案" prop="answer">
          <el-input v-model="form.answer" type="textarea" :rows="6" placeholder="请输入针对该问题的标准答案" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存并转为知识</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import {
  convertUnknownToKnowledge,
  listKnowledgeCategories,
  listUnknownQuestions
} from '@/api/adminKnowledge'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')

const categoryTree = ref([])

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  categoryId: null,
  question: '',
  answer: ''
})

const rules = {
  categoryId: [{ required: true, message: '请选择知识分类', trigger: 'change' }],
  question: [{ required: true, message: '请输入标准问题', trigger: 'blur' }],
  answer: [{ required: true, message: '请输入标准答案', trigger: 'blur' }]
}

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

async function loadCategories() {
  try {
    categoryTree.value = (await listKnowledgeCategories()) || []
  } catch (e) {
    categoryTree.value = []
  }
}

async function loadData() {
  loading.value = true
  try {
    const data = await listUnknownQuestions({
      page: page.value,
      size: size.value,
      keyword: keyword.value.trim() || undefined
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
  page.value = 1
  loadData()
}

function handleReset() {
  keyword.value = ''
  page.value = 1
  loadData()
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

function openDialog(row) {
  Object.assign(form, {
    id: row.id,
    categoryId: null,
    question: row.question || '',
    answer: ''
  })
  dialogVisible.value = true
}

function resetForm() {
  Object.assign(form, { id: null, categoryId: null, question: '', answer: '' })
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
    await convertUnknownToKnowledge(form.id, {
      categoryId: form.categoryId,
      question: form.question,
      answer: form.answer
    })
    ElMessage.success('已转为知识条目')
    dialogVisible.value = false
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await loadCategories()
  await loadData()
})
</script>
