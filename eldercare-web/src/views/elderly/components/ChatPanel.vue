<template>
  <div class="chat-panel">
    <div class="panel-head">
      <div class="panel-title">
        <el-icon :size="22"><ChatDotRound /></el-icon>
        <span>养老小助手</span>
        <el-tag v-if="isHuman" :type="humanTagType" effect="plain" size="large">{{ humanTagText }}</el-tag>
      </div>
      <div class="panel-actions">
        <el-button @click="openSessions">
          <el-icon><Clock /></el-icon>
          <span>会话记录</span>
        </el-button>
        <el-button type="primary" plain @click="startNewSession">
          <el-icon><Plus /></el-icon>
          <span>新对话</span>
        </el-button>
      </div>
    </div>

    <div v-if="isHuman" class="human-bar">
      <el-icon><Service /></el-icon>
      <span class="human-tip">{{ humanTip }}</span>
      <el-button v-if="humanEnded" type="primary" size="small" @click="openEvaluate">去评价</el-button>
    </div>

    <div ref="listRef" class="message-list">
      <div v-if="hasMore" class="load-more">
        <el-button :loading="loadingMore" @click="emit('load-more')">查看更多之前的消息</el-button>
      </div>

      <template v-if="localMessages.length">
        <div v-for="m in localMessages" :key="m.key" class="msg-row" :class="'role-' + m.role">
          <div class="avatar">
            <el-icon v-if="m.role === 'user'"><UserFilled /></el-icon>
            <el-icon v-else-if="m.role === 'agent'"><Service /></el-icon>
            <el-icon v-else-if="m.role === 'system'"><Bell /></el-icon>
            <el-icon v-else><MagicStick /></el-icon>
          </div>
          <div class="msg-body">
            <div class="bubble">
              <span v-if="m.pending && !m.content" class="thinking">正在思考，请稍等…</span>
              <div v-else class="bubble-text">{{ m.content }}</div>
              <el-tag v-if="m.interrupted" type="info" size="small" class="interrupted-tag">回答中断</el-tag>
            </div>
            <div
              v-if="m.role === 'assistant' && (m.knowledgeIds.length || m.policyIds.length)"
              class="refs"
            >
              <span class="refs-label">参考：</span>
              <el-tag
                v-for="id in m.knowledgeIds"
                :key="'k-' + m.key + '-' + id"
                type="info"
                effect="plain"
                size="large"
              >
                知识 #{{ id }}
              </el-tag>
              <el-tag
                v-for="id in m.policyIds"
                :key="'p-' + m.key + '-' + id"
                type="success"
                effect="plain"
                size="large"
                class="ref-policy"
                @click="goPolicy(id)"
              >
                政策 #{{ id }}
              </el-tag>
            </div>
            <div v-if="showFeedback(m)" class="feedback-row">
              <template v-if="m.feedbackRating">
                <el-button link size="small" disabled class="feedback-btn">已反馈</el-button>
              </template>
              <template v-else>
                <el-button link size="small" class="feedback-btn" @click="submitFeedback(m, 1)">
                  有用
                </el-button>
                <el-button link size="small" class="feedback-btn" @click="openNegativeFeedback(m)">
                  没用
                </el-button>
              </template>
            </div>
          </div>
        </div>
      </template>
      <el-empty v-else description="您想问什么？直接打出来就行" :image-size="80" />
    </div>

    <div v-if="needTransfer && !isHuman" class="transfer-tip">
      <el-icon><WarningFilled /></el-icon>
      <span>没有找到满意的答案？可以请人工客服帮您。</span>
      <el-button type="warning" @click="openTransfer">转人工客服</el-button>
    </div>

    <div v-if="similarQuestions.length && !isHuman" class="similar-box">
      <span class="similar-label">您是不是想问：</span>
      <el-button
        v-for="q in similarQuestions"
        :key="q"
        plain
        class="similar-btn"
        @click="sendQuestion(q)"
      >
        {{ q }}
      </el-button>
    </div>

    <div class="panel-toolbar">
      <el-button v-if="!isHuman" :disabled="sending" @click="askForAlternative">
        <el-icon><Refresh /></el-icon>
        <span>换个问法</span>
      </el-button>
      <el-button v-if="!isHuman" :disabled="sending || !lastQuestion" @click="favoriteQuestion">
        <el-icon><Star /></el-icon>
        <span>收藏问题</span>
      </el-button>
      <el-button v-if="!isHuman" type="warning" plain @click="openTransfer">
        <el-icon><Service /></el-icon>
        <span>转人工</span>
      </el-button>
      <el-button type="primary" plain :disabled="!sessionId || sending" @click="openEvaluate">
        <el-icon><EditPen /></el-icon>
        <span>{{ humanEnded ? '评价这次服务' : '结束并评价' }}</span>
      </el-button>
    </div>

    <div class="panel-input">
      <el-input
        v-model="inputText"
        type="textarea"
        :rows="2"
        resize="none"
        maxlength="300"
        show-word-limit
        :disabled="inputDisabled"
        :placeholder="inputPlaceholder"
        @keydown.enter.exact.prevent="sendCurrent"
      />
      <el-button
        type="primary"
        class="send-btn"
        :loading="sending"
        :disabled="sending || inputDisabled"
        @click="sendCurrent"
      >
        {{ sending ? '回答中…' : '发 送' }}
      </el-button>
    </div>
    <p class="input-tip">
      {{ isHuman ? '提示：请勿发送银行卡、身份证等敏感信息。' : '提示：回答仅供参考，具体以当地最新政策为准。' }}
    </p>

    <el-drawer v-model="sessionDrawer" title="我的会话记录" :size="drawerSize">
      <div v-loading="sessionLoading" class="session-list">
        <el-empty v-if="!sessions.length" description="还没有咨询记录" :image-size="80" />
        <div
          v-for="s in sessions"
          :key="s.id"
          class="session-item"
          :class="{ active: Number(s.id) === Number(sessionId) }"
          @click="switchSession(s)"
        >
          <div class="session-top">
            <span class="session-no">{{ s.sessionNo }}</span>
            <el-tag :type="statusType(s.status)" effect="plain" size="small">{{ statusText(s.status) }}</el-tag>
          </div>
          <div class="session-last">{{ s.lastMessage || '（暂无消息）' }}</div>
          <div class="session-time">{{ formatTime(s.lastMessageTime || s.createTime) }}</div>
        </div>
        <div v-if="sessionTotal > sessionSize" class="session-pager">
          <el-pagination
            size="small"
            layout="prev, pager, next"
            :total="sessionTotal"
            :page-size="sessionSize"
            :current-page="sessionPage"
            @current-change="loadSessionPage"
          />
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="transferVisible" title="转人工客服" :width="dialogWidth">
      <p class="dialog-tip">请选择转人工的原因，方便客服更快帮到您。</p>
      <el-radio-group v-model="transferForm.reasonType" class="reason-group">
        <el-radio v-for="r in transferReasons" :key="r" :value="r" border>{{ r }}</el-radio>
      </el-radio-group>
      <el-input
        v-model="transferForm.reasonText"
        type="textarea"
        :rows="3"
        maxlength="200"
        show-word-limit
        placeholder="可以补充说明一下您的问题（选填）"
        class="dialog-textarea"
      />
      <template #footer>
        <el-button @click="transferVisible = false">取消</el-button>
        <el-button type="warning" :loading="transferLoading" @click="submitTransfer">确定转人工</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="evaluateVisible" title="服务评价" :width="dialogWidth">
      <div class="rate-row">
        <span>您对这次服务满意吗？</span>
        <el-rate v-model="evaluateForm.rating" :max="5" show-text :texts="rateTexts" size="large" />
      </div>
      <div class="dialog-field">
        <span class="field-label">评价标签（可多选）</span>
        <el-checkbox-group v-model="evaluateForm.tags">
          <el-checkbox-button v-for="tag in evaluateTagOptions" :key="tag" :value="tag">
            {{ tag }}
          </el-checkbox-button>
        </el-checkbox-group>
      </div>
      <el-input
        v-model="evaluateForm.content"
        type="textarea"
        :rows="3"
        maxlength="300"
        show-word-limit
        placeholder="还有什么想对我们说的？（选填）"
        class="dialog-textarea"
      />
      <template #footer>
        <el-button @click="evaluateVisible = false">取消</el-button>
        <el-button type="primary" :loading="evaluateLoading" @click="submitEvaluate">提交评价</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="feedbackVisible" title="这条回答哪里不好？" :width="dialogWidth">
      <el-radio-group v-model="feedbackReason" class="reason-group">
        <el-radio v-for="r in feedbackReasonOptions" :key="r.value" :value="r.value" border>
          {{ r.label }}
        </el-radio>
      </el-radio-group>
      <template #footer>
        <el-button @click="feedbackVisible = false">取消</el-button>
        <el-button type="primary" :loading="feedbackSubmitting" @click="submitNegativeFeedback">
          提交
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import {
  askQuestion,
  getSessionDetail,
  listSessionMessages,
  listSessions,
  transferToAgent,
  listSimilarQuestions,
  addFavoriteQuestion,
  submitEvaluation,
  submitMessageFeedback
} from '@/api/chat'
import { connect, disconnect, isConnected, publish, subscribeTopic } from '@/utils/ws'
import { useUserStore } from '@/store/user'

