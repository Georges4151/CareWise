<template>
  <el-config-provider size="large">
    <div class="elderly-app elderly-shell">
      <header class="elderly-header">
        <div class="brand" @click="router.push('/home')">
          <el-icon :size="28"><HomeFilled /></el-icon>
          <span class="brand-text">居家养老智能咨询客服系统</span>
        </div>

        <el-menu
          class="elderly-menu"
          mode="horizontal"
          router
          :default-active="activeMenu"
          :ellipsis="false"
        >
          <el-menu-item index="/home">首页</el-menu-item>
          <el-menu-item index="/chat">智能问答</el-menu-item>
          <el-menu-item index="/policy">政策资讯</el-menu-item>
          <el-menu-item index="/profile/health">健康档案</el-menu-item>
          <el-menu-item index="/mine">我的</el-menu-item>
        </el-menu>

        <div class="header-actions">
          <el-button text class="action-btn" @click="appStore.toggleFont()">
            <el-icon><EditPen /></el-icon>
            <span>{{ appStore.fontLarge ? '标准字号' : '放大字号' }}</span>
          </el-button>

          <el-badge :value="appStore.elderlyUnread" :hidden="!appStore.elderlyUnread" :max="99">
            <el-button text class="action-btn" @click="router.push('/mine')">
              <el-icon><Bell /></el-icon>
              <span>消息</span>
            </el-button>
          </el-badge>

          <el-dropdown trigger="click" @command="handleCommand">
            <el-button text class="action-btn">
              <el-icon><User /></el-icon>
              <span>{{ userStore.displayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="mine">我的</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="elderly-main">
        <router-view />
      </main>
    </div>
  </el-config-provider>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useAppStore } from '@/store/app'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const userStore = useUserStore()

const activeMenu = computed(() => {
  const path = route.path
  if (path.startsWith('/chat')) {
    return '/chat'
  }
  if (path.startsWith('/policy')) {
    return '/policy'
  }
  if (path.startsWith('/profile')) {
    return '/profile/health'
  }
  if (path.startsWith('/mine')) {
    return '/mine'
  }
  return '/home'
})

let timer = null

onMounted(() => {
  appStore.applyFontClass()
  appStore.refreshUnread()
  timer = window.setInterval(() => appStore.refreshUnread(), 60000)
})

onBeforeUnmount(() => {
  if (timer) {
    window.clearInterval(timer)
  }
})

async function handleCommand(command) {
  if (command === 'mine') {
    router.push('/mine')
    return
  }
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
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
}
</script>

<style scoped>
.elderly-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--ec-bg);
}

.elderly-header {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 0 24px;
  background: var(--ec-card-bg);
  border-bottom: 3px solid var(--ec-primary);
  box-shadow: var(--ec-shadow);
  position: sticky;
  top: 0;
  z-index: 10;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--ec-primary);
  font-weight: 700;
  font-size: 1.15rem;
  cursor: pointer;
  white-space: nowrap;
}

.elderly-menu {
  flex: 1;
  border-bottom: none;
  min-width: 0;
}

.elderly-menu :deep(.el-menu-item) {
  font-size: 1.02rem;
  padding: 0 18px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}

.action-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--ec-text);
}

.elderly-main {
  flex: 1;
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px 24px 40px;
}

@media (max-width: 900px) {
  .elderly-header {
    flex-wrap: wrap;
    gap: 8px;
    padding: 8px 12px;
  }

  .brand-text {
    font-size: 1rem;
  }

  .elderly-menu {
    order: 3;
    flex-basis: 100%;
  }

  .elderly-main {
    padding: 12px;
  }
}
</style>
