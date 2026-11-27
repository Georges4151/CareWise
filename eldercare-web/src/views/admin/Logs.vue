<template>
  <div>
    <h2 class="ec-page-title">操作日志</h2>

    <div class="ec-card">
      <div class="ec-toolbar">
        <el-input
          v-model="query.username"
          placeholder="操作人账号"
          clearable
          style="width: 180px"
          @keyup.enter="handleSearch"
        />
        <el-input
          v-model="query.module"
          placeholder="模块"
          clearable
          style="width: 160px"
          @keyup.enter="handleSearch"
        />
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 260px"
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
        <el-table-column label="操作时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column prop="username" label="操作人" width="140">
          <template #default="{ row }">{{ row.username || '-' }}</template>
        </el-table-column>
        <el-table-column prop="roleCode" label="角色" width="110">
          <template #default="{ row }">{{ roleText(row.roleCode) }}</template>
        </el-table-column>
        <el-table-column prop="module" label="模块" width="140">
          <template #default="{ row }">{{ row.module || '-' }}</template>
        </el-table-column>
        <el-table-column prop="action" label="操作" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.action || '-' }}</template>
        </el-table-column>
        <el-table-column prop="requestUri" label="请求地址" min-width="240" show-overflow-tooltip>
          <template #default="{ row }">{{ row.requestUri || '-' }}</template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130">
          <template #default="{ row }">{{ row.ip || '-' }}</template>
        </el-table-column>
        <el-table-column label="耗时" width="100">
          <template #default="{ row }">{{ row.costMs != null ? `${row.costMs} ms` : '-' }}</template>
        </el-table-column>
        <el-table-column label="结果码" width="100">
          <template #default="{ row }">
            <el-tag :type="row.resultCode === 0 ? 'success' : 'danger'" size="small">
              {{ row.resultCode != null ? row.resultCode : '-' }}
            </el-tag>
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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { listOperationLogs } from '@/api/adminSystem'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const dateRange = ref([])
const query = reactive({
  username: '',
  module: '',
  page: 1,
  size: 10
})

function roleText(value) {
  return { ELDERLY: '老人用户', AGENT: '客服', ADMIN: '管理员' }[value] || '-'
}

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

async function loadData() {
  loading.value = true
  try {
    const [startDate, endDate] = dateRange.value || []
    const data = await listOperationLogs({
      username: query.username || undefined,
      module: query.module || undefined,
      startDate: startDate || undefined,
      endDate: endDate || undefined,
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
  Object.assign(query, { username: '', module: '', page: 1 })
  dateRange.value = []
  loadData()
}

onMounted(loadData)
</script>