const props = defineProps({
  sessionId: { type: [Number, String], default: null },
  messages: { type: Array, default: () => [] },
  hasMore: { type: Boolean, default: false },
  loadingMore: { type: Boolean, default: false }
})

const emit = defineEmits(['update:messages', 'load-more'])

const router = useRouter()
const userStore = useUserStore()

const isNarrow = typeof window !== 'undefined' && window.innerWidth < 768
const drawerSize = isNarrow ? '92%' : '440px'
const dialogWidth = isNarrow ? '92%' : '520px'

const localMessages = ref([])
const listRef = ref(null)
const inputText = ref('')
const sending = ref(false)
const lastQuestion = ref('')
const similarQuestions = ref([])
const needTransfer = ref(false)
let stream = null
let similarTimer = null

const sessionStatus = ref(null)
const isHuman = ref(false)
const queuePosition = ref(null)
const agentId = ref(null)
const historyRefilled = ref(false)
let pollTimer = null
let pollFailures = 0
let unsubReply = null
let wsOwned = false
let wsAttemptAt = 0
const serverIds = new Set()

const humanEnded = computed(() => isHuman.value && (sessionStatus.value === 3 || sessionStatus.value === 4))
const humanTagText = computed(() => {
  const map = { 0: '排队中', 2: '人工服务中', 3: '会话已结束', 4: '会话已超时' }
  return map[sessionStatus.value] || '人工服务'
})
const humanTagType = computed(() => {
  if (sessionStatus.value === 2) {
    return 'success'
  }
  if (sessionStatus.value === 0) {
    return 'warning'
  }
  return 'info'
})
const humanTip = computed(() => {
  if (humanEnded.value) {
    return sessionStatus.value === 4
      ? '会话已超时关闭，可以点右侧按钮评价这次服务'
      : '会话已结束，可以点右侧按钮评价这次服务'
  }
  if (sessionStatus.value === 0) {
    return queuePosition.value ? `正在为您排队，前面还有 ${queuePosition.value} 位` : '正在为您排队，请稍候'
  }
  if (sessionStatus.value === 2) {
    return agentId.value ? `客服 ${agentId.value} 已接入，可以开始沟通了` : '人工客服已接入，可以开始沟通了'
  }
  return '正在为您转接人工客服'
})
const inputDisabled = computed(() => isHuman.value && sessionStatus.value !== 2)
const inputPlaceholder = computed(() => {
  if (!isHuman.value) {
    return '请在这里输入您的问题，例如：农村老人养老金怎么领？'
  }
  if (sessionStatus.value === 0) {
    return '客服接入后就可以发送消息了，请稍候…'
  }
  if (humanEnded.value) {
    return '本次会话已结束'
  }
  return '请输入您想对客服说的话'
})

