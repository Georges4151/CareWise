<template>
  <div>
    <h2 class="ec-page-title">数据看板</h2>

    <div v-loading="loading">
      <div class="metric-grid">
        <div v-for="card in metricCards" :key="card.key" class="metric-card">
          <div class="metric-label">{{ card.label }}</div>
          <div class="metric-value" :style="{ color: card.color }">{{ card.value }}</div>
          <div class="metric-extra">{{ card.extra }}</div>
        </div>
      </div>

      <div class="extra-grid">
        <div class="extra-item">
          <span class="extra-label">用户总数</span>
          <span class="extra-value">{{ num(overview.userTotal) }}</span>
        </div>
        <div class="extra-item">
          <span class="extra-label">老人用户</span>
          <span class="extra-value">{{ num(overview.elderlyTotal) }}</span>
        </div>
        <div class="extra-item">
          <span class="extra-label">客服人数</span>
          <span class="extra-value">{{ num(overview.agentTotal) }}</span>
        </div>
        <div class="extra-item">
          <span class="extra-label">政策总数</span>
          <span class="extra-value">{{ num(overview.policyTotal) }}</span>
        </div>
        <div class="extra-item">
          <span class="extra-label">知识条目</span>
          <span class="extra-value">{{ num(overview.knowledgeTotal) }}</span>
        </div>
        <div class="extra-item">
          <span class="extra-label">排队 / 服务中</span>
          <span class="extra-value">{{ num(overview.waitingCount) }} / {{ num(overview.servingCount) }}</span>
        </div>
      </div>

      <div class="panel-grid">
        <div class="ec-card chart-card">
          <div class="panel-head">
            <span class="panel-title">问答量趋势</span>
            <el-button link type="primary" :loading="loading" @click="loadData">
              <el-icon><Refresh /></el-icon>
              刷新
            </el-button>
          </div>
          <div ref="chartRef" class="chart-box" />
          <el-empty v-if="!loading && trend.length === 0" description="暂无趋势数据" :image-size="70" />
        </div>

        <div class="rank-column">
          <div class="ec-card rank-card">
            <div class="panel-head">
              <span class="panel-title">热门问题 Top10</span>
            </div>
            <div v-if="hotQuestions.length" class="rank-list">
              <div v-for="(item, index) in hotQuestions" :key="`${item.question}-${index}`" class="rank-item">
                <span class="rank-index" :class="{ top: index < 3 }">{{ index + 1 }}</span>
                <span class="rank-text" :title="item.question">{{ item.question }}</span>
                <span class="rank-count">{{ num(item.hitCount) }}</span>
              </div>
            </div>
            <el-empty v-else description="暂无数据" :image-size="60" />
          </div>

          <div class="ec-card rank-card">
            <div class="panel-head">
              <span class="panel-title">热门政策 Top10</span>
            </div>
            <div v-if="hotPolicies.length" class="rank-list">
              <div v-for="(item, index) in hotPolicies" :key="item.id" class="rank-item">
                <span class="rank-index" :class="{ top: index < 3 }">{{ index + 1 }}</span>
                <span class="rank-text" :title="item.title">{{ item.title }}</span>
                <span class="rank-count">{{ num(item.viewCount) }}</span>
              </div>
            </div>
            <el-empty v-else description="暂无数据" :image-size="60" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { getHotPolicies, getHotQuestions, getStatsOverview, getStatsTrend } from '@/api/adminSystem'

const loading = ref(false)
const overview = ref({})
const trend = ref([])
const hotQuestions = ref([])
const hotPolicies = ref([])

const chartRef = ref(null)
let chartInstance = null

function num(value) {
  return value === null || value === undefined ? 0 : Number(value)
}

function ratio(value) {
  if (value === null || value === undefined) {
    return '0%'
  }
  return `${Number(value).toFixed(1)}%`
}

function rating(value) {
  if (value === null || value === undefined) {
    return '0.0'
  }
  return Number(value).toFixed(1)
}

