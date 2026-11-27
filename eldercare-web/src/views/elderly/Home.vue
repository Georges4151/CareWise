<template>
  <div class="home-page">
    <section class="hero">
      <h1 class="hero-title">您好，我是您的养老小助手</h1>
      <p class="hero-sub">养老政策、健康照护、饮食建议，用大白话问我就行。</p>

      <div class="search-row">
        <el-input
          v-model="keyword"
          size="large"
          placeholder="例如：高龄老人每月能领多少补贴？"
          clearable
          @keyup.enter="ask"
        >
          <template #prefix>
            <el-icon :size="22"><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" size="large" class="ask-btn" @click="ask">
          <el-icon><ChatDotRound /></el-icon>
          <span>问一问</span>
        </el-button>
      </div>

      <div v-if="hotQuestions.length" class="hot-questions">
        <span class="hot-label">大家都在问：</span>
        <el-button
          v-for="item in hotQuestions"
          :key="item.question"
          plain
          class="hot-btn"
          @click="askQuestion(item.question)"
        >
          {{ item.question }}
        </el-button>
      </div>
    </section>

    <section class="quick-grid">
      <div
        v-for="item in quickEntries"
        :key="item.path"
        class="quick-card ec-card"
        @click="router.push(item.path)"
      >
        <div class="quick-icon">
          <el-icon :size="30"><component :is="item.icon" /></el-icon>
        </div>
        <div class="quick-text">
          <div class="quick-title">{{ item.title }}</div>
          <div class="quick-desc">{{ item.desc }}</div>
        </div>
      </div>
    </section>

    <section class="lower-grid">
      <div class="ec-card list-card">
        <div class="card-head">
          <h3>
            <el-icon><Document /></el-icon>
            最新政策
          </h3>
          <el-button link type="primary" @click="router.push('/policy')">查看全部 ›</el-button>
        </div>
        <el-empty v-if="!latestPolicies.length" description="暂时没有最新政策" :image-size="70" />
        <div
          v-for="item in latestPolicies"
          :key="item.id"
          class="policy-item"
          @click="router.push(`/policy/${item.id}`)"
        >
          <div class="policy-item-title">{{ item.title }}</div>
          <div class="policy-item-meta">
            <span>{{ item.publishOrg || '官方发布' }}</span>
            <span>{{ item.publishDate || '' }}</span>
          </div>
        </div>
      </div>

      <div class="ec-card notice-card" @click="openNotices">
        <div class="notice-icon">
          <el-icon :size="28"><Bell /></el-icon>
        </div>
        <div class="notice-body">
          <div class="notice-title">消息通知</div>
          <div v-if="unread > 0" class="ec-text-light">
            您有 <b class="unread-num">{{ unread }}</b> 条未读消息
          </div>
          <div v-else class="ec-text-light">暂时没有未读消息</div>
        </div>
        <el-badge :value="unread" :hidden="!unread" :max="99" />
        <el-button text type="primary" class="notice-more">查看 ›</el-button>
      </div>
    </section>

    <el-drawer v-model="noticeVisible" title="消息通知" :size="drawerSize">
      <div class="notice-toolbar">
        <el-button :disabled="!hasUnread" @click="readAll">全部标为已读</el-button>
      </div>
      <div v-loading="noticeLoading">
        <el-empty v-if="!notices.length" description="暂时没有消息" :image-size="80" />
        <div v-else class="notice-list">
          <div
            v-for="item in notices"
            :key="item.id"
            class="notice-item"
            :class="{ unread: !item.read }"
            @click="readNotice(item)"
          >
            <div class="notice-item-head">
              <span class="notice-item-title">{{ item.title }}</span>
              <el-tag v-if="!item.read" type="danger" effect="plain" size="small">未读</el-tag>
            </div>
            <div class="notice-content">{{ item.content }}</div>
            <div class="ec-text-light notice-time">{{ formatTime(item.publishTime) }}</div>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'
import { listHotQuestions } from '@/api/chat'
import { listLatestPolicies } from '@/api/policy'
import { listNotices, markNoticeRead, markAllNoticesRead } from '@/api/notice'
import { useAppStore } from '@/store/app'

const router = useRouter()
const appStore = useAppStore()

const isNarrow = typeof window !== 'undefined' && window.innerWidth < 768
const drawerSize = isNarrow ? '92%' : '440px'

const keyword = ref('')
const hotQuestions = ref([])
const latestPolicies = ref([])

const noticeVisible = ref(false)
const noticeLoading = ref(false)
const notices = ref([])

const unread = computed(() => appStore.elderlyUnread)
const hasUnread = computed(() => notices.value.some((item) => !item.read) || unread.value > 0)

const quickEntries = [
  { path: '/chat', title: '智能问答', desc: '有事直接问小助手', icon: 'ChatDotRound' },
  { path: '/policy', title: '政策查询', desc: '养老补贴一目了然', icon: 'Document' },
  { path: '/profile/health', title: '健康档案', desc: '体检用药都记下', icon: 'FirstAidKit' },
  { path: '/profile/diet', title: '饮食建议', desc: '忌口口味告诉我', icon: 'Dish' }
]

onMounted(() => {
  loadHotQuestions()
  loadLatestPolicies()
  appStore.refreshUnread()
})