const sessionDrawer = ref(false)
const sessions = ref([])
const sessionTotal = ref(0)
const sessionPage = ref(1)
const sessionSize = 10
const sessionLoading = ref(false)

const transferVisible = ref(false)
const transferLoading = ref(false)
const transferReasons = ['问题比较复杂', '需要人工核实', '政策细节咨询', '其他']
const transferForm = reactive({ reasonType: '问题比较复杂', reasonText: '' })

const evaluateVisible = ref(false)
const evaluateLoading = ref(false)
const evaluateTagOptions = ['回答专业', '态度很好', '速度很快', '还需改进']
const evaluateForm = reactive({ rating: 5, content: '', tags: [] })
const rateTexts = ['很不满意', '不满意', '一般', '满意', '非常满意']

const feedbackVisible = ref(false)
const feedbackSubmitting = ref(false)
const feedbackTarget = ref(null)
const feedbackReason = ref('irrelevant')
const feedbackReasonOptions = [
  { value: 'irrelevant', label: '答非所问' },
  { value: 'outdated', label: '信息过时' },
  { value: 'confusing', label: '看不懂' },
  { value: 'medical', label: '涉及医疗不敢信' },
  { value: 'other', label: '其他' }
]

watch(
  () => props.messages,
  (next, prev) => {
    if (!Array.isArray(next)) {
      localMessages.value = []
      return
    }
    const prevFirst = prev && prev.length ? prev[0].key : null
    const nextFirst = next.length ? next[0].key : null
    const isPrepend = !!prevFirst && !!nextFirst && prevFirst !== nextFirst && next.length > prev.length
    if (isPrepend) {
      const el = listRef.value
      const beforeHeight = el ? el.scrollHeight : 0
      localMessages.value = next
      collectServerIds()
      nextTick(() => {
        if (el) {
          el.scrollTop += el.scrollHeight - beforeHeight
        }
      })
      return
    }
    localMessages.value = next
    collectServerIds()
  },
  { immediate: true }
)

watch(
  () => props.sessionId,
  () => {
    abortStream()
    resetHumanSession()
    inputText.value = ''
    lastQuestion.value = ''
    similarQuestions.value = []
    needTransfer.value = false
    nextTick(scrollToBottom)
    syncSessionStatus()
  }
)

