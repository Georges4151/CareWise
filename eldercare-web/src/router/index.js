import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'
import ElderlyLayout from '@/layouts/ElderlyLayout.vue'
import AgentLayout from '@/layouts/AgentLayout.vue'
import AdminLayout from '@/layouts/AdminLayout.vue'

/** 各角色默认首页 */
const ROLE_HOME = {
  ELDERLY: '/home',
  AGENT: '/agent/workbench',
  ADMIN: '/admin/dashboard'
}

export function homePathByRole(role) {
  return ROLE_HOME[role] || '/login'
}

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { public: true, title: '注册' }
  },
  {
    path: '/',
    component: ElderlyLayout,
    redirect: '/home',
    meta: { role: 'ELDERLY' },
    children: [
      {
        path: 'home',
        name: 'ElderlyHome',
        component: () => import('@/views/elderly/Home.vue'),
        meta: { role: 'ELDERLY', title: '首页' }
      },
      {
        path: 'chat',
        name: 'ElderlyChat',
        component: () => import('@/views/elderly/Chat.vue'),
        meta: { role: 'ELDERLY', title: '智能问答' }
      },
      {
        path: 'chat/:sessionId',
        name: 'ElderlyChatDetail',
        component: () => import('@/views/elderly/ChatDetail.vue'),
        meta: { role: 'ELDERLY', title: '会话详情' }
      },
      {
        path: 'policy',
        name: 'ElderlyPolicy',
        component: () => import('@/views/elderly/PolicyList.vue'),
        meta: { role: 'ELDERLY', title: '政策资讯' }
      },
      {
        path: 'policy/:id',
        name: 'ElderlyPolicyDetail',
        component: () => import('@/views/elderly/PolicyDetail.vue'),
        meta: { role: 'ELDERLY', title: '政策详情' }
      },
      {
        path: 'profile/health',
        name: 'ElderlyHealth',
        component: () => import('@/views/elderly/HealthProfile.vue'),
        meta: { role: 'ELDERLY', title: '健康档案' }
      },
      {
        path: 'profile/diet',
        name: 'ElderlyDiet',
        component: () => import('@/views/elderly/DietPreference.vue'),
        meta: { role: 'ELDERLY', title: '饮食偏好' }
      },
      {
        path: 'mine',
        name: 'ElderlyMine',
        component: () => import('@/views/elderly/Mine.vue'),
        meta: { role: 'ELDERLY', title: '我的' }
      }
    ]
  },
  {
    path: '/agent',
    component: AgentLayout,
    redirect: '/agent/workbench',
    meta: { role: 'AGENT' },
    children: [
      {
        path: 'workbench',
        name: 'AgentWorkbench',
        component: () => import('@/views/agent/Workbench.vue'),
        meta: { role: 'AGENT', title: '工作台' }
      },
      {
        path: 'evaluations',
        name: 'AgentEvaluations',
        component: () => import('@/views/agent/Evaluations.vue'),
        meta: { role: 'AGENT', title: '评价记录' }
      },
      {
        path: 'quick-replies',
        name: 'AgentQuickReplies',
        component: () => import('@/views/agent/QuickReplies.vue'),
        meta: { role: 'AGENT', title: '快捷话术' }
      }
    ]
  },
  {
    path: '/admin',
    component: AdminLayout,
    redirect: '/admin/dashboard',
    meta: { role: 'ADMIN' },
    children: [
      {
        path: 'dashboard',
        name: 'AdminDashboard',
        component: () => import('@/views/admin/Dashboard.vue'),
        meta: { role: 'ADMIN', title: '数据看板' }
      },
      {
        path: 'policies',
        name: 'AdminPolicies',
        component: () => import('@/views/admin/PolicyManage.vue'),
        meta: { role: 'ADMIN', title: '政策管理' }
      },
      {
        path: 'policy-tasks',
        name: 'AdminPolicyTasks',
        component: () => import('@/views/admin/PolicyTasks.vue'),
        meta: { role: 'ADMIN', title: '抓取任务' }
      },
      {
        path: 'knowledge',
        name: 'AdminKnowledge',
        component: () => import('@/views/admin/Knowledge.vue'),
        meta: { role: 'ADMIN', title: '知识库' }
      },
      {
        path: 'knowledge/unknown',
        name: 'AdminKnowledgeUnknown',
        component: () => import('@/views/admin/KnowledgeUnknown.vue'),
        meta: { role: 'ADMIN', title: '未命中问题' }
      },
      {
        path: 'recipes',
        name: 'AdminRecipes',
        component: () => import('@/views/admin/Recipes.vue'),
        meta: { role: 'ADMIN', title: '菜谱管理' }
      },
      {
        path: 'notices',
        name: 'AdminNotices',
        component: () => import('@/views/admin/Notices.vue'),
        meta: { role: 'ADMIN', title: '公告管理' }
      },
      {
        path: 'users',
        name: 'AdminUsers',
        component: () => import('@/views/admin/Users.vue'),
        meta: { role: 'ADMIN', title: '账号管理' }
      },
      {
        path: 'roles',
        name: 'AdminRoles',
        component: () => import('@/views/admin/Roles.vue'),
        meta: { role: 'ADMIN', title: '角色权限' }
      },
      {
        path: 'configs',
        name: 'AdminConfigs',
        component: () => import('@/views/admin/Configs.vue'),
        meta: { role: 'ADMIN', title: '参数配置' }
      },
      {
        path: 'logs',
        name: 'AdminLogs',
        component: () => import('@/views/admin/Logs.vue'),
        meta: { role: 'ADMIN', title: '操作日志' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/home'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  const isPublic = to.meta.public === true

  if (isPublic) {
    if (userStore.token && to.path === '/login') {
      return homePathByRole(userStore.role)
    }
    return true
  }

  if (!userStore.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  const requiredRole = to.meta.role
  if (requiredRole && userStore.role && userStore.role !== requiredRole) {
    return homePathByRole(userStore.role)
  }

  return true
})

router.afterEach((to) => {
  const title = to.meta && to.meta.title
  document.title = title ? `${title} - 居家养老智能咨询客服系统` : '居家养老智能咨询客服系统'
})

export default router
