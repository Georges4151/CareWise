<template>
  <div class="mine-page">
    <el-card class="ec-card profile-card" shadow="never">
      <div class="profile-row">
        <el-avatar :size="76" :src="user.avatar || undefined" class="avatar">
          {{ avatarText }}
        </el-avatar>
        <div class="profile-info">
          <div class="profile-name">{{ user.realName || user.username || '未登录' }}</div>
          <div class="ec-text-light">{{ maskedPhone }}</div>
          <el-tag effect="plain" size="small">{{ roleText }}</el-tag>
        </div>
        <el-button type="primary" plain class="profile-action" @click="router.push('/profile/health')">
          <el-icon><EditPen /></el-icon>
          <span>完善档案</span>
        </el-button>
      </div>
    </el-card>

    <el-card class="ec-card section" shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="我的收藏" name="favorites">
          <div v-loading="favLoading" class="tab-body">
            <el-empty v-if="!favorites.length" description="还没有收藏的政策" :image-size="80" />
            <div v-for="item in favorites" :key="item.policyId" class="mine-item">
              <div class="item-main" @click="router.push(`/policy/${item.policyId}`)">
                <div class="item-title">{{ item.title }}</div>
                <div class="ec-text-light item-desc">{{ item.summary || '点击查看政策详情' }}</div>
                <div class="ec-text-light item-time">
                  收藏于 {{ formatTime(item.favoriteTime) }}
                  <span v-if="item.publishDate">｜发布于 {{ item.publishDate }}</span>
                </div>
              </div>
              <el-button type="warning" plain @click.stop="removeFavorite(item)">取消收藏</el-button>
            </div>
            <div v-if="favTotal > favSize" class="ec-pager">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="favTotal"
                :page-size="favSize"
                :current-page="favPage"
                @current-change="loadFavorites"
              />
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="浏览记录" name="history">
          <div class="ec-toolbar">
            <span class="ec-text-light">最近看过的政策</span>
            <div class="ec-toolbar-spacer"></div>
            <el-button :disabled="!history.length" @click="clearHistory">
              <el-icon><Delete /></el-icon>
              <span>清空浏览记录</span>
            </el-button>
          </div>
          <div v-loading="historyLoading" class="tab-body">
            <el-empty v-if="!history.length" description="还没有浏览记录" :image-size="80" />
            <div
              v-for="item in history"
              :key="item.policyId"
              class="mine-item"
              @click="router.push(`/policy/${item.policyId}`)"
            >
              <div class="item-main">
                <div class="item-title">{{ item.title }}</div>
                <div class="ec-text-light item-desc">{{ item.summary || '点击查看政策详情' }}</div>
                <div class="ec-text-light item-time">浏览于 {{ formatTime(item.readTime) }}</div>
              </div>
              <el-icon class="item-arrow"><ArrowRight /></el-icon>
            </div>
            <div v-if="historyTotal > historySize" class="ec-pager">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="historyTotal"
                :page-size="historySize"
                :current-page="historyPage"
                @current-change="loadHistory"
              />
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="我的咨询" name="sessions">
          <div v-loading="sessionLoading" class="tab-body">
            <el-empty v-if="!sessions.length" description="还没有咨询记录" :image-size="80" />
            <div v-for="item in sessions" :key="item.id" class="mine-item">
              <div class="item-main" @click="router.push(`/chat/${item.id}`)">
                <div class="item-title">
                  会话 {{ item.sessionNo }}
                  <el-tag size="small" effect="plain">{{ sessionStatusText(item.status) }}</el-tag>
                </div>
                <div class="ec-text-light item-desc">{{ item.lastMessage || '暂无消息' }}</div>
                <div class="ec-text-light item-time">
                  {{ formatTime(item.lastMessageTime || item.createTime) }}
                </div>
              </div>
              <el-button type="primary" plain @click.stop="router.push(`/chat/${item.id}`)">
                继续咨询
              </el-button>
            </div>
            <div v-if="sessionTotal > sessionSize" class="ec-pager">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="sessionTotal"
                :page-size="sessionSize"
                :current-page="sessionPage"
                @current-change="loadSessions"
              />
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-card class="ec-card section" shadow="never">
      <div class="setting-row">
        <div class="setting-text">
          <div class="setting-title">大字模式</div>
          <div class="ec-text-light">打开后整个页面文字会变大，看起来更清楚</div>
        </div>
        <el-switch
          :model-value="appStore.fontLarge"
          size="large"
          active-text="已开启"
          inactive-text="已关闭"
          @change="appStore.toggleFont()"
        />
      </div>
      <el-divider />
      <div class="setting-row">
        <div class="setting-text">
          <div class="setting-title">退出登录</div>
          <div class="ec-text-light">退出后需要重新输入账号密码</div>
        </div>
        <el-button type="danger" plain @click="handleLogout">
          <el-icon><SwitchButton /></el-icon>
          <span>退出登录</span>
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import { getProfileMe } from '@/api/profile'
import {
  listFavoritePolicies,
  unfavoritePolicy,
  listPolicyHistory,
  clearPolicyHistory
} from '@/api/policy'
import { listSessions } from '@/api/chat'
import { useAppStore } from '@/store/app'
import { useUserStore } from '@/store/user'