watch(inputText, (value) => {
  if (similarTimer) {
    window.clearTimeout(similarTimer)
  }
  if (isHuman.value) {
    similarQuestions.value = []
    return
  }
  if (sending.value) {
    return
  }
  const text = (value || '').trim()
  if (text.length < 4) {
    similarQuestions.value = []
    return
  }
  similarTimer = window.setTimeout(() => fetchSimilar(text), 900)
})

onMounted(() => {
  nextTick(scrollToBottom)
  syncSessionStatus()
})

onBeforeUnmount(() => {
  abortStream()
  if (similarTimer) {
    window.clearTimeout(similarTimer)
  }
  resetHumanSession()
})

function emitMessages(list) {
  localMessages.value = list
  emit('update:messages', list)
}

function patchMessage(key, patch) {
  emitMessages(localMessages.value.map((m) => (m.key === key ? { ...m, ...patch } : m)))
}

function isNearBottom() {
  const el = listRef.value
  if (!el) {
    return true
  }
  return el.scrollHeight - el.scrollTop - el.clientHeight < 140
}

function scrollToBottom() {
  const el = listRef.value
  if (el) {
    el.scrollTop = el.scrollHeight
  }
}

function autoScroll(force = false) {
  if (force || isNearBottom()) {
    nextTick(scrollToBottom)
  }
}

function abortStream() {
  if (stream) {
    stream.abort()
    stream = null
  }
  sending.value = false
}

function normalizeIds(value) {
  if (!value) {
    return []
  }
  if (Array.isArray(value)) {
    return value.map((v) => Number(v)).filter((v) => !Number.isNaN(v))
  }
  return String(value)
    .split(/[^\d]+/)
    .filter(Boolean)
    .map((v) => Number(v))
}

/** 从已有消息里收集服务端消息 id，用于 WebSocket 与历史消息去重 */
function collectServerIds() {
  serverIds.clear()
  localMessages.value.forEach((m) => {
    if (m.serverId) {
      serverIds.add(Number(m.serverId))
    }
    const match = /^(?:h|ws)-(\d+)$/.exec(m.key || '')
    if (match) {
      serverIds.add(Number(match[1]))
    }
  })
}

function roleOf(senderType) {
  if (senderType === 1) {
    return 'user'
  }
  if (senderType === 3) {
    return 'agent'
  }
  if (senderType === 4) {
    return 'system'
  }
  return 'assistant'
}

/**
 * 追加服务端消息：id 已存在则跳过；用户自己的消息若已有本地气泡则合并，避免重复。
 */
