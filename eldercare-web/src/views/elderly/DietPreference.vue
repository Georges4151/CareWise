<template>
  <div class="diet-page">
    <h2 class="ec-page-title">饮食偏好</h2>
    <p class="ec-text-light intro">告诉我们您的过敏、忌口和口味，推荐菜谱时会更贴心。</p>

    <div class="diet-groups">
      <el-card v-for="group in groups" :key="group.key" class="ec-card diet-card" shadow="never">
        <template #header>
          <div class="section-head">
            <el-icon><component :is="group.icon" /></el-icon>
            <span>{{ group.title }}</span>
            <span class="ec-text-light head-hint">{{ group.desc }}</span>
          </div>
        </template>

        <div class="quick-tags">
          <el-button
            v-for="option in group.options"
            :key="option"
            :type="form[group.key].includes(option) ? 'primary' : 'default'"
            :plain="!form[group.key].includes(option)"
            @click="toggle(group.key, option)"
          >
            <el-icon v-if="form[group.key].includes(option)"><Check /></el-icon>
            <span>{{ option }}</span>
          </el-button>
        </div>

        <div class="custom-add">
          <el-input
            v-model="customInputs[group.key]"
            :placeholder="'没有合适的？自己填一个' + group.unit"
            maxlength="20"
            clearable
            class="custom-input"
            @keyup.enter="addCustom(group.key)"
          />
          <el-button @click="addCustom(group.key)">
            <el-icon><Plus /></el-icon>
            <span>添加</span>
          </el-button>
        </div>

        <div v-if="form[group.key].length" class="selected-tags">
          <el-tag
            v-for="tag in form[group.key]"
            :key="tag"
            closable
            size="large"
            @close="toggle(group.key, tag)"
          >
            {{ tag }}
          </el-tag>
        </div>
      </el-card>
    </div>

    <div class="save-bar">
      <el-button type="primary" size="large" :loading="saving" @click="save">
        <el-icon><Check /></el-icon>
        <span>保存我的饮食偏好</span>
      </el-button>
    </div>

    <el-card class="ec-card section" shadow="never">
      <template #header>
        <div class="section-head">
          <el-icon><CollectionTag /></el-icon>
          <span>系统自动识别的标签</span>
        </div>
      </template>
      <p class="ec-text-light">这些标签来自您的健康档案，确认后会用于更准确的推荐。</p>
      <el-empty v-if="!autoTags.length" description="暂时没有自动识别的标签" :image-size="70" />
      <div v-else class="auto-tag-list">
        <div v-for="tag in autoTags" :key="tag.id" class="auto-tag-item">
          <el-tag effect="plain" size="large">{{ tag.tagValue }}</el-tag>
          <span class="ec-text-light">{{ tagTypeText(tag.tagType) }}</span>
          <el-tag v-if="tag.confirmed === 1" type="success" effect="plain" size="small">已确认</el-tag>
          <el-button v-else size="small" type="primary" plain @click="confirmTag(tag)">确认</el-button>
          <el-button size="small" type="danger" plain @click="removeTag(tag)">删除</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getDietPreference,
  saveDietPreference,
  listTags,
  updateTag,
  deleteTag
} from '@/api/profile'

const groups = [
  {
    key: 'allergies',
    title: '过敏食物',
    desc: '吃了会不舒服的食物',
    unit: '过敏食物',
    icon: 'Warning',
    options: ['花生', '海鲜', '牛奶', '鸡蛋', '芒果', '花粉']
  },
  {
    key: 'taboos',
    title: '忌口',
    desc: '平时不吃或少吃的东西',
    unit: '忌口',
    icon: 'CircleClose',
    options: ['辛辣', '油腻', '生冷', '腌制', '羊肉', '香菜']
  },
  {
    key: 'tastes',
    title: '口味偏好',
    desc: '您喜欢的口味和口感',
    unit: '口味',
    icon: 'Dish',
    options: ['清淡', '偏咸', '偏甜', '软烂', '少油']
  },
  {
    key: 'nutrients',
    title: '营养需求',
    desc: '需要特别注意的营养',
    unit: '营养需求',
    icon: 'Food',
    options: ['低盐', '低糖', '低脂', '高钙', '高蛋白', '易消化']
  }
]

const form = reactive({
  allergies: [],
  taboos: [],
  tastes: [],
  nutrients: []
})

const customInputs = reactive({
  allergies: '',
  taboos: '',
  tastes: '',
  nutrients: ''
})

const tags = ref([])
const loading = ref(false)
const saving = ref(false)

const autoTags = computed(() => tags.value.filter((tag) => tag.source === 1))

onMounted(() => {
  loadPreference()
  loadTags()
})

async function loadPreference() {
  loading.value = true
  try {
    const data = await getDietPreference()
    form.allergies = (data && data.allergies) || []
    form.taboos = (data && data.taboos) || []
    form.tastes = (data && data.tastes) || []
    form.nutrients = (data && data.nutrients) || []
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    loading.value = false
  }
}

async function loadTags() {
  try {
    const data = await listTags()
    tags.value = data || []
  } catch (e) {
    tags.value = []
  }
}

function toggle(key, value) {
  const list = form[key]
  const index = list.indexOf(value)
  if (index > -1) {
    list.splice(index, 1)
  } else {
    list.push(value)
  }
}

function addCustom(key) {
  const value = (customInputs[key] || '').trim()
  if (!value) {
    ElMessage.warning('请先输入内容再添加')
    return
  }
  if (form[key].includes(value)) {
    ElMessage.info('这个已经添加过了')
    return
  }
  form[key].push(value)
  customInputs[key] = ''
}

async function save() {
  saving.value = true
  try {
    await saveDietPreference({
      allergies: [...form.allergies],
      taboos: [...form.taboos],
      tastes: [...form.tastes],
      nutrients: [...form.nutrients]
    })
    ElMessage.success('饮食偏好保存成功')
    loadTags()
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    saving.value = false
  }
}

function tagTypeText(type) {
  const map = { 1: '慢病', 2: '过敏', 3: '忌口', 4: '口味', 5: '营养', 6: '其他' }
  return map[type] || '标签'
}

async function confirmTag(tag) {
  try {
    await updateTag(tag.id, { confirmed: 1 })
    tag.confirmed = 1
    ElMessage.success('已确认这个标签')
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}

async function removeTag(tag) {
  try {
    await deleteTag(tag.id)
    tags.value = tags.value.filter((item) => item.id !== tag.id)
    ElMessage.success('已删除这个标签')
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}
</script>

<style scoped>
.diet-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.intro {
  margin-top: -8px;
}

.diet-groups {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.diet-card {
  padding: 18px 20px;
}

.section-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 1.08rem;
  font-weight: 600;
  color: var(--ec-primary-dark);
}

.head-hint {
  font-size: 0.88rem;
  font-weight: 400;
}

.quick-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}

.custom-add {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 12px;
}

.custom-input {
  flex: 1;
}

.selected-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 12px;
  border-top: 1px dashed var(--ec-border);
}

.save-bar {
  display: flex;
  justify-content: center;
  padding: 4px 0;
}

.section {
  padding: 18px 20px;
}

.auto-tag-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 12px;
}

.auto-tag-item {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  padding: 10px 12px;
  border: 1px solid var(--ec-border);
  border-radius: 10px;
  background: var(--ec-primary-soft);
}

@media (max-width: 900px) {
  .diet-groups {
    grid-template-columns: 1fr;
  }

  .custom-add {
    flex-direction: column;
    align-items: stretch;
  }

  .save-bar .el-button {
    width: 100%;
  }
}
</style>