const router = useRouter()
const appStore = useAppStore()
const userStore = useUserStore()

const user = ref({ ...(userStore.userInfo || {}) })
const activeTab = ref('favorites')

const favorites = ref([])
const favTotal = ref(0)
const favPage = ref(1)
const favSize = 5
const favLoading = ref(false)

const history = ref([])
const historyTotal = ref(0)
const historyPage = ref(1)
const historySize = 5
const historyLoading = ref(false)

const sessions = ref([])
const sessionTotal = ref(0)
const sessionPage = ref(1)
const sessionSize = 5
const sessionLoading = ref(false)

const avatarText = computed(() => {
  const name = user.value.realName || user.value.username || '老'
  return String(name).slice(0, 1)
})

const maskedPhone = computed(() => {
  const phone = user.value.phone
  if (!phone) {
    return '还没有填写手机号'
  }
  return String(phone).replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2')
})

const roleText = computed(() => {
  const map = { ELDERLY: '老人用户', AGENT: '客服人员', ADMIN: '管理员' }
  return map[user.value.roleCode] || '用户'
})

onMounted(() => {
  loadProfile()
  loadFavorites(1)
  loadHistory(1)
  loadSessions(1)
})

async function loadProfile() {
  try {
    const data = await getProfileMe()
    if (data && data.user) {
      user.value = { ...(user.value || {}), ...data.user }
      userStore.setUser({ ...(userStore.userInfo || {}), ...data.user })
    }
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}

async function loadFavorites(page = 1) {
  favPage.value = page
  favLoading.value = true
  try {
    const res = await listFavoritePolicies({ page, size: favSize })
    favorites.value = (res && res.records) || []
    favTotal.value = Number(res && res.total) || 0
  } catch (e) {
    favorites.value = []
    favTotal.value = 0
  } finally {
    favLoading.value = false
  }
}

async function removeFavorite(item) {
  try {
    await unfavoritePolicy(item.policyId)
    ElMessage.success('已取消收藏')
    loadFavorites(favPage.value)
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}

async function loadHistory(page = 1) {
  historyPage.value = page
  historyLoading.value = true
  try {
    const res = await listPolicyHistory({ page, size: historySize })
    history.value = (res && res.records) || []
    historyTotal.value = Number(res && res.total) || 0
  } catch (e) {
    history.value = []
    historyTotal.value = 0
  } finally {
    historyLoading.value = false
  }
}

async function clearHistory() {
  try {
    await ElMessageBox.confirm('确定要清空所有浏览记录吗？清空后不能恢复。', '清空浏览记录', {
      confirmButtonText: '清空',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await clearPolicyHistory()
    ElMessage.success('浏览记录已清空')
    loadHistory(1)
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}

async function loadSessions(page = 1) {
  sessionPage.value = page
  sessionLoading.value = true
  try {
    const res = await listSessions({ page, size: sessionSize })
    sessions.value = (res && res.records) || []
    sessionTotal.value = Number(res && res.total) || 0
  } catch (e) {
    sessions.value = []
    sessionTotal.value = 0
  } finally {
    sessionLoading.value = false
  }
}

function sessionStatusText(status) {
  const map = { 0: '排队中', 1: 'AI 进行中', 2: '人工进行中', 3: '已结束', 4: '已超时' }
  return map[status] || '未知状态'
}

function formatTime(value) {
  if (!value) {
    return '—'
  }
  const d = dayjs(value)
  return d.isValid() ? d.format('YYYY-MM-DD HH:mm') : String(value)
}

async function handleLogout() {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await userStore.logout()
  router.replace('/login')
}
</script>

<style scoped>
.mine-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.profile-card {
  padding: 22px 24px;
}

.profile-row {
  display: flex;
  align-items: center;
  gap: 18px;
  flex-wrap: wrap;
}

.avatar {
  flex: none;
  background: var(--ec-primary);
  color: #fff;
  font-size: 1.6rem;
  font-weight: 600;
}

.profile-info {
  flex: 1;
  min-width: 160px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  align-items: flex-start;
}

.profile-name {
  font-size: 1.35rem;
  font-weight: 700;
  color: var(--ec-text);
}

.profile-action {
  flex: none;
}

.section {
  padding: 18px 20px;
}

.tab-body {
  min-height: 120px;
}

.mine-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 14px 4px;
  border-bottom: 1px dashed var(--ec-border);
  cursor: pointer;
}

.mine-item:last-of-type {
  border-bottom: none;
}

.item-main {
  flex: 1;
  min-width: 0;
  cursor: pointer;
}

.item-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 1.05rem;
  font-weight: 600;
  margin-bottom: 6px;
  color: var(--ec-text);
}

.item-main:hover .item-title {
  color: var(--ec-primary);
}

.item-desc {
  line-height: 1.6;
  margin-bottom: 4px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.item-time {
  font-size: 0.88rem;
}

.item-arrow {
  flex: none;
  color: var(--ec-text-light);
}

.setting-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 8px 0;
}

.setting-title {
  font-size: 1.05rem;
  font-weight: 600;
  margin-bottom: 4px;
}

@media (max-width: 600px) {
  .mine-item {
    flex-direction: column;
    align-items: stretch;
  }

  .mine-item .el-button {
    width: 100%;
  }

  .profile-action {
    width: 100%;
  }
}
</style>
