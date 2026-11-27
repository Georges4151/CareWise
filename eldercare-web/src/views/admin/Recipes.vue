<template>
  <div>
    <h2 class="ec-page-title">菜谱管理</h2>

    <div class="ec-card">
      <div class="ec-toolbar">
        <el-input v-model="query.keyword" placeholder="菜名关键词" clearable style="width: 220px" @keydown.enter="handleSearch" />
        <el-input v-model="query.tag" placeholder="健康标签，如 高血压" clearable style="width: 180px" @keydown.enter="handleSearch" />
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
        <el-button @click="handleReset">重置</el-button>
        <div class="ec-toolbar-spacer" />
        <el-button type="primary" @click="openDialog()">
          <el-icon><Plus /></el-icon>
          新增菜谱
        </el-button>
      </div>

      <el-table v-loading="loading" :data="records" border stripe>
        <el-table-column prop="name" label="菜名" min-width="150" />
        <el-table-column label="餐次" width="90">
          <template #default="{ row }">{{ mealTypeText(row.mealType) }}</template>
        </el-table-column>
        <el-table-column label="适用标签" min-width="160">
          <template #default="{ row }">
            <template v-if="row.suitableTags">
              <el-tag
                v-for="tag in row.suitableTags.split(',')"
                :key="tag"
                size="small"
                effect="plain"
                class="tag-item"
              >
                {{ tag }}
              </el-tag>
            </template>
            <span v-else class="ec-text-light">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="taboo" label="禁忌" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ row.taboo || '-' }}</template>
        </el-table-column>
        <el-table-column prop="nutrition" label="营养说明" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.nutrition || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="170">
          <template #default="{ row }">{{ formatTime(row.updateTime || row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑菜谱' : '新增菜谱'" width="640px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="14">
            <el-form-item label="菜名" prop="name">
              <el-input v-model="form.name" maxlength="100" placeholder="请输入菜名" />
            </el-form-item>
          </el-col>
          <el-col :span="10">
            <el-form-item label="餐次" prop="mealType">
              <el-select v-model="form.mealType" placeholder="请选择" style="width: 100%">
                <el-option label="早餐" :value="1" />
                <el-option label="午餐" :value="2" />
                <el-option label="晚餐" :value="3" />
                <el-option label="加餐" :value="4" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="食材" prop="ingredients">
          <el-input v-model="form.ingredients" type="textarea" :rows="2" placeholder="主要食材及用量" />
        </el-form-item>
        <el-form-item label="禁忌" prop="taboo">
          <el-input v-model="form.taboo" type="textarea" :rows="2" placeholder="禁忌人群或食材" />
        </el-form-item>
        <el-form-item label="营养说明" prop="nutrition">
          <el-input v-model="form.nutrition" type="textarea" :rows="2" placeholder="营养特点与功效" />
        </el-form-item>
        <el-form-item label="适用标签" prop="suitableTags">
          <el-input v-model="form.suitableTags" placeholder="多个标签用逗号分隔，如 高血压,低盐" />
        </el-form-item>
        <el-form-item label="图片地址" prop="imageUrl">
          <el-input v-model="form.imageUrl" placeholder="可选，图片 URL" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" />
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
  createRecipe,
  deleteRecipe,
  listRecipesAdmin,
  updateRecipe
} from '@/api/adminKnowledge'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({
  keyword: '',
  tag: '',
  page: 1,
  size: 10
})

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  name: '',
  mealType: 2,
  ingredients: '',
  taboo: '',
  nutrition: '',
  suitableTags: '',
  imageUrl: '',
  status: 1
})

const rules = {
  name: [{ required: true, message: '请输入菜名', trigger: 'blur' }],
  mealType: [{ required: true, message: '请选择餐次', trigger: 'change' }]
}

function mealTypeText(value) {
  return { 1: '早餐', 2: '午餐', 3: '晚餐', 4: '加餐' }[value] || '-'
}

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

async function loadData() {
  loading.value = true
  try {
    const data = await listRecipesAdmin({
      page: query.page,
      size: query.size,
      keyword: query.keyword.trim() || undefined,
      tag: query.tag.trim() || undefined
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
  Object.assign(query, { keyword: '', tag: '', page: 1 })
  loadData()
}

function openDialog(row) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      name: row.name,
      mealType: row.mealType || 2,
      ingredients: row.ingredients || '',
      taboo: row.taboo || '',
      nutrition: row.nutrition || '',
      suitableTags: row.suitableTags || '',
      imageUrl: row.imageUrl || '',
      status: row.status === 0 ? 0 : 1
    })
  } else {
    resetForm()
  }
  dialogVisible.value = true
}

function resetForm() {
  Object.assign(form, {
    id: null,
    name: '',
    mealType: 2,
    ingredients: '',
    taboo: '',
    nutrition: '',
    suitableTags: '',
    imageUrl: '',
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
  const payload = {
    name: form.name,
    mealType: form.mealType,
    ingredients: form.ingredients || null,
    taboo: form.taboo || null,
    nutrition: form.nutrition || null,
    suitableTags: form.suitableTags || null,
    imageUrl: form.imageUrl || null,
    status: form.status
  }
  try {
    if (form.id) {
      await updateRecipe(form.id, payload)
      ElMessage.success('菜谱修改成功')
    } else {
      await createRecipe(payload)
      ElMessage.success('菜谱新增成功')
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
    await ElMessageBox.confirm(`确定删除菜谱「${row.name}」吗？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteRecipe(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

onMounted(loadData)
</script>

<style scoped>
.tag-item {
  margin-right: 4px;
  margin-bottom: 2px;
}
</style>
