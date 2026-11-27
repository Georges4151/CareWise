<template>
  <div class="chat-detail-page">
    <div class="page-head">
      <el-button @click="router.push('/chat')">
        <el-icon><ArrowLeft /></el-icon>
        <span>返回问答</span>
      </el-button>
      <span class="page-head-title">历史会话</span>
    </div>

    <div v-loading="loading" element-loading-text="正在加载聊天记录…" class="panel-wrap">
      <ChatPanel
        v-if="ready"
        ref="panelRef"
        v-model:messages="messages"
        :session-id="sessionId"
        :has-more="hasMore"
        :loading-more="loadingMore"
        @load-more="loadMore"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listSessionMessages } from '@/api/chat'
import ChatPanel from './components/ChatPanel.vue'

const route = useRoute()
const router = useRouter()

const PAGE_SIZE = 20

const sessionId = computed(() => Number(route.params.sessionId) || null)
const messages = ref([])
const panelRef = ref(null)
const loading = ref(false)
const ready = ref(false)
const page = ref(1)
const hasMore = ref(false)
const loadingMore = ref(false)

onMounted(loadInitial)

watch(sessionId, (value) => {
  if (value) {
    loadInitial()
  }
})

async function loadInitial() {
  if (!sessionId.value) {
    ready.value = true
    return
  }
  loading.value = true
  ready.value = false
  messages.value = []
  hasMore.value = false
  try {
    const first = await listSessionMessages(sessionId.value, { page: 1, size: PAGE_SIZE })
    const total = Number(first && first.total) || 0
    const lastPage = Math.max(1, Math.ceil(total / PAGE_SIZE))
    let records = (first && first.records) || []
    if (lastPage > 1) {
      const last = await listSessionMessages(sessionId.value, { page: lastPage, size: PAGE_SIZE })
      records = (last && last.records) || []
    }
    messages.value = records.map(mapMessage)
    page.value = lastPage
    hasMore.value = lastPage > 1
  } catch (e) {
    messages.value = []
  } finally {
    loading.value = false
    ready.value = true
    await nextTick()
    if (panelRef.value) {
      panelRef.value.scrollToBottom()
    }
  }
}

async function loadMore() {
  if (loadingMore.value || page.value <= 1) {
    return
  }
  loadingMore.value = true
  try {
    const res = await listSessionMessages(sessionId.value, { page: page.value - 1, size: PAGE_SIZE })
    const older = ((res && res.records) || []).map(mapMessage)
    messages.value = [...older, ...messages.value]
    page.value -= 1
    hasMore.value = page.value > 1
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    loadingMore.value = false
  }
}

function mapMessage(item) {
  let role = 'assistant'
  if (item.senderType === 1) {
    role = 'user'
  } else if (item.senderType === 3) {
    role = 'agent'
  } else if (item.senderType === 4) {
    role = 'system'
  }
  return {
    key: `h-${item.id}`,
    messageId: item.id,
    role,
    content: item.content || '',
    knowledgeIds: parseIds(item.refKnowledgeIds),
    policyIds: parseIds(item.refPolicyIds),
    confidence: item.confidence,
    pending: false,
    interrupted: false,
    createTime: item.createTime
  }
}

function parseIds(raw) {
  if (!raw) {
    return []
  }
  return String(raw)
    .split(/[^\d]+/)
    .filter(Boolean)
    .map((v) => Number(v))
}

defineExpose({ loadInitial })
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 14px;
}

.page-head-title {
  font-size: 1.15rem;
  font-weight: 600;
  color: var(--ec-text);
}

.panel-wrap {
  min-height: 420px;
}
</style>
