<template>
  <div>
    <h2 class="ec-page-title">知识库</h2>

    <div class="knowledge-layout">
      <div class="ec-card category-panel">
        <div class="panel-head">
          <span class="panel-title">知识分类</span>
          <el-button link type="primary" @click="openCategoryDialog()">
            <el-icon><Plus /></el-icon>
            新增
          </el-button>
        </div>
        <div class="tree-all" :class="{ active: !selectedCategoryId }" @click="selectCategory(null)">
          全部知识
        </div>
        <el-tree
          ref="treeRef"
          :data="categoryTree"
          node-key="id"
          :props="{ label: 'name', children: 'children' }"
          default-expand-all
          highlight-current
          :expand-on-click-node="false"
          @node-click="(data) => selectCategory(data.id)"
        >
          <template #default="{ data }">
            <div class="tree-node">
              <span class="tree-label">{{ data.name }}</span>
              <span class="tree-actions">
                <el-button link type="primary" size="small" @click.stop="openCategoryDialog(null, data.id)">子类</el-button>
                <el-button link type="primary" size="small" @click.stop="openCategoryDialog(data)">编辑</el-button>
                <el-button link type="danger" size="small" @click.stop="handleDeleteCategory(data)">删除</el-button>
              </span>
            </div>
          </template>
        </el-tree>
        <el-empty v-if="categoryTree.length === 0" description="暂无分类" :image-size="60" />
      </div>

      <div class="ec-card item-panel">
        <div class="ec-toolbar">
          <el-input v-model="query.keyword" placeholder="问题 / 关键词" clearable style="width: 200px" @keydown.enter="handleSearch" />
          <el-select v-model="query.auditStatus" placeholder="审核状态" clearable style="width: 130px">
            <el-option label="待审核" :value="0" />
            <el-option label="已通过" :value="1" />
            <el-option label="已驳回" :value="2" />
          </el-select>
          <el-select v-model="query.status" placeholder="启用状态" clearable style="width: 120px">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            查询
          </el-button>
          <el-button @click="handleReset">重置</el-button>
          <div class="ec-toolbar-spacer" />
          <el-upload
            :auto-upload="false"
            :show-file-list="false"
            accept=".xlsx,.xls"
            :on-change="handleImportFile"
          >
            <el-button :loading="importing">
              <el-icon><Upload /></el-icon>
              Excel 导入
            </el-button>
          </el-upload>
          <el-button :loading="exporting" @click="handleExport">
            <el-icon><Download /></el-icon>
            导出
          </el-button>
          <el-button :loading="rebuilding" @click="handleRebuild">
            <el-icon><Refresh /></el-icon>
            重建索引
          </el-button>
          <el-button type="primary" @click="openItemDialog()">
            <el-icon><Plus /></el-icon>
            新增知识
          </el-button>
        </div>

        <el-table v-loading="loading" :data="items" border stripe>
          <el-table-column prop="question" label="标准问题" min-width="220" show-overflow-tooltip />
          <el-table-column label="分类" width="120">
            <template #default="{ row }">{{ categoryName(row.categoryId) }}</template>
          </el-table-column>
          <el-table-column prop="keywords" label="关键词" width="160" show-overflow-tooltip>
            <template #default="{ row }">{{ row.keywords || '-' }}</template>
          </el-table-column>
          <el-table-column prop="hitCount" label="命中" width="80" />
          <el-table-column label="审核状态" width="100">
            <template #default="{ row }">
              <el-tag :type="auditTagType(row.auditStatus)" size="small">{{ auditText(row.auditStatus) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="启用" width="80">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                {{ row.status === 1 ? '启用' : '禁用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="更新时间" width="170">
            <template #default="{ row }">{{ formatTime(row.updateTime || row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="170" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openItemDialog(row)">编辑</el-button>
              <el-button link type="success" @click="handleAuditPass(row)">通过</el-button>
              <el-button link type="warning" @click="handleAuditReject(row)">驳回</el-button>
              <el-button link type="danger" @click="handleDeleteItem(row)">删除</el-button>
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
            @current-change="loadItems"
            @size-change="handleSearch"
          />
        </div>
      </div>
    </div>

    <el-dialog v-model="itemDialogVisible" :title="itemForm.id ? '编辑知识' : '新增知识'" width="680px" @closed="resetItemForm">
      <el-form ref="itemFormRef" :model="itemForm" :rules="itemRules" label-width="100px">
        <el-form-item label="分类" prop="categoryId">
          <el-tree-select
            v-model="itemForm.categoryId"
            :data="categoryTree"
            node-key="id"
            :props="{ label: 'name', children: 'children' }"
            check-strictly
            placeholder="请选择分类"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="标准问题" prop="question">
          <el-input v-model="itemForm.question" maxlength="200" show-word-limit placeholder="用户常见问法" />
        </el-form-item>
        <el-form-item label="相似问法" prop="similarQuestions">
          <el-input v-model="itemForm.similarQuestions" type="textarea" :rows="3" placeholder="每行一条相似问法" />
        </el-form-item>
        <el-form-item label="标准答案" prop="answer">
          <el-input v-model="itemForm.answer" type="textarea" :rows="5" placeholder="请输入标准答案" />
        </el-form-item>
        <el-form-item label="关键词" prop="keywords">
          <el-input v-model="itemForm.keywords" placeholder="多个关键词用逗号分隔" />
        </el-form-item>
        <el-form-item label="启用状态" prop="status">
          <el-switch v-model="itemForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="itemDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="itemSubmitting" @click="handleItemSubmit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="categoryDialogVisible" :title="categoryForm.id ? '编辑分类' : '新增分类'" width="480px" @closed="resetCategoryForm">
      <el-form ref="categoryFormRef" :model="categoryForm" :rules="categoryRules" label-width="90px">
        <el-form-item label="上级分类" prop="parentId">
          <el-tree-select
            v-model="categoryForm.parentId"
            :data="categoryTree"
            node-key="id"
            :props="{ label: 'name', children: 'children' }"
            check-strictly
            placeholder="留空为顶级分类"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="categoryForm.name" maxlength="50" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="categoryForm.sort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-switch v-model="categoryForm.status" :active-value="1" :inactive-value="0" active-text="正常" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="categorySubmitting" @click="handleCategorySubmit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="importDialogVisible" title="导入结果" width="520px">
      <el-descriptions v-if="importResult" :column="1" border size="small">
        <el-descriptions-item label="总行数">{{ importResult.total || 0 }}</el-descriptions-item>
        <el-descriptions-item label="成功">{{ importResult.success || 0 }}</el-descriptions-item>
        <el-descriptions-item label="失败">{{ importResult.fail || 0 }}</el-descriptions-item>
        <el-descriptions-item label="错误说明">
          <div v-if="importResult.errors && importResult.errors.length" class="import-errors">
            <div v-for="(error, index) in importResult.errors" :key="index">{{ error }}</div>
          </div>
          <span v-else>无</span>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="importDialogVisible = false">知道了</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  auditKnowledgeItem,
  createKnowledgeCategory,
  createKnowledgeItem,
  deleteKnowledgeCategory,
  deleteKnowledgeItem,
  exportKnowledge,
  importKnowledgeExcel,
  listKnowledgeCategories,
  listKnowledgeItems,
  rebuildKnowledgeIndex,
  updateKnowledgeCategory,
  updateKnowledgeItem
} from '@/api/adminKnowledge'

const categoryTree = ref([])
const selectedCategoryId = ref(null)
const treeRef = ref(null)

const items = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({
  keyword: '',
  auditStatus: null,
  status: null,
  page: 1,
  size: 10
})

const itemDialogVisible = ref(false)
const itemSubmitting = ref(false)
const itemFormRef = ref(null)
const itemForm = reactive({
  id: null,
  categoryId: null,
  question: '',
  similarQuestions: '',
  answer: '',
  keywords: '',
  status: 1
})

const itemRules = {
  categoryId: [{ required: true, message: '请选择知识分类', trigger: 'change' }],
  question: [{ required: true, message: '请输入标准问题', trigger: 'blur' }],
  answer: [{ required: true, message: '请输入标准答案', trigger: 'blur' }]
}

const categoryDialogVisible = ref(false)
const categorySubmitting = ref(false)
const categoryFormRef = ref(null)
const categoryForm = reactive({
  id: null,
  parentId: null,
  name: '',
  sort: 0,
  status: 1
})

const categoryRules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }]
}

