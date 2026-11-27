<template>
  <div class="workbench">
    <div class="wb-head">
      <div class="wb-head-left">
        <span class="wb-title">客服工作台</span>
        <el-tag :type="statusTagType" effect="dark" size="small">{{ statusText }}</el-tag>
        <span class="online-tip">当前在线客服：{{ onlineCount }} 人</span>
      </div>
      <div class="wb-head-right">
        <span class="status-label">我的状态</span>
        <el-radio-group v-model="agentStatus" size="small" :disabled="statusLoading" @change="handleStatusChange">
          <el-radio-button value="online">在线</el-radio-button>
          <el-radio-button value="busy">忙碌</el-radio-button>
          <el-radio-button value="offline">离线</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <div class="wb-body">
      <aside class="wb-left">
        <el-tabs v-model="activeTab" class="session-tabs" @tab-change="handleTabChange">
          <el-tab-pane label="待接入" name="waiting" />
          <el-tab-pane label="进行中" name="serving" />
          <el-tab-pane label="已结束" name="finished" />
        </el-tabs>

        <div class="left-tools">
          <span class="ec-text-light">共 {{ total }} 个会话</span>
          <el-button link type="primary" :loading="sessionLoading" @click="loadSessions()">
            <el-icon><Refresh /></el-icon>
            刷新
          </el-button>
        </div>

        <div v-loading="sessionLoading" class="session-list">
          <div
            v-for="item in sessions"
            :key="item.id"
            class="session-item"
            :class="{ active: current && current.id === item.id, timeout: item.timeout }"
            @click="selectSession(item)"
          >
            <div class="session-row">
              <span class="session-name">{{ item.realName || item.username || '匿名用户' }}</span>
              <el-badge v-if="unreadMap[item.id]" :value="unreadMap[item.id]" :max="99" />
            </div>
            <div class="session-msg">{{ item.lastMessage || '暂无消息' }}</div>
            <div class="session-meta">
              <el-tag v-if="item.timeout" type="danger" size="small" effect="plain">
                已等待 {{ item.waitMinutes }} 分钟
              </el-tag>
              <span v-else-if="activeTab === 'waiting'" class="wait-text">等待 {{ item.waitMinutes }} 分钟</span>
              <span v-else>{{ formatTime(item.lastMessageTime || item.createTime) }}</span>
              <el-tag v-if="item.status === 3" size="small" type="info" effect="plain">已结束</el-tag>
              <el-tag v-else-if="item.status === 4" size="small" type="info" effect="plain">超时关闭</el-tag>
            </div>
            <div v-if="item.transferReason" class="transfer-reason" :title="item.transferReason">
              转人工原因：{{ item.transferReason }}
            </div>
          </div>

          <el-empty v-if="!sessionLoading && sessions.length === 0" description="暂无会话" :image-size="80" />
        </div>

        <div class="left-pager">
          <el-pagination
            v-model:current-page="page"
            small
            layout="prev, pager, next"
            :page-size="size"
            :total="total"
            @current-change="loadSessions"
          />
        </div>
      </aside>

      <section class="wb-center">
        <template v-if="current">
          <div class="chat-head">
            <div class="chat-user">
              <el-avatar :size="36">{{ (current.realName || current.username || '用').slice(0, 1) }}</el-avatar>
              <div class="chat-user-info">
                <div class="chat-user-name">
                  {{ current.realName || current.username || '匿名用户' }}
                  <el-tag v-if="current.status === 0" size="small" type="warning">排队中</el-tag>
                  <el-tag v-else-if="current.status === 2" size="small" type="success">服务中</el-tag>
                  <el-tag v-else size="small" type="info">已结束</el-tag>
                </div>
                <div class="chat-user-no">会话号：{{ current.sessionNo || current.id }}</div>
              </div>
            </div>
            <div class="chat-actions">
              <el-button v-if="current.status === 0" type="primary" size="small" @click="handleAccept">接入会话</el-button>
              <el-button v-if="current.status === 2" type="danger" size="small" plain @click="handleClose">结束会话</el-button>
              <el-button size="small" @click="openQuickDrawer">
                <el-icon><ChatLineSquare /></el-icon>
                快捷话术
              </el-button>
              <el-button size="small" @click="loadMessages">
                <el-icon><Refresh /></el-icon>
                刷新
              </el-button>
            </div>
          </div>

          <el-alert
            v-if="messagesError"
            class="msg-alert"
            type="warning"
            :closable="false"
            show-icon
            title="会话历史加载失败，当前仅展示实时收到的消息"
          />

          <div ref="msgListRef" class="msg-list">
            <template v-for="msg in messages" :key="msg.id || msg.localId">
              <div v-if="msg.senderType === 4" class="sys-msg">
                <span>{{ msg.content }}</span>
              </div>
              <div v-else class="msg-row" :class="msg.senderType === 3 ? 'mine' : 'other'">
                <div class="bubble">
                  <div class="bubble-meta">
                    <span>{{ senderLabel(msg.senderType) }}</span>
                    <span>{{ formatTime(msg.createTime) }}</span>
                  </div>
                  <div class="bubble-content">{{ msg.content }}</div>
                </div>
              </div>
            </template>
            <el-empty v-if="messages.length === 0 && !messagesError" description="暂无消息记录" :image-size="80" />
          </div>

          <div class="chat-input">
            <el-input
              v-model="inputText"
              type="textarea"
              :rows="3"
              maxlength="2000"
              show-word-limit
              resize="none"
              :disabled="current.status !== 2"
              :placeholder="current.status === 2 ? '输入回复内容，Ctrl + Enter 发送' : '请先接入会话后再回复'"
              @keydown.ctrl.enter.prevent="handleSend"
            />
            <div class="input-footer">
              <span class="ec-text-light">支持 Ctrl + Enter 快捷发送</span>
              <el-button type="primary" :disabled="current.status !== 2" :loading="sending" @click="handleSend">
                发送
              </el-button>
            </div>
          </div>
        </template>

        <el-empty v-else description="请从左侧选择一个会话" class="center-empty" />
      </section>

      <aside class="wb-right">
        <el-tabs v-model="rightTab" class="right-tabs">
          <el-tab-pane label="用户画像" name="profile">
            <div v-loading="profileLoading" class="profile-panel">
              <template v-if="profile">
                <div class="profile-block">
                  <div class="block-title">基本信息</div>
                  <el-descriptions :column="1" size="small" border>
                    <el-descriptions-item label="姓名">
                      {{ (profile.user && (profile.user.realName || profile.user.username)) || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="手机号">
                      {{ (profile.user && profile.user.phone) || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="年龄">
                      {{ (profile.profile && profile.profile.age) || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="性别">
                      {{ genderText(profile.profile && profile.profile.gender) }}
                    </el-descriptions-item>
                    <el-descriptions-item label="所在地区">
                      {{ regionText(profile.profile) }}
                    </el-descriptions-item>
                    <el-descriptions-item label="居住方式">
                      {{ careTypeText(profile.profile && profile.profile.careType) }}
                    </el-descriptions-item>
                  </el-descriptions>
                </div>

                <div class="profile-block">
                  <div class="block-title">画像标签</div>
                  <div v-if="profile.tags && profile.tags.length" class="tag-list">
                    <el-tag v-for="tag in profile.tags" :key="tag.id" size="small" effect="plain">
                      {{ tag.tagValue }}
                    </el-tag>
                  </div>
                  <div v-else class="ec-text-light">暂无标签</div>
                </div>

                <div class="profile-block">
                  <div class="block-title">档案摘要</div>
                  <div class="summary-text">
                    {{ (profile.profile && profile.profile.profileSummary) || '暂无档案摘要' }}
                  </div>
                </div>

                <div class="profile-block">
                  <div class="block-title">最近体检</div>
                  <div v-if="profile.recentHealthRecords && profile.recentHealthRecords.length">
                    <div v-for="record in profile.recentHealthRecords" :key="record.id" class="record-item">
                      <div class="record-head">
                        <span>{{ record.recordDate || '-' }}</span>
                        <span class="ec-text-light">{{ record.hospital || '' }}</span>
                      </div>
                      <div class="record-body">{{ record.summary || '无结果摘要' }}</div>
                    </div>
                  </div>
                  <div v-else class="ec-text-light">暂无体检记录</div>
                </div>

                <div class="profile-block">
                  <div class="block-title">最近用药</div>
                  <div v-if="profile.recentMedications && profile.recentMedications.length">
                    <div v-for="med in profile.recentMedications" :key="med.id" class="record-item">
                      <div class="record-head">
                        <span>{{ med.drugName }}</span>
                        <span class="ec-text-light">{{ med.dosage || '' }}</span>
                      </div>
                      <div class="record-body">{{ med.frequency || '' }} {{ med.remark || '' }}</div>
                    </div>
                  </div>
                  <div v-else class="ec-text-light">暂无用药记录</div>
                </div>
              </template>
              <el-empty v-else :description="current ? '接入会话后可查看用户画像' : '请选择会话'" :image-size="80" />
            </div>
          </el-tab-pane>

          <el-tab-pane label="知识检索" name="knowledge">
            <div class="knowledge-panel">
              <div class="knowledge-search">
                <el-input
                  v-model="knowledgeKeyword"
                  placeholder="输入关键词检索知识库"
                  clearable
                  @keydown.enter="handleKnowledgeSearch"
                />
                <el-button type="primary" :loading="knowledgeLoading" @click="handleKnowledgeSearch">检索</el-button>
              </div>
              <div v-loading="knowledgeLoading" class="knowledge-result">
                <div v-for="item in knowledgeResults" :key="item.id" class="knowledge-item">
                  <div class="knowledge-question">{{ item.question }}</div>
                  <div class="knowledge-answer">{{ item.answer }}</div>
                  <el-button link type="primary" size="small" @click="insertKnowledge(item)">插入到输入框</el-button>
                </div>
                <el-empty v-if="!knowledgeLoading && knowledgeResults.length === 0" description="暂无检索结果" :image-size="70" />
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </aside>
    </div>

    <el-drawer v-model="quickDrawer" title="快捷话术" size="380px">
      <div v-loading="quickLoading" class="quick-list">
        <div v-for="reply in quickReplies" :key="reply.id" class="quick-item">
          <div class="quick-head">
            <span class="quick-title">{{ reply.title }}</span>
            <el-tag v-if="reply.category" size="small" effect="plain">{{ reply.category }}</el-tag>
          </div>
          <div class="quick-content">{{ reply.content }}</div>
          <el-button link type="primary" size="small" @click="insertQuickReply(reply)">插入到输入框</el-button>
        </div>
        <el-empty v-if="!quickLoading && quickReplies.length === 0" description="暂无快捷话术" :image-size="80" />
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox, ElNotification } from 'element-plus'
import {
  acceptSession,
  closeSession,
  getSessionUserProfile,
  listAgentSessions,
  listQuickReplies,
  searchAgentKnowledge,
  updateAgentStatus
} from '@/api/agent'
import { listSessionMessages } from '@/api/chat'
import { connect, disconnect, publish, subscribeTopic } from '@/utils/ws'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()

const agentStatus = ref('online')
const statusLoading = ref(false)
const onlineCount = ref(0)

const activeTab = ref('waiting')
const sessions = ref([])
const total = ref(0)
const page = ref(1)
const size = 20
const sessionLoading = ref(false)

const current = ref(null)
const messages = ref([])
const messagesError = ref(false)
const inputText = ref('')
const sending = ref(false)
const msgListRef = ref(null)
const unreadMap = ref({})

const rightTab = ref('profile')
const profile = ref(null)
const profileLoading = ref(false)

const quickDrawer = ref(false)
const quickReplies = ref([])
const quickLoading = ref(false)

const knowledgeKeyword = ref('')
const knowledgeResults = ref([])
const knowledgeLoading = ref(false)

let pollTimer = null
let subscriptions = []

const statusText = computed(() => ({ online: '在线', busy: '忙碌', offline: '离线' }[agentStatus.value] || '未知'))
const statusTagType = computed(() => ({ online: 'success', busy: 'warning', offline: 'info' }[agentStatus.value] || 'info'))

function formatTime(value) {
  return value ? dayjs(value).format('MM-DD HH:mm') : ''
}

function senderLabel(type) {
  if (type === 1) {
    return '用户'
  }
  if (type === 2) {
    return 'AI'
  }
  if (type === 3) {
    return '客服'
  }
  return '系统'
}

function genderText(value) {
  return { 1: '男', 2: '女' }[value] || '未知'
}

function careTypeText(value) {
  return { 1: '独居', 2: '与配偶同住', 3: '与子女同住', 4: '机构照护' }[value] || '-'
}

function regionText(profileData) {
  if (!profileData) {
    return '-'
  }
  return [profileData.province, profileData.city, profileData.district].filter(Boolean).join(' / ') || '-'
}

async function handleStatusChange(value) {
  statusLoading.value = true
  try {
    const data = await updateAgentStatus(value)
    if (data) {
      onlineCount.value = data.onlineCount || 0
    }
    ElMessage.success(`已切换为${statusText.value}状态`)
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    statusLoading.value = false
  }
}

async function sendHeartbeat() {
  if (agentStatus.value === 'offline') {
    return
  }
  try {
    const data = await updateAgentStatus(agentStatus.value)
    if (data) {
      onlineCount.value = data.onlineCount || 0
    }
  } catch (e) {
    /* 心跳失败不打扰用户，连续超时后由后端自动置离线 */
  }
}

async function loadSessions(options = {}) {
  if (!options.silent) {
    sessionLoading.value = true
  }
  try {
    const data = await listAgentSessions({ status: activeTab.value, page: page.value, size })
    sessions.value = (data && data.records) || []
    total.value = (data && data.total) || 0
    if (current.value) {
      const latest = sessions.value.find((item) => item.id === current.value.id)
      if (latest) {
        current.value = { ...current.value, ...latest }
      }
    }
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    sessionLoading.value = false
  }
}

function handleTabChange() {
  page.value = 1
  loadSessions()
}

async function selectSession(item) {
  current.value = { ...item }
  messages.value = []
  messagesError.value = false
  profile.value = null
  unreadMap.value = { ...unreadMap.value, [item.id]: 0 }
  await loadMessages()
  if (item.status === 2 || item.status === 3 || item.status === 4) {
    loadProfile(item.id)
  }
}

async function loadMessages() {
  if (!current.value) {
    return
  }
  messagesError.value = false
  try {
    const data = await listSessionMessages(current.value.id, { page: 1, size: 100 })
    messages.value = (data && data.records) || []
    scrollToBottom()
  } catch (e) {
    messagesError.value = true
    messages.value = []
  }
}

async function loadProfile(sessionId) {
  profileLoading.value = true
  try {
    const data = await getSessionUserProfile(sessionId)
    profile.value = data || null
  } catch (e) {
    profile.value = null
  } finally {
    profileLoading.value = false
  }
}

async function handleAccept() {
  if (!current.value) {
    return
  }
  try {
    await acceptSession(current.value.id)
    ElMessage.success('会话接入成功')
    current.value = { ...current.value, status: 2 }
    activeTab.value = 'serving'
    page.value = 1
    await loadSessions()
    await loadMessages()
    await loadProfile(current.value.id)
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

async function handleClose() {
  if (!current.value) {
    return
  }
  try {
    await ElMessageBox.confirm('确定结束当前会话吗？结束后用户将收到评价邀请。', '结束会话', {
      confirmButtonText: '结束',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await closeSession(current.value.id)
    ElMessage.success('会话已结束')
    current.value = null
    messages.value = []
    profile.value = null
    await loadSessions()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (msgListRef.value) {
      msgListRef.value.scrollTop = msgListRef.value.scrollHeight
    }
  })
}

function handleSend() {
  if (!current.value) {
    return
  }
  if (current.value.status !== 2) {
    ElMessage.warning('请先接入会话')
    return
  }
  const content = inputText.value.trim()
  if (!content) {
    ElMessage.warning('请输入回复内容')
    return
  }
  sending.value = true
  const ok = publish('/app/chat.send', { sessionId: current.value.id, content, type: 1 })
  sending.value = false
  if (!ok) {
    ElMessage.warning('实时连接未建立，请稍后重试')
    return
  }
  messages.value.push({
    localId: `local-${Date.now()}`,
    sessionId: current.value.id,
    senderType: 3,
    contentType: 1,
    content,
    createTime: dayjs().format('YYYY-MM-DD HH:mm:ss'),
    pending: true
  })
  inputText.value = ''
  scrollToBottom()
}

async function openQuickDrawer() {
  quickDrawer.value = true
  quickLoading.value = true
  try {
    const data = await listQuickReplies()
    quickReplies.value = data || []
  } catch (e) {
    quickReplies.value = []
  } finally {
    quickLoading.value = false
  }
}

function insertQuickReply(reply) {
  const content = reply.content || ''
  inputText.value = inputText.value ? `${inputText.value}\n${content}` : content
  quickDrawer.value = false
}

async function handleKnowledgeSearch() {
  knowledgeLoading.value = true
  try {
    const data = await searchAgentKnowledge(knowledgeKeyword.value.trim())
    knowledgeResults.value = data || []
  } catch (e) {
    knowledgeResults.value = []
  } finally {
    knowledgeLoading.value = false
  }
}

function insertKnowledge(item) {
  const content = item.answer || item.question || ''
  inputText.value = inputText.value ? `${inputText.value}\n${content}` : content
}

function handleAgentMessage(payload) {
  const sessionId = payload.sessionId
  if (!sessionId) {
    return
  }
  if (current.value && current.value.id === sessionId) {
    if (payload.senderType === 3) {
      const pendingIndex = messages.value.findIndex(
        (msg) => msg.pending && msg.senderType === 3 && msg.content === payload.content
      )
      if (pendingIndex >= 0) {
        messages.value.splice(pendingIndex, 1, payload)
        scrollToBottom()
        return
      }
    }
    if (payload.id && messages.value.some((msg) => msg.id === payload.id)) {
      return
    }
    messages.value.push(payload)
    scrollToBottom()
    return
  }
  unreadMap.value = {
    ...unreadMap.value,
    [sessionId]: (unreadMap.value[sessionId] || 0) + 1
  }
  loadSessions({ silent: true })
}

function setupWebSocket() {
  connect(userStore.token, {
    onConnect: () => {
      subscriptions.push(
        subscribeTopic('/topic/agent/new-session', (frame) => {
          let payload = null
          try {
            payload = JSON.parse(frame.body)
          } catch (e) {
            payload = null
          }
          ElNotification({
            title: '新会话提醒',
            message: (payload && (payload.realName || payload.username)) ? `${payload.realName || payload.username} 正在等待接入` : '有新的用户请求人工服务',
            type: 'warning',
            duration: 6000
          })
          if (activeTab.value === 'waiting') {
            loadSessions({ silent: true })
          }
        })
      )
      if (userStore.userInfo && userStore.userInfo.id) {
        subscriptions.push(
          subscribeTopic(`/topic/agent/${userStore.userInfo.id}/message`, (frame) => {
            try {
              handleAgentMessage(JSON.parse(frame.body))
            } catch (e) {
              /* 忽略非法消息体 */
            }
          })
        )
      }
    },
    onDisconnect: () => {},
    onError: (message) => {
      ElMessage.warning(message || '实时连接异常')
    }
  })
}

onMounted(async () => {
  setupWebSocket()
  await loadSessions()
  await sendHeartbeat()
  pollTimer = setInterval(() => {
    loadSessions({ silent: true })
    sendHeartbeat()
  }, 30000)
})

onBeforeUnmount(() => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
  subscriptions.forEach((unsubscribe) => unsubscribe())
  subscriptions = []
  disconnect()
})
</script>

<style scoped>
.workbench {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 100px);
  gap: 12px;
}

.wb-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  background: #ffffff;
  border: 1px solid var(--ec-border);
  border-radius: var(--ec-radius);
  box-shadow: var(--ec-shadow);
}

.wb-head-left,
.wb-head-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.wb-title {
  font-size: 1.1rem;
  font-weight: 600;
}

.online-tip {
  color: var(--ec-text-light);
  font-size: 0.9rem;
}

.status-label {
  color: var(--ec-text-light);
  font-size: 0.9rem;
}

.wb-body {
  display: flex;
  flex: 1;
  min-height: 0;
  gap: 12px;
}

.wb-left,
.wb-center,
.wb-right {
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: #ffffff;
  border: 1px solid var(--ec-border);
  border-radius: var(--ec-radius);
  box-shadow: var(--ec-shadow);
}

.wb-left {
  width: 280px;
  flex-shrink: 0;
}

.wb-center {
  flex: 1;
  min-width: 0;
}

.wb-right {
  width: 320px;
  flex-shrink: 0;
  padding: 0 12px 12px;
}

.session-tabs {
  padding: 0 12px;
}

.session-tabs :deep(.el-tabs__header) {
  margin-bottom: 0;
}

.left-tools {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 12px;
  border-bottom: 1px solid var(--ec-border);
  font-size: 0.85rem;
}

.session-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.session-item {
  padding: 10px 12px;
  border-bottom: 1px solid var(--ec-border);
  cursor: pointer;
  transition: background 0.2s;
}

.session-item:hover {
  background: var(--ec-primary-soft);
}

.session-item.active {
  background: var(--ec-primary-light);
  border-left: 3px solid var(--ec-primary);
}

.session-item.timeout .session-name {
  color: var(--ec-danger);
}

.session-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.session-name {
  font-weight: 600;
  font-size: 0.95rem;
}

.session-msg {
  margin: 4px 0;
  font-size: 0.85rem;
  color: var(--ec-text-light);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 0.78rem;
  color: var(--ec-text-light);
}

.wait-text {
  color: var(--ec-warning);
}

.transfer-reason {
  margin-top: 4px;
  font-size: 0.75rem;
  color: var(--ec-danger);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.left-pager {
  display: flex;
  justify-content: center;
  padding: 6px 0;
  border-top: 1px solid var(--ec-border);
}

.chat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  border-bottom: 1px solid var(--ec-border);
  gap: 12px;
}

.chat-user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.chat-user-name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
}

.chat-user-no {
  font-size: 0.78rem;
  color: var(--ec-text-light);
}

.chat-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.msg-alert {
  margin: 8px 16px 0;
}

.msg-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px;
  background: var(--ec-bg);
}

.sys-msg {
  text-align: center;
  margin: 8px 0;
}

.sys-msg span {
  display: inline-block;
  padding: 4px 12px;
  font-size: 0.78rem;
  color: var(--ec-text-light);
  background: rgba(0, 0, 0, 0.05);
  border-radius: 12px;
}

.msg-row {
  display: flex;
  margin-bottom: 12px;
}

.msg-row.mine {
  justify-content: flex-end;
}

.bubble {
  max-width: 70%;
  padding: 8px 12px;
  border-radius: 10px;
  background: #ffffff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.msg-row.mine .bubble {
  background: var(--ec-primary);
  color: #ffffff;
}

.bubble-meta {
  display: flex;
  gap: 10px;
  font-size: 0.72rem;
  opacity: 0.7;
  margin-bottom: 4px;
}

.bubble-content {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
}

.chat-input {
  padding: 10px 16px;
  border-top: 1px solid var(--ec-border);
}

.input-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
  font-size: 0.8rem;
}

.center-empty {
  flex: 1;
}

.right-tabs {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.right-tabs :deep(.el-tabs__header) {
  margin-bottom: 8px;
}

.right-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.profile-panel,
.knowledge-panel {
  height: 100%;
}

.profile-block {
  margin-bottom: 14px;
}

.block-title {
  font-weight: 600;
  font-size: 0.9rem;
  margin-bottom: 8px;
  padding-left: 8px;
  border-left: 3px solid var(--ec-primary);
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.summary-text {
  padding: 8px 10px;
  font-size: 0.85rem;
  line-height: 1.6;
  color: var(--ec-text-light);
  background: var(--ec-primary-soft);
  border-radius: 8px;
}

.record-item {
  padding: 8px 0;
  border-bottom: 1px dashed var(--ec-border);
  font-size: 0.85rem;
}

.record-head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 4px;
}

.record-body {
  color: var(--ec-text-light);
}

.knowledge-search {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.knowledge-result {
  height: calc(100% - 48px);
  overflow-y: auto;
}

.knowledge-item {
  padding: 10px;
  margin-bottom: 10px;
  border: 1px solid var(--ec-border);
  border-radius: 8px;
}

.knowledge-question {
  font-weight: 600;
  font-size: 0.9rem;
  margin-bottom: 6px;
}

.knowledge-answer {
  font-size: 0.82rem;
  color: var(--ec-text-light);
  line-height: 1.6;
  margin-bottom: 6px;
  white-space: pre-wrap;
}

.quick-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.quick-item {
  padding: 12px;
  border: 1px solid var(--ec-border);
  border-radius: 8px;
}

.quick-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.quick-title {
  font-weight: 600;
  font-size: 0.95rem;
}

.quick-content {
  font-size: 0.85rem;
  color: var(--ec-text-light);
  line-height: 1.6;
  margin-bottom: 6px;
  white-space: pre-wrap;
}
</style>