function appendServerMessage(data) {
  if (!data) {
    return false
  }
  const id = data.id != null ? Number(data.id) : null
  if (id && serverIds.has(id)) {
    return false
  }
  const senderType = Number(data.senderType)
  const content = (data.content || '').trim()
  if (senderType === 1) {
    const local = localMessages.value.find(
      (m) => m.role === 'user' && m.pending && !m.serverId && (m.content || '').trim() === content
    )
    if (local) {
      if (id) {
        serverIds.add(id)
      }
      patchMessage(local.key, { pending: false, serverId: id })
      return false
    }
  }
  if (id) {
    serverIds.add(id)
  }
  emitMessages([
    ...localMessages.value,
    {
      key: id ? `ws-${id}` : `ws-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
      serverId: id,
      role: roleOf(senderType),
      content: data.content || '',
      knowledgeIds: [],
      policyIds: [],
      pending: false,
      interrupted: false,
      createTime: data.createTime
    }
  ])
  return true
}

/** 拉取一次会话状态，用于打开页面时判断是否处于人工流程 */
async function syncSessionStatus() {
  if (!props.sessionId) {
    return
  }
  try {
    const data = await getSessionDetail(props.sessionId)
    applySessionSnapshot(data)
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}

function applySessionSnapshot(data) {
  if (!data || Number(data.id) !== Number(props.sessionId)) {
    return
  }
  const status = Number(data.status)
  sessionStatus.value = status
  if (Number(data.sessionType) === 2) {
    isHuman.value = true
  }
  if (data.agentId) {
    agentId.value = Number(data.agentId)
  }
  if (status === 0 || status === 2) {
    isHuman.value = true
    connectWs()
    if (!pollTimer) {
      startPolling()
    }
    if (status === 2) {
      refillLatestHistory()
    }
    return
  }
  if (status === 3 || status === 4) {
    stopPolling()
    if (isHuman.value) {
      closeWs()
    }
  }
}

/** 转人工成功后进入人工流程 */
function enterHumanMode(status, extras = {}) {
  isHuman.value = true
  sessionStatus.value = status
  if (extras.queuePosition != null) {
    queuePosition.value = Number(extras.queuePosition)
  }
  if (extras.agentId != null) {
    agentId.value = Number(extras.agentId)
  }
  similarQuestions.value = []
  if (similarTimer) {
    window.clearTimeout(similarTimer)
  }
  connectWs()
  if (status === 2) {
    refillLatestHistory()
  }
  if (status === 0 || status === 2) {
    startPolling()
  } else {
    stopPolling()
  }
}

function startPolling() {
  if (pollTimer || !props.sessionId) {
    return
  }
  pollFailures = 0
  pollTimer = window.setInterval(pollSession, 5000)
}

function stopPolling() {
  if (pollTimer) {
    window.clearInterval(pollTimer)
    pollTimer = null
  }
}

async function pollSession() {
  if (!props.sessionId) {
    stopPolling()
    return
  }
  try {
    const data = await getSessionDetail(props.sessionId)
    pollFailures = 0
    applySessionSnapshot(data)
  } catch (e) {
    pollFailures += 1
    if (pollFailures >= 3) {
      stopPolling()
    }
  }
}

function replyTopic() {
  const userId = userStore.userInfo && userStore.userInfo.id
  return userId ? `/topic/user/${userId}/reply` : ''
}

function connectWs() {
  const topic = replyTopic()
  if (!userStore.token || !topic) {
    return
  }
  if (isConnected()) {
    return
  }
  if (Date.now() - wsAttemptAt < 15000) {
    return
  }
  wsAttemptAt = Date.now()
  wsOwned = true
  connect(userStore.token, {
    onConnect: () => {
      unsubscribeReply()
      unsubReply = subscribeTopic(topic, onWsMessage)
    },
    onError: (message) => {
      ElMessage.warning(message || '实时连接异常，消息可能延迟')
    }
  })
}

function unsubscribeReply() {
  if (unsubReply) {
    try {
      unsubReply()
    } catch (e) {
      /* 忽略失效订阅 */
    }
    unsubReply = null
  }
}

function closeWs() {
  unsubscribeReply()
  if (wsOwned) {
    disconnect()
    wsOwned = false
  }
}

function onWsMessage(frame) {
  let data = null
  try {
    data = JSON.parse(frame.body)
  } catch (e) {
    return
  }
  if (!data || Number(data.sessionId) !== Number(props.sessionId)) {
    return
  }
  const senderType = Number(data.senderType)
  if (senderType === 3 || senderType === 4) {
    if (appendServerMessage(data)) {
      autoScroll(true)
    }
  } else if (senderType === 1) {
    appendServerMessage(data)
  }
}

/** 客服接入时补拉一次最新历史，防止漏消息 */
async function refillLatestHistory() {
  if (!props.sessionId || historyRefilled.value) {
    return
  }
  historyRefilled.value = true
  try {
    const size = 50
    const first = await listSessionMessages(props.sessionId, { page: 1, size })
    const total = Number(first && first.total) || 0
    const lastPage = Math.max(1, Math.ceil(total / size))
    const data = lastPage > 1
      ? await listSessionMessages(props.sessionId, { page: lastPage, size })
      : first
    const records = (data && data.records) || []
    let appended = 0
    records.forEach((item) => {
      if (appendServerMessage(item)) {
        appended += 1
      }
    })
    if (appended) {
      autoScroll(true)
    }
  } catch (e) {
    historyRefilled.value = false
  }
}

/** 人工会话发送消息，走 STOMP */
function sendHumanMessage(raw) {
  const content = (raw || '').trim()
  if (!content) {
    ElMessage.warning('请先输入您想说的话')
    return
  }
  if (!props.sessionId) {
    ElMessage.warning('正在准备对话，请稍等一下')
    return
  }
  if (sessionStatus.value === 0) {
    ElMessage.info('正在排队，客服接入后就可以发送消息了')
    return
  }
  if (sessionStatus.value !== 2) {
    ElMessage.info('本次会话已结束，感谢您的咨询')
    return
  }
  const key = `u-${Date.now()}`
  emitMessages([
    ...localMessages.value,
    {
      key,
      role: 'user',
      content,
      knowledgeIds: [],
      policyIds: [],
      pending: true,
      interrupted: false
    }
  ])
  inputText.value = ''
  autoScroll(true)
  const ok = publish('/app/chat.send', {
    sessionId: Number(props.sessionId),
    content,
    type: 1
  })
  if (!ok) {
    emitMessages(localMessages.value.filter((m) => m.key !== key))
    inputText.value = content
    ElMessage.error('消息发送失败，请检查网络后重试')
  }
}

/** 清理人工会话相关状态：定时器、订阅、连接 */
function resetHumanSession() {
  stopPolling()
  pollFailures = 0
  unsubscribeReply()
  if (wsOwned) {
    disconnect()
    wsOwned = false
  }
  wsAttemptAt = 0
  sessionStatus.value = null
  isHuman.value = false
  queuePosition.value = null
  agentId.value = null
  historyRefilled.value = false
  serverIds.clear()
}

function sendCurrent() {
  if (isHuman.value) {
    sendHumanMessage(inputText.value)
    return
  }
  sendQuestion(inputText.value)
}

function sendQuestion(raw) {
  const question = (raw || '').trim()
  if (!question) {
    ElMessage.warning('请先输入您想问的问题')
    return
  }
  if (isHuman.value) {
    sendHumanMessage(question)
    return
  }
  if (!props.sessionId) {
    ElMessage.warning('正在准备对话，请稍等一下')
    return
  }
  if (sending.value) {
    return
  }

  const stamp = Date.now()
  const userMsg = {
    key: `u-${stamp}`,
    role: 'user',
    content: question,
    knowledgeIds: [],
    policyIds: [],
    pending: false,
    interrupted: false
  }
  const aiKey = `a-${stamp}`
  const aiMsg = {
    key: aiKey,
    role: 'assistant',
    content: '',
    knowledgeIds: [],
    policyIds: [],
    confidence: null,
    pending: true,
    interrupted: false
  }
  emitMessages([...localMessages.value, userMsg, aiMsg])
  inputText.value = ''
  similarQuestions.value = []
  if (similarTimer) {
    window.clearTimeout(similarTimer)
  }
  lastQuestion.value = question
  sending.value = true
  autoScroll(true)

  stream = askQuestion(
    { sessionId: props.sessionId, question },
    {
      onMeta(meta) {
        patchMessage(aiKey, {
          messageId: meta && meta.messageId,
          knowledgeIds: normalizeIds(meta && meta.knowledgeIds),
          policyIds: normalizeIds(meta && meta.policyIds)
        })
      },
      onDelta(text) {
        const current = localMessages.value.find((m) => m.key === aiKey)
        if (!current) {
          return
        }
        patchMessage(aiKey, { content: `${current.content || ''}${text || ''}` })
        autoScroll()
      },
      onDone(done) {
        const current = localMessages.value.find((m) => m.key === aiKey)
        const patch = { pending: false, confidence: done ? done.confidence : null }
        if (current && !current.content) {
          patch.content = '抱歉，这个问题我暂时没有找到答案，您可以换个问法，或者请人工客服帮您。'
        }
        patchMessage(aiKey, patch)
        sending.value = false
        stream = null
        const noRef = !(current && (current.knowledgeIds.length || current.policyIds.length))
        if ((done && done.transferSuggest) || noRef) {
          needTransfer.value = true
        }
        autoScroll(true)
      },
      onError(message) {
        const current = localMessages.value.find((m) => m.key === aiKey)
        const base = current ? current.content || '' : ''
        patchMessage(aiKey, {
          pending: false,
          interrupted: true,
          content: base
            ? `${base}\n（回答中断了，请稍后再问一次）`
            : message || '抱歉，刚才没答上来，请稍后再问一次。'
        })
        sending.value = false
        stream = null
        needTransfer.value = true
        autoScroll(true)
      }
    }
  )
}

function askForAlternative() {
  const question = lastQuestion.value || inputText.value.trim()
  if (!question) {
    ElMessage.warning('请先输入一个问题，我再帮您换个问法')
    return
  }
  fetchSimilar(question)
}

async function fetchSimilar(question) {
  try {
    const data = await listSimilarQuestions(question)
    const questions = (data || [])
      .map((item) => (item && item.question ? item.question : ''))
      .filter((q) => q && q !== question)
    similarQuestions.value = questions.slice(0, 5)
    if (!questions.length) {
      ElMessage.info('暂时没有找到相近的问法，您可以换些词再说说')
    }
  } catch (e) {
    similarQuestions.value = []
  }
}

async function favoriteQuestion() {
  if (!lastQuestion.value) {
    return
  }
  try {
    await addFavoriteQuestion({ question: lastQuestion.value })
    ElMessage.success('已收藏这个问题，下次可以在“我的”里查看')
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}

function openTransfer() {
  if (!props.sessionId) {
    ElMessage.warning('正在准备对话，请稍等一下')
    return
  }
  if (isHuman.value) {
    ElMessage.info('已经转人工客服了，请耐心等待客服接入')
    return
  }
  if (sending.value) {
    ElMessage.warning('小助手还在回答，请稍等一下再转人工')
    return
  }
  transferForm.reasonType = '问题比较复杂'
  transferForm.reasonText = ''
  transferVisible.value = true
}

function buildRequestId() {
  return `${props.sessionId || 's'}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}

function pushSystem(content) {
  emitMessages([
    ...localMessages.value,
    {
      key: `s-${Date.now()}`,
      role: 'system',
      content,
      knowledgeIds: [],
      policyIds: [],
      pending: false,
      interrupted: false
    }
  ])
  autoScroll(true)
}

async function submitTransfer() {
  const parts = []
  if (transferForm.reasonType) {
    parts.push(transferForm.reasonType)
  }
  if (transferForm.reasonText.trim()) {
    parts.push(transferForm.reasonText.trim())
  }
  const reason = parts.join('：').slice(0, 255)
  transferLoading.value = true
  try {
    const res = await transferToAgent(props.sessionId, { reason, requestId: buildRequestId() })
    transferVisible.value = false
    if (res && res.online) {
      needTransfer.value = false
      enterHumanMode(0, { queuePosition: res.queuePosition, agentId: res.agentId })
      const text = `已为您转接人工客服，当前排队第 ${res.queuePosition || 1} 位，预计等待${res.estimateWait || '约1分钟'}。`
      pushSystem(text)
      ElMessageBox.alert(text, '已转接人工', { confirmButtonText: '知道了' }).catch(() => {})
    } else {
      const text = (res && res.message) || '当前没有客服在线，已为您留言，客服上线后会尽快联系您。'
      pushSystem(text)
      ElMessageBox.alert(text, '已为您留言', { confirmButtonText: '知道了' }).catch(() => {})
    }
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    transferLoading.value = false
  }
}

function openEvaluate() {
  if (!props.sessionId) {
    return
  }
  evaluateForm.rating = 5
  evaluateForm.content = ''
  evaluateForm.tags = []
  evaluateVisible.value = true
}

async function submitEvaluate() {
  if (!evaluateForm.rating) {
    ElMessage.warning('请先给这次服务打个分')
    return
  }
  evaluateLoading.value = true
  try {
    await submitEvaluation(props.sessionId, {
      rating: evaluateForm.rating,
      content: evaluateForm.content.trim(),
      tags: evaluateForm.tags
    })
    evaluateVisible.value = false
    pushSystem('感谢您的评价，祝您身体健康！')
    ElMessage.success('评价提交成功，谢谢您')
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    evaluateLoading.value = false
  }
}

/** 仅 AI 回答、非人工会话、非 pending 占位且已拿到 messageId 时显示反馈入口 */
function showFeedback(message) {
  return (
    message.role === 'assistant' &&
    !isHuman.value &&
    !message.pending &&
    !!message.messageId
  )
}

async function submitFeedback(message, rating, reason) {
  if (!message || !message.messageId) {
    return false
  }
  try {
    await submitMessageFeedback(message.messageId, {
      rating,
      reason: reason || '',
      remark: ''
    })
    patchMessage(message.key, { feedbackRating: rating })
    ElMessage.success('感谢您的反馈')
    return true
  } catch (e) {
    ElMessage.error('反馈提交失败，请稍后再试')
    return false
  }
}

function openNegativeFeedback(message) {
  if (!message || !message.messageId) {
    return
  }
  feedbackTarget.value = message
  feedbackReason.value = 'irrelevant'
  feedbackVisible.value = true
}

async function submitNegativeFeedback() {
  if (!feedbackTarget.value) {
    return
  }
  feedbackSubmitting.value = true
  try {
    const ok = await submitFeedback(feedbackTarget.value, -1, feedbackReason.value)
    if (ok) {
      feedbackVisible.value = false
      feedbackTarget.value = null
    }
  } finally {
    feedbackSubmitting.value = false
  }
}

function goPolicy(id) {
  router.push(`/policy/${id}`)
}

async function openSessions() {
  sessionDrawer.value = true
  loadSessionPage(1)
}

async function loadSessionPage(page) {
  sessionLoading.value = true
  try {
    const res = await listSessions({ page, size: sessionSize })
    sessions.value = (res && res.records) || []
    sessionTotal.value = Number(res && res.total) || 0
    sessionPage.value = page
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    sessionLoading.value = false
  }
}

function switchSession(item) {
  sessionDrawer.value = false
  if (!item || Number(item.id) === Number(props.sessionId)) {
    return
  }
  router.push(`/chat/${item.id}`)
}

function startNewSession() {
  sessionDrawer.value = false
  router.push({ path: '/chat', query: { t: Date.now() } })
}

function statusText(status) {
  const map = { 0: '排队中', 1: 'AI 进行中', 2: '人工进行中', 3: '已结束', 4: '已超时' }
  return map[status] || '未知状态'
}

function statusType(status) {
  const map = { 0: 'warning', 1: 'success', 2: 'primary', 3: 'info', 4: 'danger' }
  return map[status] || 'info'
}

function formatTime(value) {
  if (!value) {
    return '—'
  }
  const d = dayjs(value)
  return d.isValid() ? d.format('MM-DD HH:mm') : String(value)
}

defineExpose({ sendQuestion, abort: abortStream, scrollToBottom })
</script>

<style scoped>
.chat-panel {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 190px);
  min-height: 520px;
  background: var(--ec-card-bg);
  border: 1px solid var(--ec-border);
  border-radius: var(--ec-radius);
  box-shadow: var(--ec-shadow);
  overflow: hidden;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 12px 16px;
  border-bottom: 1px solid var(--ec-border);
  background: var(--ec-primary-soft);
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 1.1rem;
  font-weight: 600;
  color: var(--ec-primary-dark);
}

.panel-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.human-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  padding: 10px 16px;
  background: #eef6f0;
  border-bottom: 1px solid var(--ec-border);
  color: var(--ec-primary-dark);
}

.human-tip {
  flex: 1;
  min-width: 160px;
  line-height: 1.5;
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  background: var(--ec-bg);
}

.load-more {
  text-align: center;
  margin-bottom: 12px;
}

.msg-row {
  display: flex;
  gap: 10px;
  margin-bottom: 18px;
  align-items: flex-start;
}

.msg-row.role-user {
  flex-direction: row-reverse;
}

.avatar {
  flex: none;
  width: 42px;
  height: 42px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--ec-primary);
  color: #fff;
  font-size: 1.1rem;
}

