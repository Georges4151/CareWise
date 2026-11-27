<template>
  <div v-loading="loading" element-loading-text="正在加载政策详情…" class="policy-detail-page">
    <div class="detail-head">
      <el-button @click="goBack">
        <el-icon><ArrowLeft /></el-icon>
        <span>返回列表</span>
      </el-button>
      <el-button
        v-if="detail"
        :type="favorited ? 'warning' : 'primary'"
        plain
        :loading="favoriteLoading"
        @click="toggleFavorite"
      >
        <el-icon><component :is="favorited ? 'StarFilled' : 'Star'" /></el-icon>
        <span>{{ favorited ? '已收藏' : '收藏政策' }}</span>
      </el-button>
    </div>

    <template v-if="detail">
      <div class="ec-card detail-card">
        <h1 class="detail-title">{{ detail.title }}</h1>
        <div class="detail-meta">
          <span v-if="detail.categoryName">
            <el-icon><CollectionTag /></el-icon>
            {{ detail.categoryName }}
          </span>
          <span v-if="detail.publishOrg">
            <el-icon><OfficeBuilding /></el-icon>
            {{ detail.publishOrg }}
          </span>
          <span v-if="detail.publishDate">
            <el-icon><Calendar /></el-icon>
            发布日期：{{ detail.publishDate }}
          </span>
          <span v-if="detail.effectiveDate">
            <el-icon><Timer /></el-icon>
            生效日期：{{ detail.effectiveDate }}
          </span>
          <span v-if="detail.province">
            <el-icon><Location /></el-icon>
            {{ detail.province }}{{ detail.city || '' }}
          </span>
          <span>
            <el-icon><View /></el-icon>
            {{ detail.viewCount || 0 }} 次浏览
          </span>
        </div>

        <el-alert
          v-if="detail.summary"
          :title="detail.summary"
          type="success"
          :closable="false"
          show-icon
          class="summary-alert"
        />

        <el-tabs v-model="activeTab" class="detail-tabs">
          <el-tab-pane label="通俗解读" name="interpret">
            <div v-if="detail.interpret" class="rich-text">{{ detail.interpret }}</div>
            <el-empty
              v-else
              description="这份政策还没有白话解读，您可以看看官方原文"
              :image-size="70"
            />
          </el-tab-pane>
          <el-tab-pane label="官方原文" name="content">
            <div v-if="detail.content" class="rich-text">{{ detail.content }}</div>
            <el-empty v-else description="暂无官方原文" :image-size="70" />
          </el-tab-pane>
        </el-tabs>

        <div v-if="detail.sourceUrl" class="source-link">
          官方链接：
          <el-link type="primary" :href="detail.sourceUrl" target="_blank" rel="noopener">
            点击查看原文
          </el-link>
        </div>
      </div>

      <div class="ec-card ask-card">
        <div class="ask-text">
          <h3>还有疑问？</h3>
          <p class="ec-text-light">直接问智能助手，帮您用大白话讲清楚。</p>
        </div>
        <el-button type="primary" size="large" @click="askAssistant">
          <el-icon><ChatDotRound /></el-icon>
          <span>问问智能助手</span>
        </el-button>
      </div>
    </template>

    <el-empty v-else-if="!loading" description="没有找到这份政策" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getPolicyDetail,
  favoritePolicy,
  unfavoritePolicy,
  listFavoritePolicies
} from '@/api/policy'

const route = useRoute()
const router = useRouter()

const policyId = computed(() => Number(route.params.id) || null)
const detail = ref(null)
const loading = ref(false)
const favorited = ref(false)
const favoriteLoading = ref(false)
const activeTab = ref('interpret')

onMounted(loadAll)

watch(policyId, (value) => {
  if (value) {
    loadAll()
  }
})

async function loadAll() {
  if (!policyId.value) {
    return
  }
  loading.value = true
  detail.value = null
  try {
    const data = await getPolicyDetail(policyId.value)
    detail.value = data || null
    activeTab.value = 'interpret'
    loadFavoriteState()
  } catch (e) {
    detail.value = null
  } finally {
    loading.value = false
  }
}

async function loadFavoriteState() {
  try {
    const res = await listFavoritePolicies({ page: 1, size: 100 })
    const records = (res && res.records) || []
    favorited.value = records.some((item) => Number(item.policyId) === policyId.value)
  } catch (e) {
    favorited.value = false
  }
}

async function toggleFavorite() {
  if (!detail.value) {
    return
  }
  favoriteLoading.value = true
  try {
    if (favorited.value) {
      await unfavoritePolicy(policyId.value)
      favorited.value = false
      ElMessage.success('已取消收藏')
    } else {
      await favoritePolicy(policyId.value)
      favorited.value = true
      ElMessage.success('收藏成功，可在“我的”里查看')
    }
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    favoriteLoading.value = false
  }
}

function askAssistant() {
  const title = detail.value && detail.value.title ? detail.value.title : '这个政策'
  router.push({ path: '/chat', query: { question: `我想了解一下《${title}》这个政策` } })
}

function goBack() {
  router.push('/policy')
}
</script>

<style scoped>
.policy-detail-page {
  min-height: 300px;
}

.detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.detail-card {
  margin-bottom: 16px;
}

.detail-title {
  font-size: 1.5rem;
  line-height: 1.5;
  font-weight: 700;
  color: var(--ec-text);
  margin-bottom: 14px;
}

.detail-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 18px;
  color: var(--ec-text-light);
  font-size: 0.92rem;
  padding-bottom: 14px;
  border-bottom: 1px dashed var(--ec-border);
}

.detail-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.summary-alert {
  margin: 16px 0 6px;
  line-height: 1.7;
}

.detail-tabs {
  margin-top: 8px;
}

.detail-tabs :deep(.el-tabs__item) {
  font-size: 1.05rem;
  min-height: 48px;
}

.rich-text {
  font-size: 1.04rem;
  line-height: 1.9;
  color: var(--ec-text);
  white-space: pre-wrap;
  word-break: break-word;
  padding: 8px 2px;
}

.source-link {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed var(--ec-border);
  color: var(--ec-text-light);
}

.ask-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  background: var(--ec-primary-soft);
}

.ask-text h3 {
  font-size: 1.12rem;
  margin-bottom: 6px;
  color: var(--ec-primary-dark);
}

@media (max-width: 600px) {
  .detail-title {
    font-size: 1.25rem;
  }

  .ask-card {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
