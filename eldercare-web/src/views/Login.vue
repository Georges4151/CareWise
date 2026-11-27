<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-intro">
        <el-icon :size="46"><HomeFilled /></el-icon>
        <h1>居家养老智能咨询客服系统</h1>
        <p>政策咨询、健康养老、饮食建议，一句话就能问明白。</p>
        <ul>
          <li>智能问答，随问随答</li>
          <li>养老政策，通俗解读</li>
          <li>需要人工？一键转客服</li>
        </ul>
      </div>

      <div class="auth-form">
        <h2>登录</h2>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent>
          <el-form-item label="账号 / 手机号" prop="username">
            <el-input v-model="form.username" placeholder="请输入账号或手机号" clearable prefix-icon="User" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              show-password
              prefix-icon="Lock"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form>

        <div class="auth-links">
          <el-button link type="primary" @click="router.push('/register')">没有账号？老人注册</el-button>
        </div>

        <el-divider content-position="left">演示账号（密码均为 123456）</el-divider>
        <div class="demo-list">
          <el-button v-for="item in demoAccounts" :key="item.username" plain class="demo-item" @click="fillDemo(item)">
            <span class="demo-role">{{ item.label }}</span>
            <span>{{ item.username }}</span>
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { homePathByRole } from '@/router'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const demoAccounts = [
  { label: '老人', username: '13800000001' },
  { label: '客服', username: 'kf001' },
  { label: '管理员', username: 'admin' }
]

const rules = {
  username: [{ required: true, message: '请输入账号或手机号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

onMounted(() => {
  if (typeof route.query.username === 'string') {
    form.username = route.query.username
  }
})

function fillDemo(item) {
  form.username = item.username
  form.password = '123456'
}

/** 判断回跳地址是否符合角色可访问范围 */
function canAccess(path, role) {
  if (role === 'ADMIN') {
    return path.startsWith('/admin')
  }
  if (role === 'AGENT') {
    return path.startsWith('/agent')
  }
  return !path.startsWith('/admin') && !path.startsWith('/agent')
}

async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  loading.value = true
  try {
    const data = await userStore.login({
      username: form.username.trim(),
      password: form.password
    })
    const roleCode = (data && data.user && data.user.roleCode) || userStore.role
    const home = homePathByRole(roleCode)
    const redirect = route.query.redirect
    if (typeof redirect === 'string' && redirect.startsWith('/') && canAccess(redirect, roleCode)) {
      router.replace(redirect)
    } else {
      router.replace(home)
    }
    ElMessage.success('登录成功，欢迎回来')
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: linear-gradient(135deg, #eaf4ef 0%, #f7faf8 45%, #e3f0e9 100%);
}

.auth-card {
  display: flex;
  width: 920px;
  max-width: 100%;
  min-height: 540px;
  background: #ffffff;
  border-radius: 16px;
  box-shadow: 0 18px 50px rgba(31, 61, 49, 0.15);
  overflow: hidden;
}

.auth-intro {
  flex: 0 0 42%;
  padding: 48px 40px;
  color: #ffffff;
  background: linear-gradient(160deg, #2f7d5d 0%, #1f3d31 100%);
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.auth-intro h1 {
  font-size: 1.5rem;
  line-height: 1.4;
}

.auth-intro p {
  color: #d7e5dd;
  line-height: 1.7;
}

.auth-intro ul {
  margin: 16px 0 0;
  padding-left: 18px;
  line-height: 2;
  color: #eaf4ef;
}

.auth-form {
  flex: 1;
  padding: 44px 44px 32px;
  display: flex;
  flex-direction: column;
}

.auth-form h2 {
  font-size: 1.5rem;
  margin-bottom: 22px;
  color: var(--ec-text);
}

.submit-btn {
  width: 100%;
  min-height: 46px;
  font-size: 1.05rem;
  margin-top: 4px;
}

.auth-links {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}

.demo-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.demo-item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin: 0;
}

.demo-role {
  color: var(--ec-primary);
  font-weight: 600;
}

@media (max-width: 760px) {
  .auth-card {
    flex-direction: column;
  }

  .auth-intro {
    flex: none;
    padding: 28px 24px;
  }

  .auth-form {
    padding: 28px 24px;
  }
}
</style>