async function loadHotQuestions() {
  try {
    const data = await listHotQuestions(8)
    hotQuestions.value = data || []
  } catch (e) {
    hotQuestions.value = []
  }
}

async function loadLatestPolicies() {
  try {
    const data = await listLatestPolicies(5)
    latestPolicies.value = data || []
  } catch (e) {
    latestPolicies.value = []
  }
}

function ask() {
  const text = keyword.value.trim()
  if (!text) {
    ElMessage.warning('请先输入您想问的问题')
    return
  }
  askQuestion(text)
}

function askQuestion(question) {
  router.push({ path: '/chat', query: { question } })
}

async function openNotices() {
  noticeVisible.value = true
  noticeLoading.value = true
  try {
    const res = await listNotices({ page: 1, size: 10 })
    notices.value = (res && res.records) || []
  } catch (e) {
    notices.value = []
  } finally {
    noticeLoading.value = false
  }
}

async function readNotice(item) {
  if (item.read) {
    return
  }
  try {
    await markNoticeRead(item.id)
    item.read = true
    appStore.refreshUnread()
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}

async function readAll() {
  try {
    await markAllNoticesRead()
    notices.value = notices.value.map((item) => ({ ...item, read: true }))
    appStore.refreshUnread()
    ElMessage.success('已全部标为已读')
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}

function formatTime(value) {
  if (!value) {
    return ''
  }
  const d = dayjs(value)
  return d.isValid() ? d.format('YYYY-MM-DD HH:mm') : String(value)
}
</script>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.hero {
  padding: 30px 28px;
  border-radius: 14px;
  background: linear-gradient(135deg, #2f7d5d 0%, #3f9570 55%, #5aa985 100%);
  color: #fff;
  box-shadow: var(--ec-shadow);
}

.hero-title {
  font-size: 1.6rem;
  font-weight: 700;
  margin-bottom: 8px;
}

.hero-sub {
  font-size: 1.05rem;
  opacity: 0.92;
  margin-bottom: 20px;
}

.search-row {
  display: flex;
  gap: 12px;
  background: #fff;
  padding: 8px;
  border-radius: 12px;
}

.search-row .el-input {
  flex: 1;
}

.ask-btn {
  min-width: 128px;
}

.hot-questions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
}

.hot-label {
  opacity: 0.9;
}

.hot-btn {
  background: rgba(255, 255, 255, 0.92);
  border-color: transparent;
  color: var(--ec-primary-dark);
  max-width: 100%;
  height: auto;
  min-height: 44px;
  padding: 6px 16px;
  white-space: normal;
  line-height: 1.4;
  text-align: left;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.quick-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px;
  cursor: pointer;
  transition: transform 0.15s, box-shadow 0.15s;
}

.quick-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(47, 125, 93, 0.16);
}

.quick-icon {
  flex: none;
  width: 54px;
  height: 54px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--ec-primary-light);
  color: var(--ec-primary-dark);
}

.quick-title {
  font-size: 1.08rem;
  font-weight: 600;
  margin-bottom: 4px;
}

.quick-desc {
  color: var(--ec-text-light);
  font-size: 0.92rem;
}

.lower-grid {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 14px;
  align-items: start;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.card-head h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 1.1rem;
  color: var(--ec-primary-dark);
}

.policy-item {
  padding: 12px 0;
  border-bottom: 1px dashed var(--ec-border);
  cursor: pointer;
}

.policy-item:last-child {
  border-bottom: none;
}

.policy-item-title {
  font-size: 1.02rem;
  font-weight: 600;
  margin-bottom: 6px;
  color: var(--ec-text);
}

.policy-item:hover .policy-item-title {
  color: var(--ec-primary);
}

.policy-item-meta {
  display: flex;
  gap: 16px;
  color: var(--ec-text-light);
  font-size: 0.88rem;
}

.notice-card {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  min-height: 120px;
}

.notice-icon {
  flex: none;
  width: 52px;
  height: 52px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--ec-primary-light);
  color: var(--ec-primary-dark);
}

.notice-body {
  flex: 1;
  min-width: 0;
}

.notice-title {
  font-size: 1.06rem;
  font-weight: 600;
  margin-bottom: 6px;
}

.unread-num {
  color: var(--ec-danger);
  font-size: 1.1rem;
}

.notice-more {
  flex: none;
}

.notice-toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}

.notice-item {
  padding: 12px 14px;
  border: 1px solid var(--ec-border);
  border-radius: 10px;
  margin-bottom: 10px;
  cursor: pointer;
}

.notice-item.unread {
  border-color: #f0c9c4;
  background: #fff8f7;
}

.notice-item-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.notice-item-title {
  font-weight: 600;
}

.notice-content {
  color: var(--ec-text);
  line-height: 1.6;
  margin-bottom: 6px;
  white-space: pre-wrap;
  word-break: break-word;
}

.notice-time {
  font-size: 0.86rem;
}

@media (max-width: 900px) {
  .quick-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .lower-grid {
    grid-template-columns: 1fr;
  }

  .search-row {
    flex-direction: column;
  }

  .ask-btn {
    width: 100%;
  }
}

@media (max-width: 520px) {
  .hero {
    padding: 22px 18px;
  }

  .hero-title {
    font-size: 1.3rem;
  }

  .quick-grid {
    grid-template-columns: 1fr;
  }
}
</style>