const importing = ref(false)
const exporting = ref(false)
const rebuilding = ref(false)
const importDialogVisible = ref(false)
const importResult = ref(null)

const flatCategories = computed(() => {
  const result = []
  const walk = (nodes, level) => {
    (nodes || []).forEach((node) => {
      result.push({ id: node.id, label: `${'　'.repeat(level)}${node.name}` })
      walk(node.children, level + 1)
    })
  }
  walk(categoryTree.value, 0)
  return result
})

function categoryName(id) {
  const match = flatCategories.value.find((item) => item.id === id)
  return match ? match.label.trim() : '-'
}

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

function auditText(status) {
  return { 0: '待审核', 1: '已通过', 2: '已驳回' }[status] || '待审核'
}

function auditTagType(status) {
  return { 0: 'warning', 1: 'success', 2: 'danger' }[status] || 'warning'
}

async function loadCategories() {
  try {
    categoryTree.value = (await listKnowledgeCategories()) || []
  } catch (e) {
    categoryTree.value = []
  }
}

async function loadItems() {
  loading.value = true
  try {
    const data = await listKnowledgeItems({
      page: query.page,
      size: query.size,
      categoryId: selectedCategoryId.value || undefined,
      keyword: query.keyword.trim() || undefined,
      auditStatus: query.auditStatus,
      status: query.status
    })
    items.value = (data && data.records) || []
    total.value = (data && data.total) || 0
  } catch (e) {
    items.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function selectCategory(id) {
  selectedCategoryId.value = id
  query.page = 1
  loadItems()
  if (treeRef.value) {
    treeRef.value.setCurrentKey(id)
  }
}

function handleSearch() {
  query.page = 1
  loadItems()
}

function handleReset() {
  Object.assign(query, { keyword: '', auditStatus: null, status: null, page: 1 })
  loadItems()
}

function openItemDialog(row) {
  if (row) {
    Object.assign(itemForm, {
      id: row.id,
      categoryId: row.categoryId,
      question: row.question,
      similarQuestions: row.similarQuestions || '',
      answer: row.answer || '',
      keywords: row.keywords || '',
      status: row.status === 0 ? 0 : 1
    })
  } else {
    resetItemForm()
    itemForm.categoryId = selectedCategoryId.value || null
  }
  itemDialogVisible.value = true
}

function resetItemForm() {
  Object.assign(itemForm, {
    id: null,
    categoryId: null,
    question: '',
    similarQuestions: '',
    answer: '',
    keywords: '',
    status: 1
  })
  if (itemFormRef.value) {
    itemFormRef.value.clearValidate()
  }
}

async function handleItemSubmit() {
  if (!itemFormRef.value) {
    return
  }
  try {
    await itemFormRef.value.validate()
  } catch (e) {
    return
  }
  itemSubmitting.value = true
  const payload = {
    categoryId: itemForm.categoryId,
    question: itemForm.question,
    similarQuestions: itemForm.similarQuestions || null,
    answer: itemForm.answer,
    keywords: itemForm.keywords || null,
    status: itemForm.status
  }
  try {
    if (itemForm.id) {
      await updateKnowledgeItem(itemForm.id, payload)
      ElMessage.success('知识条目修改成功')
    } else {
      await createKnowledgeItem(payload)
      ElMessage.success('知识条目新增成功')
    }
    itemDialogVisible.value = false
    loadItems()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    itemSubmitting.value = false
  }
}

async function handleAuditPass(row) {
  try {
    await ElMessageBox.confirm(`确定审核通过「${row.question}」吗？`, '审核通过', {
      confirmButtonText: '通过',
      cancelButtonText: '取消',
      type: 'success'
    })
  } catch (e) {
    return
  }
  try {
    await auditKnowledgeItem(row.id, { pass: true })
    ElMessage.success('审核通过')
    loadItems()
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
    await auditKnowledgeItem(row.id, { pass: false, reason })
    ElMessage.success('已驳回')
    loadItems()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

async function handleDeleteItem(row) {
  try {
    await ElMessageBox.confirm(`确定删除知识条目「${row.question}」吗？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteKnowledgeItem(row.id)
    ElMessage.success('删除成功')
    loadItems()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

function openCategoryDialog(row, parentId) {
  if (row && row.id) {
    Object.assign(categoryForm, {
      id: row.id,
      parentId: row.parentId || null,
      name: row.name,
      sort: row.sort || 0,
      status: row.status === 0 ? 0 : 1
    })
  } else {
    resetCategoryForm()
    categoryForm.parentId = parentId || null
  }
  categoryDialogVisible.value = true
}

function resetCategoryForm() {
  Object.assign(categoryForm, { id: null, parentId: null, name: '', sort: 0, status: 1 })
  if (categoryFormRef.value) {
    categoryFormRef.value.clearValidate()
  }
}

async function handleCategorySubmit() {
  if (!categoryFormRef.value) {
    return
  }
  try {
    await categoryFormRef.value.validate()
  } catch (e) {
    return
  }
  categorySubmitting.value = true
  const payload = {
    parentId: categoryForm.parentId || 0,
    name: categoryForm.name,
    sort: categoryForm.sort,
    status: categoryForm.status
  }
  try {
    if (categoryForm.id) {
      await updateKnowledgeCategory(categoryForm.id, payload)
      ElMessage.success('分类修改成功')
    } else {
      await createKnowledgeCategory(payload)
      ElMessage.success('分类新增成功')
    }
    categoryDialogVisible.value = false
    loadCategories()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    categorySubmitting.value = false
  }
}

async function handleDeleteCategory(row) {
  try {
    await ElMessageBox.confirm(`确定删除分类「${row.name}」吗？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteKnowledgeCategory(row.id)
    ElMessage.success('分类已删除')
    if (selectedCategoryId.value === row.id) {
      selectCategory(null)
    }
    loadCategories()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

async function handleImportFile(uploadFile) {
  const rawFile = uploadFile && uploadFile.raw
  if (!rawFile) {
    return
  }
  importing.value = true
  try {
    const data = await importKnowledgeExcel(rawFile)
    importResult.value = data || {}
    importDialogVisible.value = true
    loadItems()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    importing.value = false
  }
}

async function handleExport() {
  exporting.value = true
  try {
    const blob = await exportKnowledge({
      categoryId: selectedCategoryId.value || undefined,
      keyword: query.keyword.trim() || undefined
    })
    const url = window.URL.createObjectURL(new Blob([blob]))
    const link = document.createElement('a')
    link.href = url
    link.download = '知识库导出.xlsx'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    exporting.value = false
  }
}

async function handleRebuild() {
  try {
    await ElMessageBox.confirm('确定重建知识向量索引吗？重建期间检索可能受影响。', '重建索引', {
      confirmButtonText: '重建',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  rebuilding.value = true
  try {
    const data = await rebuildKnowledgeIndex()
    ElMessage.success((data && data.message) || '索引重建完成')
    loadItems()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    rebuilding.value = false
  }
}

onMounted(async () => {
  await loadCategories()
  await loadItems()
})
</script>

<style scoped>
.knowledge-layout {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}

.category-panel {
  width: 280px;
  flex-shrink: 0;
  min-height: 520px;
}

.item-panel {
  flex: 1;
  min-width: 0;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.panel-title {
  font-weight: 600;
}

.tree-all {
  padding: 6px 10px;
  margin-bottom: 6px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 0.9rem;
}

.tree-all:hover,
.tree-all.active {
  background: var(--ec-primary-light);
  color: var(--ec-primary-dark);
}

.tree-node {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding-right: 4px;
}

.tree-label {
  font-size: 0.9rem;
}

.tree-actions {
  display: none;
}

.tree-node:hover .tree-actions {
  display: inline-flex;
}

.tree-actions :deep(.el-button) {
  margin-left: 0;
  padding: 0 4px;
}

.import-errors {
  max-height: 160px;
  overflow-y: auto;
  line-height: 1.7;
}
</style>
