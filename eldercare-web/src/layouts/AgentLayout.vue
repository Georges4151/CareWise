<template>
  <el-container class="agent-shell">
    <el-aside width="220px" class="agent-aside">
      <div class="brand">
        <el-icon :size="24"><Service /></el-icon>
        <span>客服工作台</span>
      </div>

      <el-menu router :default-active="route.path" class="agent-menu">
        <el-menu-item index="/agent/workbench">
          <el-icon><Monitor /></el-icon>
          <span>工作台</span>
        </el-menu-item>
        <el-menu-item index="/agent/evaluations">
          <el-icon><Star /></el-icon>
          <span>评价记录</span>
        </el-menu-item>
        <el-menu-item index="/agent/quick-replies">
          <el-icon><ChatLineSquare /></el-icon>
          <span>快捷话术</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="agent-header">
        <div class="page-title">{{ route.meta.title || '客服工作台' }}</div>

        <div class="header-right">
          <span class="status-label">我的状态</span>
          <el-select v-model="status" style="width: 120px" :loading="statusLoading" @change="handleStatusChange">
            <el-option label="在线" value="online" />
            <el-option label="忙碌" value="busy" />
            <el-option label="离线" value="offline" />
          </el-select>

          <el-dropdown trigger="click" @command="handleCommand">
            <el-button text>
              <el-icon><User /></el-icon>
              <span>{{ userStore.displayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="agent-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { updateAgentStatus } from '@/api/agent'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const status = ref('online')
const statusLoading = ref(false)

async function handleStatusChange(value) {
  statusLoading.value = true
  try {
    await updateAgentStatus(value)
    const text = { online: '在线', busy: '忙碌', offline: '离线' }[value] || value
    ElMessage.success(`已切换为${text}状态`)
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    statusLoading.value = false
  }
}

async function handleCommand(command) {
  if (command !== 'logout') {
    return
  }
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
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
.agent-shell {
  min-height: 100vh;
}

.agent-aside {
  background: #1f3d31;
  color: #ffffff;
  display: flex;
  flex-direction: column;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 60px;
  padding: 0 20px;
  font-size: 1.05rem;
  font-weight: 600;
  color: #ffffff;
  background: rgba(0, 0, 0, 0.15);
}

.agent-menu {
  border-right: none;
  background: transparent;
  flex: 1;
}

.agent-menu :deep(.el-menu-item) {
  color: #d7e5dd;
}

.agent-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: #ffffff;
}

.agent-menu :deep(.el-menu-item.is-active) {
  background: var(--ec-primary);
  color: #ffffff;
}

.agent-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #ffffff;
  border-bottom: 1px solid var(--ec-border);
  box-shadow: var(--ec-shadow);
}

.page-title {
  font-size: 1.15rem;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.status-label {
  color: var(--ec-text-light);
  font-size: 0.95rem;
}

.agent-main {
  background: var(--ec-bg);
  padding: 20px;
}
</style>
