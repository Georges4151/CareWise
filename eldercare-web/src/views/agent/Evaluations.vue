<template>
  <div>
    <h2 class="ec-page-title">我的评价</h2>

    <div class="ec-card">
      <div class="ec-toolbar">
        <span class="ec-text-light">评分筛选</span>
        <el-select v-model="scoreFilter" placeholder="全部评分" clearable style="width: 140px">
          <el-option v-for="score in [5, 4, 3, 2, 1]" :key="score" :label="`${score} 分`" :value="score" />
        </el-select>
        <el-button type="primary" @click="handleRefresh">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
        <div class="ec-toolbar-spacer" />
        <span class="ec-text-light">共 {{ total }} 条评价</span>
      </div>

      <el-table v-loading="loading" :data="filteredRecords" border stripe>
        <el-table-column prop="sessionNo" label="会话号" min-width="160">
          <template #default="{ row }">{{ row.sessionNo || row.sessionId || '-' }}</template>
        </el-table-column>
        <el-table-column prop="userName" label="用户名" min-width="120">
          <template #default="{ row }">{{ row.userName || '-' }}</template>
        </el-table-column>
        <el-table-column label="评分" width="200">
          <template #default="{ row }">
            <el-rate :model-value="row.score || 0" disabled show-score score-template="{value} 分" />
          </template>
        </el-table-column>
        <el-table-column prop="comment" label="评价内容" min-width="240" show-overflow-tooltip>
          <template #default="{ row }">{{ row.comment || '用户未填写评价内容' }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="评价时间" width="180">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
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
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { listAgentEvaluations } from '@/api/agent'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const scoreFilter = ref(null)

const filteredRecords = computed(() => {
  if (!scoreFilter.value) {
    return records.value
  }
  return records.value.filter((item) => item.score === scoreFilter.value)
})

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

async function loadData() {
  loading.value = true
  try {
    const data = await listAgentEvaluations({ page: page.value, size: size.value })
    records.value = (data && data.records) || []
    total.value = (data && data.total) || 0
  } catch (e) {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

function handleRefresh() {
  page.value = 1
  loadData()
}

onMounted(loadData)
</script>
