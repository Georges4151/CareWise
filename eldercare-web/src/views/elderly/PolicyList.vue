<template>
  <div class="policy-page">
    <div class="policy-layout">
      <aside class="ec-card category-panel">
        <h3 class="panel-title">政策分类</h3>
        <el-button
          class="all-btn"
          :type="selectedCategoryId === null ? 'primary' : 'default'"
          @click="selectAll"
        >
          <el-icon><Menu /></el-icon>
          <span>全部分类</span>
        </el-button>
        <el-tree
          ref="treeRef"
          :data="categories"
          node-key="id"
          :props="treeProps"
          default-expand-all
          highlight-current
          :expand-on-click-node="false"
          @node-click="onCategoryClick"
        />
      </aside>

      <section class="policy-content">
        <div class="ec-card filter-card">
          <div class="ec-toolbar">
            <el-input
              v-model="filters.keyword"
              placeholder="输入关键词，如：高龄补贴"
              clearable
              class="search-input"
              @keyup.enter="search"
              @clear="search"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-select
              v-model="filters.province"
              placeholder="所在省份"
              clearable
              class="province-select"
              @change="search"
            >
              <el-option v-for="p in provinces" :key="p" :label="p" :value="p" />
            </el-select>
            <el-date-picker
              v-model="filters.dateRange"
              type="daterange"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="YYYY-MM-DD"
              class="date-picker"
              @change="search"
            />
            <el-button type="primary" @click="search">
              <el-icon><Search /></el-icon>
              <span>搜索</span>
            </el-button>
            <el-button @click="reset">
              <el-icon><RefreshLeft /></el-icon>
              <span>重置</span>
            </el-button>
          </div>
        </div>

        <div v-loading="loading" class="policy-list">
          <el-empty v-if="!records.length" description="暂时没有找到相关政策" />
          <div
            v-for="item in records"
            :key="item.id"
            class="policy-card ec-card"
            @click="goDetail(item.id)"
          >
            <div class="policy-title">{{ item.title }}</div>
            <div class="policy-summary">{{ item.summary || '暂无摘要，点击查看详情' }}</div>
            <div class="policy-meta">
              <span v-if="item.publishOrg">
                <el-icon><OfficeBuilding /></el-icon>
                {{ item.publishOrg }}
              </span>
              <span v-if="item.publishDate">
                <el-icon><Calendar /></el-icon>
                {{ item.publishDate }}
              </span>
              <span v-if="item.province">
                <el-icon><Location /></el-icon>
                {{ item.province }}
              </span>
              <span>
                <el-icon><View /></el-icon>
                {{ item.viewCount || 0 }} 次浏览
              </span>
            </div>
          </div>
        </div>

        <div v-if="total > 0" class="ec-pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="total"
            :page-size="pageSize"
            :current-page="page"
            @current-change="changePage"
          />
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listPolicyCategories, listPolicies } from '@/api/policy'

const router = useRouter()

const treeRef = ref(null)
const categories = ref([])
const selectedCategoryId = ref(null)
const treeProps = { label: 'name', children: 'children' }

const provinces = [
  '北京', '天津', '河北', '山西', '内蒙古', '辽宁', '吉林', '黑龙江',
  '上海', '江苏', '浙江', '安徽', '福建', '江西', '山东', '河南',
  '湖北', '湖南', '广东', '广西', '海南', '重庆', '四川', '贵州',
  '云南', '西藏', '陕西', '甘肃', '青海', '宁夏', '新疆'
]

const filters = reactive({
  keyword: '',
  province: '',
  dateRange: null
})

const records = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 6
const loading = ref(false)

onMounted(() => {
  loadCategories()
  fetchList()
})

async function loadCategories() {
  try {
    const data = await listPolicyCategories()
    categories.value = data || []
  } catch (e) {
    categories.value = []
  }
}

async function fetchList() {
  loading.value = true
  try {
    const params = {
      page: page.value,
      size: pageSize
    }
    if (selectedCategoryId.value !== null) {
      params.categoryId = selectedCategoryId.value
    }
    if (filters.keyword.trim()) {
      params.keyword = filters.keyword.trim()
    }
    if (filters.province) {
      params.province = filters.province
    }
    if (Array.isArray(filters.dateRange) && filters.dateRange.length === 2) {
      params.startDate = filters.dateRange[0]
      params.endDate = filters.dateRange[1]
    }
    const res = await listPolicies(params)
    records.value = (res && res.records) || []
    total.value = Number(res && res.total) || 0
  } catch (e) {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  fetchList()
}

function reset() {
  filters.keyword = ''
  filters.province = ''
  filters.dateRange = null
  selectedCategoryId.value = null
  if (treeRef.value) {
    treeRef.value.setCurrentKey(null)
  }
  search()
}

function selectAll() {
  selectedCategoryId.value = null
  if (treeRef.value) {
    treeRef.value.setCurrentKey(null)
  }
  search()
}

function onCategoryClick(node) {
  selectedCategoryId.value = node.id
  search()
}

function changePage(next) {
  page.value = next
  fetchList()
}

function goDetail(id) {
  router.push(`/policy/${id}`)
}
</script>

<style scoped>
.policy-layout {
  display: grid;
  grid-template-columns: 250px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.category-panel {
  position: sticky;
  top: 90px;
}

.panel-title {
  font-size: 1.08rem;
  margin-bottom: 12px;
  color: var(--ec-primary-dark);
}

.all-btn {
  width: 100%;
  justify-content: flex-start;
  margin-bottom: 10px;
}

.category-panel :deep(.el-tree-node__content) {
  min-height: 44px;
  font-size: 1rem;
  border-radius: 8px;
}

.policy-content {
  min-width: 0;
}

.filter-card {
  margin-bottom: 14px;
}

.filter-card .ec-toolbar {
  margin-bottom: 0;
}

.search-input {
  width: 280px;
  max-width: 100%;
}

.province-select {
  width: 150px;
}

.date-picker {
  width: 300px;
  max-width: 100%;
}

.policy-list {
  min-height: 260px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.policy-card {
  cursor: pointer;
  transition: transform 0.15s, box-shadow 0.15s;
}

.policy-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(47, 125, 93, 0.16);
}

.policy-title {
  font-size: 1.14rem;
  font-weight: 600;
  margin-bottom: 8px;
  color: var(--ec-text);
}

.policy-card:hover .policy-title {
  color: var(--ec-primary);
}

.policy-summary {
  color: var(--ec-text-light);
  line-height: 1.7;
  margin-bottom: 12px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.policy-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 18px;
  color: var(--ec-text-light);
  font-size: 0.9rem;
}

.policy-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

@media (max-width: 900px) {
  .policy-layout {
    grid-template-columns: 1fr;
  }

  .category-panel {
    position: static;
  }

  .search-input,
  .province-select,
  .date-picker {
    width: 100%;
  }
}
</style>