const metricCards = computed(() => [
  { key: 'qa', label: '今日问答量', value: num(overview.value.todayQa), extra: '含 AI 与人工会话', color: '#2f7d5d' },
  { key: 'ai', label: '今日 AI 回答', value: num(overview.value.todayAi), extra: '智能问答自动回复', color: '#3f8f6f' },
  { key: 'human', label: '今日人工接待', value: num(overview.value.todayHuman), extra: '客服人工回复', color: '#256349' },
  { key: 'transfer', label: '今日转人工', value: num(overview.value.todayTransfer), extra: 'AI 转人工次数', color: '#d68910' },
  { key: 'hit', label: '今日命中率', value: ratio(overview.value.hitRate), extra: '知识库命中占比', color: '#2f7d5d' },
  { key: 'rating', label: '今日平均评分', value: rating(overview.value.avgRating), extra: '满分 5 分', color: '#c0392b' }
])

async function loadData() {
  loading.value = true
  try {
    const results = await Promise.allSettled([
      getStatsOverview(),
      getStatsTrend({ type: 'day' }),
      getHotQuestions(10),
      getHotPolicies(10)
    ])
    if (results[0].status === 'fulfilled') {
      overview.value = results[0].value || {}
    }
    if (results[1].status === 'fulfilled') {
      trend.value = results[1].value || []
    }
    if (results[2].status === 'fulfilled') {
      hotQuestions.value = results[2].value || []
    }
    if (results[3].status === 'fulfilled') {
      hotPolicies.value = results[3].value || []
    }
  } finally {
    loading.value = false
  }
  await nextTick()
  renderChart()
}

function renderChart() {
  if (!chartRef.value) {
    return
  }
  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
  }
  chartInstance.setOption(
    {
      tooltip: { trigger: 'axis' },
      legend: { data: ['问答量', 'AI 回答', '人工接待'], top: 0 },
      grid: { left: 40, right: 20, top: 40, bottom: 30 },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: trend.value.map((item) => item.date)
      },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        {
          name: '问答量',
          type: 'line',
          smooth: true,
          data: trend.value.map((item) => num(item.qaCount)),
          itemStyle: { color: '#2f7d5d' },
          areaStyle: { opacity: 0.12 }
        },
        {
          name: 'AI 回答',
          type: 'line',
          smooth: true,
          data: trend.value.map((item) => num(item.aiCount)),
          itemStyle: { color: '#5b9d82' }
        },
        {
          name: '人工接待',
          type: 'line',
          smooth: true,
          data: trend.value.map((item) => num(item.humanCount)),
          itemStyle: { color: '#d68910' }
        }
      ]
    },
    true
  )
}

function handleResize() {
  if (chartInstance) {
    chartInstance.resize()
  }
}

onMounted(async () => {
  await loadData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }
})
</script>

<style scoped>
.metric-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}

.metric-card {
  background: #ffffff;
  border: 1px solid var(--ec-border);
  border-radius: var(--ec-radius);
  box-shadow: var(--ec-shadow);
  padding: 16px;
}

.metric-label {
  font-size: 0.85rem;
  color: var(--ec-text-light);
}

.metric-value {
  margin: 8px 0 4px;
  font-size: 1.8rem;
  font-weight: 700;
  line-height: 1.2;
}

.metric-extra {
  font-size: 0.75rem;
  color: var(--ec-text-light);
}

.extra-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}

.extra-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  background: var(--ec-primary-soft);
  border-radius: var(--ec-radius);
}

.extra-label {
  font-size: 0.85rem;
  color: var(--ec-text-light);
}

.extra-value {
  font-size: 1.05rem;
  font-weight: 600;
  color: var(--ec-primary-dark);
}

.panel-grid {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(280px, 1fr);
  gap: 12px;
}

.chart-card {
  min-height: 420px;
  display: flex;
  flex-direction: column;
}

.chart-box {
  flex: 1;
  width: 100%;
  min-height: 340px;
}

.rank-column {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rank-card {
  flex: 1;
  min-height: 0;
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

.rank-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.rank-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 0.88rem;
}

.rank-index {
  width: 20px;
  height: 20px;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: var(--ec-bg);
  color: var(--ec-text-light);
  font-size: 0.72rem;
}

.rank-index.top {
  background: var(--ec-primary);
  color: #ffffff;
}

.rank-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-count {
  color: var(--ec-text-light);
  font-size: 0.8rem;
}

@media (max-width: 1280px) {
  .metric-grid,
  .extra-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
</style>