.role-user .avatar {
  background: #4a7fb5;
}

.role-agent .avatar {
  background: #b9772f;
}

.role-system .avatar {
  background: #8c9a92;
}

.msg-body {
  max-width: 76%;
  min-width: 0;
}

.bubble {
  padding: 12px 16px;
  border-radius: 12px;
  background: var(--ec-card-bg);
  border: 1px solid var(--ec-border);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  font-size: 1.02rem;
  line-height: 1.7;
}

.role-user .bubble {
  background: var(--ec-primary);
  border-color: var(--ec-primary);
  color: #fff;
}

.role-system .bubble {
  background: #eef2f0;
  border-style: dashed;
  color: var(--ec-text-light);
  font-size: 0.95rem;
}

.role-system .msg-body {
  max-width: 88%;
}

.bubble-text {
  white-space: pre-wrap;
  word-break: break-word;
}

.thinking {
  color: var(--ec-text-light);
}

.interrupted-tag {
  margin-left: 8px;
}

.refs {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.refs-label {
  color: var(--ec-text-light);
  font-size: 0.9rem;
}

.ref-policy {
  cursor: pointer;
}

.feedback-row {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 6px;
  color: var(--ec-text-light);
}

.feedback-btn {
  font-size: 0.86rem;
  color: var(--ec-text-light);
  height: auto;
  padding: 2px 4px;
}

.feedback-btn:hover {
  color: var(--ec-primary);
}

.transfer-tip {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  padding: 10px 16px;
  background: #fff7e8;
  border-top: 1px solid #f0d9b5;
  color: #8a5a12;
}

.transfer-tip .el-button {
  margin-left: auto;
}

.similar-box {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  padding: 10px 16px;
  background: var(--ec-primary-soft);
  border-top: 1px solid var(--ec-border);
}

.similar-label {
  color: var(--ec-text-light);
}

.similar-btn {
  max-width: 100%;
  white-space: normal;
  height: auto;
  min-height: 44px;
  padding: 6px 14px;
  line-height: 1.4;
  text-align: left;
}

.panel-toolbar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  padding: 10px 16px;
  border-top: 1px solid var(--ec-border);
  background: var(--ec-card-bg);
}

