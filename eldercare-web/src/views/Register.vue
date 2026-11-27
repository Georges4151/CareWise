<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-head">
        <h1>老人注册</h1>
        <p>使用手机号注册，注册后即可使用智能问答与养老政策咨询。</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入 11 位手机号" maxlength="11" clearable prefix-icon="Iphone" />
        </el-form-item>

        <el-form-item label="验证码" prop="code">
          <div class="code-row">
            <el-input v-model="form.code" placeholder="请输入验证码" maxlength="6" prefix-icon="Message" />
            <el-button class="code-btn" :disabled="counting" :loading="sending" @click="handleSendCode">
              {{ counting ? `${countdown}s 后重发` : '获取验证码' }}
            </el-button>
          </div>
          <div v-if="mockCode" class="mock-tip">演示环境验证码：{{ mockCode }}</div>
        </el-form-item>

        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="请输入真实姓名" maxlength="20" clearable prefix-icon="User" />
        </el-form-item>

        <el-form-item label="设置密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="6-32 位密码" show-password prefix-icon="Lock" />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            show-password
            prefix-icon="Lock"
            @keyup.enter="submit"
          />
        </el-form-item>

        <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="submit">
          注 册
        </el-button>
      </el-form>

      <div class="auth-links">
        <el-button link type="primary" @click="router.push('/login')">已有账号？返回登录</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register, sendSmsCode } from '@/api/auth'

const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const sending = ref(false)
const counting = ref(false)
const countdown = ref(0)
const mockCode = ref('')
let timer = null

const form = reactive({
  phone: '',
  code: '',
  realName: '',
  password: '',
  confirmPassword: ''
})

const rules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  code: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { pattern: /^\d{6}$/, message: '验证码为 6 位数字', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  password: [
    { required: true, message: '请设置密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需在 6-32 位之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== form.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

onBeforeUnmount(() => {
  if (timer) {
    window.clearInterval(timer)
  }
})

function startCountdown() {
  counting.value = true
  countdown.value = 60
  timer = window.setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) {
      window.clearInterval(timer)
      timer = null
      counting.value = false
    }
  }, 1000)
}

async function handleSendCode() {
  const valid = await formRef.value.validateField('phone').catch(() => false)
  if (!valid) {
    return
  }
  sending.value = true
  try {
    const data = await sendSmsCode(form.phone)
    mockCode.value = (data && data.code) || '123456'
    ElMessage.success(`验证码已发送，演示验证码：${mockCode.value}`)
    startCountdown()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    sending.value = false
  }
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  if (mockCode.value && form.code !== mockCode.value) {
    ElMessage.warning('验证码不正确，请重新输入')
    return
  }

  loading.value = true
  try {
    await register({
      username: form.phone.trim(),
      password: form.password,
      realName: form.realName.trim(),
      phone: form.phone.trim()
    })
    ElMessage.success('注册成功，请使用手机号登录')
    router.replace({ path: '/login', query: { username: form.phone.trim() } })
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
  width: 520px;
  max-width: 100%;
  background: #ffffff;
  border-radius: 16px;
  box-shadow: 0 18px 50px rgba(31, 61, 49, 0.15);
  padding: 36px 40px 24px;
}

.auth-head {
  margin-bottom: 20px;
}

.auth-head h1 {
  font-size: 1.5rem;
  color: var(--ec-primary);
  margin-bottom: 8px;
}

.auth-head p {
  color: var(--ec-text-light);
  line-height: 1.6;
}

.code-row {
  display: flex;
  gap: 10px;
  width: 100%;
}

.code-btn {
  flex: 0 0 130px;
  min-height: 44px;
}

.mock-tip {
  font-size: 0.85rem;
  color: var(--ec-primary);
  margin-top: 6px;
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
  margin-top: 12px;
}
</style>
