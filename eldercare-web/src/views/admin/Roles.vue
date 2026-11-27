<template>
  <div>
    <h2 class="ec-page-title">角色权限</h2>

    <div class="role-layout">
      <div class="ec-card role-panel">
        <div class="panel-title">角色列表</div>
        <div
          v-for="role in roles"
          :key="role.id"
          class="role-item"
          :class="{ active: selectedRole && selectedRole.id === role.id }"
          @click="selectRole(role)"
        >
          <div class="role-name">{{ role.roleName }}</div>
          <div class="role-code">{{ role.roleCode }}</div>
        </div>
        <el-empty v-if="roles.length === 0" description="暂无角色" :image-size="60" />
      </div>

      <div class="ec-card menu-panel">
        <div class="panel-head">
          <div>
            <span class="panel-title">菜单权限</span>
            <span v-if="selectedRole" class="role-tip">
              当前角色：{{ selectedRole.roleName }}（{{ selectedRole.roleCode }}）
            </span>
          </div>
          <el-button type="primary" :loading="saving" :disabled="!selectedRole" @click="handleSave">
            <el-icon><Check /></el-icon>
            保存权限
          </el-button>
        </div>

        <div v-loading="loading" class="menu-tree">
          <el-tree
            ref="treeRef"
            :data="menus"
            node-key="id"
            show-checkbox
            default-expand-all
            :props="{ label: 'menuName', children: 'children' }"
          />
          <el-empty v-if="!loading && menus.length === 0" description="暂无菜单数据" :image-size="70" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { assignRoleMenus, getRoleMenus, listMenus, listRoles } from '@/api/adminSystem'

const roles = ref([])
const selectedRole = ref(null)
const menus = ref([])
const treeRef = ref(null)
const loading = ref(false)
const saving = ref(false)

async function loadRoles() {
  try {
    roles.value = (await listRoles()) || []
    if (roles.value.length) {
      selectRole(roles.value[0])
    }
  } catch (e) {
    roles.value = []
  }
}

async function loadMenus() {
  try {
    menus.value = (await listMenus()) || []
  } catch (e) {
    menus.value = []
  }
}

async function selectRole(role) {
  selectedRole.value = role
  loading.value = true
  try {
    const data = await getRoleMenus(role.id)
    const menuIds = (data && data.menuIds) || []
    await nextTick()
    if (treeRef.value) {
      treeRef.value.setCheckedKeys(menuIds, false)
    }
  } catch (e) {
    if (treeRef.value) {
      treeRef.value.setCheckedKeys([], false)
    }
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  if (!selectedRole.value || !treeRef.value) {
    return
  }
  const checked = treeRef.value.getCheckedKeys()
  const halfChecked = treeRef.value.getHalfCheckedKeys()
  saving.value = true
  try {
    await assignRoleMenus(selectedRole.value.id, [...checked, ...halfChecked])
    ElMessage.success('权限保存成功')
    selectRole(selectedRole.value)
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadMenus()
  await loadRoles()
})
</script>

<style scoped>
.role-layout {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}

.role-panel {
  width: 280px;
  flex-shrink: 0;
  min-height: 480px;
}

.menu-panel {
  flex: 1;
  min-width: 0;
  min-height: 480px;
}

.panel-title {
  font-weight: 600;
}

.role-panel .panel-title {
  margin-bottom: 10px;
}

.role-item {
  padding: 10px 12px;
  margin-bottom: 8px;
  border: 1px solid var(--ec-border);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.role-item:hover {
  border-color: var(--ec-primary-light);
  background: var(--ec-primary-soft);
}

.role-item.active {
  border-color: var(--ec-primary);
  background: var(--ec-primary-light);
}

.role-name {
  font-weight: 600;
  font-size: 0.95rem;
}

.role-code {
  margin-top: 2px;
  font-size: 0.78rem;
  color: var(--ec-text-light);
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.role-tip {
  margin-left: 10px;
  font-size: 0.85rem;
  color: var(--ec-text-light);
}

.menu-tree {
  min-height: 400px;
}
</style>