.panel-input {
  display: flex;
  gap: 12px;
  align-items: flex-end;
  padding: 8px 16px 4px;
  border-top: 1px solid var(--ec-border);
  background: var(--ec-card-bg);
}

.panel-input .el-textarea {
  flex: 1;
}

.send-btn {
  min-width: 108px;
  height: 64px;
}

.input-tip {
  padding: 0 16px 10px;
  color: var(--ec-text-light);
  font-size: 0.88rem;
  background: var(--ec-card-bg);
}

.session-list {
  min-height: 200px;
}

.session-item {
  padding: 12px 14px;
  border: 1px solid var(--ec-border);
  border-radius: 10px;
  margin-bottom: 10px;
  cursor: pointer;
  transition: all 0.15s;
}

.session-item:hover,
.session-item.active {
  border-color: var(--ec-primary);
  background: var(--ec-primary-soft);
}

.session-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.session-no {
  font-weight: 600;
}

.session-last {
  color: var(--ec-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 4px;
}

.session-time {
  color: var(--ec-text-light);
  font-size: 0.86rem;
}

.session-pager {
  display: flex;
  justify-content: center;
  margin-top: 12px;
}

.dialog-tip {
  margin-bottom: 12px;
  color: var(--ec-text-light);
}

.reason-group {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}

.reason-group .el-radio {
  margin-right: 0;
  min-height: 44px;
}

.dialog-textarea {
  margin-bottom: 4px;
}

.rate-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.dialog-field {
  margin-bottom: 16px;
}

.field-label {
  display: block;
  margin-bottom: 8px;
  color: var(--ec-text-light);
}

@media (max-width: 768px) {
  .chat-panel {
    height: calc(100vh - 240px);
    min-height: 460px;
  }

  .msg-body {
    max-width: 82%;
  }

  .panel-input {
    flex-direction: column;
    align-items: stretch;
  }

  .send-btn {
    width: 100%;
    height: 48px;
  }
}
</style>
