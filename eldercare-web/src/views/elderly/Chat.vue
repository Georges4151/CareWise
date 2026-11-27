<template>
  <div class="chat-page">
    <div
      v-if="!sessionId"
      v-loading="preparing"
      element-loading-text="正在为您准备对话…"
      class="ec-card preparing"
    >
      <div v-if="!preparing" class="preparing-box">
        <el-empty description="对话还没准备好">
          <el-button type="primary" @click="bootstrap">重新连接</el-button>
        </el-empty>
      </div>
      <div v-else class="preparing-text">正在为您准备对话，请稍等…</div>
    </div>

    <ChatPanel
      v-else
      ref="panelRef"
      v-model:messages="messages"
      :session-id="sessionId"
    />
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createSession } from '@/api/chat'
import ChatPanel from './components/ChatPanel.vue'

const route = useRoute()
const router = useRouter()

const sessionId = ref(null)
const messages = ref([])
const panelRef = ref(null)
const preparing = ref(true)
const initialQuestion = ref(
  typeof route.query.question === 'string' ? route.query.question.trim() : ''
)

onMounted(bootstrap)

watch(
  () => route.query.question,
  (next, prev) => {
    if (typeof next === 'string' && next.trim() && next !== prev) {
      if (sessionId.value) {
        panelRef.value && panelRef.value.sendQuestion(next.trim())
        clearQuestionQuery()
      } else {
        initialQuestion.value = next.trim()
      }
    }
  }
)

watch(
  () => route.query.t,
  (next, prev) => {
    if (next && next !== prev) {
      restart()
    }
  }
)

async function bootstrap() {
  preparing.value = true
  try {
    const data = await createSession({ source: '首页问答' })
    sessionId.value = (data && data.sessionId) || null
  } catch (e) {
    sessionId.value = null
  } finally {
    preparing.value = false
  }

  await nextTick()
  if (sessionId.value && initialQuestion.value) {
    if (panelRef.value) {
      panelRef.value.sendQuestion(initialQuestion.value)
    }
    initialQuestion.value = ''
    clearQuestionQuery()
  }
}

async function restart() {
  if (panelRef.value) {
    panelRef.value.abort()
  }
  messages.value = []
  sessionId.value = null
  await bootstrap()
}

function clearQuestionQuery() {
  if (!route.query || !route.query.question) {
    return
  }
  const query = {}
  if (route.query.t) {
    query.t = route.query.t
  }
  router.replace({ path: '/chat', query })
}
</script>

<style scoped>
.chat-page {
  width: 100%;
}

.preparing {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 420px;
}

.preparing-text {
  color: var(--ec-text-light);
  font-size: 1.05rem;
}

.preparing-box {
  width: 100%;
}
</style>
