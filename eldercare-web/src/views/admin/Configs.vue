<template>
  <div>
    <h2 class="ec-page-title">参数配置</h2>

    <div class="ec-card ai-card">
      <div class="ai-head">
        <span class="ai-title">模型设置</span>
        <el-button :loading="statusLoading" @click="loadAiStatus">
          <el-icon><Refresh /></el-icon>
          刷新状态
        </el-button>
      </div>

      <div class="ai-status">
        <el-tag :type="status.ollamaOk ? 'success' : 'danger'" effect="plain">
          Ollama {{ status.ollamaOk ? '可达' : '不可达' }}
        </el-tag>
        <el-tag effect="plain">模型数 {{ statusModels }}</el-tag>
        <el-tag :type="status.chromaOk ? 'success' : 'danger'" effect="plain">
          Chroma {{ status.chromaOk ? '可达' : '不可达' }}
        </el-tag>
        <el-tag effect="plain">集合条数 {{ status.chromaCount ?? 0 }}</el-tag>
        <el-tag effect="plain">当前模型 {{ status.chatModel || '-' }}</el-tag>
        <el-tag :type="status.vectorEnabled ? 'success' : 'info'" effect="plain">
          向量检索{{ status.vectorEnabled ? '已开启' : '未开启' }}
        </el-tag>
      </div>

      <el-form v-loading="configLoading" :model="ai" label-width="140px">
        <div class="ai-section">对话模型</div>
        <el-row :gutter="16">
          <el-col :xs="24" :md="12">
            <el-form-item label="模型来源">
              <el-radio-group v-model="ai.provider">
                <el-radio-button value="local">本地 Ollama</el-radio-button>
                <el-radio-button value="vendor">厂商模型</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="接口地址">
              <el-input v-model="ai.base_url" placeholder="http://127.0.0.1:11434/v1" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="API Key">
              <el-input
                v-model="ai.api_key"
                type="password"
                show-password
                placeholder="本地可填 ollama 或留空"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="模型名">
              <div class="ai-inline">
                <el-select
                  v-model="ai.model"
                  filterable
                  allow-create
                  default-first-option
                  placeholder="选择或输入模型名"
                  style="flex: 1"
                >
                  <el-option v-for="item in modelOptions" :key="item" :label="item" :value="item" />
                </el-select>
                <el-button :loading="modelLoading" @click="handleRefreshModels">
                  <el-icon><Refresh /></el-icon>
                  刷新模型
                </el-button>
              </div>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="超时（毫秒）">
              <el-input-number
                v-model="ai.timeout_ms"
                :min="1000"
                :max="300000"
                :step="1000"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="温度">
              <el-input-number
                v-model="ai.temperature"
                :min="0"
                :max="2"
                :step="0.1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="ai-section">向量检索（ChromaDB）</div>
        <el-row :gutter="16">
          <el-col :xs="24" :md="12">
            <el-form-item label="启用向量检索">
              <el-switch v-model="ai.vector_enabled" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="Embedding 地址">
              <el-input v-model="ai.embedding_base_url" placeholder="http://127.0.0.1:11434/v1" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="Embedding Key">
              <el-input
                v-model="ai.embedding_api_key"
                type="password"
                show-password
                placeholder="本地可填 ollama 或留空"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="Embedding 模型">
              <el-input v-model="ai.embedding_model" placeholder="bge-m3" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="相似度下限">
              <el-input-number
                v-model="ai.similarity_threshold"
                :min="0"
                :max="1"
                :step="0.05"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="TopK">
              <el-input-number
                v-model="ai.top_k"
                :min="1"
                :max="20"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="Chroma 地址">
              <el-input v-model="ai.chroma_url" placeholder="http://127.0.0.1:8000" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="集合名">
              <el-input v-model="ai.chroma_collection" placeholder="qa_knowledge" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <div class="ai-actions">
        <el-button type="primary" :loading="savingAi" @click="handleSaveAi">
          <el-icon><Check /></el-icon>
          保存模型设置
        </el-button>
        <el-button :loading="testing" @click="handleTest">
          <el-icon><Connection /></el-icon>
          测试连接
        </el-button>
        <el-button :loading="rebuilding" @click="handleRebuildIndex">
          <el-icon><Refresh /></el-icon>
          重建向量索引
        </el-button>
      </div>

      <div v-if="testResult" class="ai-test">
        <el-alert
          :type="testResult.llmOk ? 'success' : 'error'"
          :closable="false"
          show-icon
          :title="`对话模型：${testResult.llmOk ? '连接正常' : '连接失败'}`"
          :description="testResult.llmMessage || '无返回信息'"
        />
        <el-alert
          :type="testResult.embeddingOk ? 'success' : 'error'"
          :closable="false"
          show-icon
          :title="`Embedding：${testResult.embeddingOk ? '连接正常' : '连接失败'}`"
          :description="`向量维度：${testResult.embeddingDimension ?? '-'}`"
        />
        <el-alert
          :type="testResult.chromaOk ? 'success' : 'error'"
          :closable="false"
          show-icon
          :title="`ChromaDB：${testResult.chromaOk ? '连接正常' : '连接失败'}`"
          :description="`集合条数：${testResult.chromaCount ?? 0}`"
        />
      </div>
    </div>

    <div class="ec-card">
      <div class="ec-toolbar">
        <el-input v-model="keyword" placeholder="搜索配置项或说明" clearable style="width: 260px" />
        <el-button type="primary" @click="loadData">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
        <div class="ec-toolbar-spacer" />
        <span class="ec-text-light">共 {{ filteredConfigs.length }} 项，修改后请点击保存</span>
        <el-button type="primary" :loading="saving" @click="handleSave">
          <el-icon><Check /></el-icon>
          批量保存
        </el-button>
      </div>

      <el-table v-loading="loading" :data="filteredConfigs" border stripe>
        <el-table-column label="配置项" min-width="230">
          <template #default="{ row }">
            <div class="cfg-name">{{ configLabel(row.configKey) }}</div>
            <div v-if="CONFIG_LABELS[row.configKey]" class="cfg-key">{{ row.configKey }}</div>
          </template>
        </el-table-column>
        <el-table-column label="配置值" min-width="260">
          <template #default="{ row }">
            <el-input v-model="row.configValue" placeholder="请输入配置值" />
          </template>
        </el-table-column>
        <el-table-column prop="valueType" label="值类型" width="110">
          <template #default="{ row }">{{ row.valueType || 'string' }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="说明" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ row.remark || '-' }}</template>
        </el-table-column>
        <el-table-column label="更新时间" width="170">
          <template #default="{ row }">{{ formatTime(row.updateTime || row.createTime) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getAiConfig,
  getAiStatus,
  listAiModels,
  listConfigs,
  saveAiConfig,
  saveConfigs,
  testAiConnection
} from '@/api/adminSystem'
import { rebuildKnowledgeIndex } from '@/api/adminKnowledge'

const loading = ref(false)
const saving = ref(false)
const configs = ref([])
const keyword = ref('')

const CONFIG_LABELS = {
  'ai.enabled': '启用大模型',
  'ai.provider': '模型提供方',
  'ai.base_url': '对话模型接口地址',
  'ai.api_key': '对话模型密钥',
  'ai.model': '对话模型名称',
  'ai.timeout_ms': '调用超时（毫秒）',
  'ai.temperature': '对话温度',
  'ai.embedding_provider': '向量模型提供方',
  'ai.embedding_base_url': '向量模型接口地址',
  'ai.embedding_api_key': '向量模型密钥',
  'ai.embedding_model': '向量模型名称',
  'ai.vector_enabled': '启用向量检索',
  'ai.chroma_url': 'ChromaDB 地址',
  'ai.chroma_collection': 'ChromaDB 集合名',
  'ai.similarity_threshold': '相似度阈值',
  'ai.top_k': '检索片段数（TopK）',
  'chat.history_rounds': '问答上下文轮数',
  'chat.max-round': '单会话上下文轮数',
  'chat.queue_timeout_min': '排队超时时间（分钟）',
  'queue.timeout-minutes': '转人工排队超时（分钟）',
  'chat.idle_close_min': '人工会话空闲关闭（分钟）',
  'chat.welcome-text': '问答欢迎语',
  'agent.max_session': '客服最大并发会话数',
  'agent.heartbeat_seconds': '客服在线检测间隔（秒）',
  'redis.db.cache': '缓存库编号',
  'redis.db.state': '状态库编号',
  'cache.policy.ttl_seconds': '政策缓存时长（秒）',
  'cache.profile.ttl_seconds': '画像缓存时长（秒）',
  'limit.ask.per_minute': '每分钟问答次数上限',
  'upload.max-size': '上传文件大小上限（MB）',
  'notice.page-size': '公告分页条数',
  'stats.refresh-seconds': '看板刷新间隔（秒）'
}

function configLabel(key) {
  return CONFIG_LABELS[key] || key
}

const ai = reactive({
  provider: 'local',
  base_url: '',
  api_key: '',
  model: '',
  timeout_ms: 60000,
  temperature: 0.3,
  embedding_provider: 'local',
  embedding_base_url: '',
  embedding_api_key: '',
  embedding_model: 'bge-m3',
  vector_enabled: true,
  chroma_url: '',
  chroma_collection: 'qa_knowledge',
  similarity_threshold: 0.45,
  top_k: 5
})

const configLoading = ref(false)
const savingAi = ref(false)
const modelLoading = ref(false)
const modelOptions = ref([])
const testing = ref(false)
const testResult = ref(null)
const rebuilding = ref(false)
const statusLoading = ref(false)
const status = reactive({
  provider: '',
  chatModel: '',
  chatBaseUrl: '',
  vectorEnabled: false,
  embeddingModel: '',
  ollamaOk: false,
  ollamaModels: [],
  chromaOk: false,
  chromaCount: 0
})

const statusModels = computed(() => (status.ollamaModels || []).length)

const filteredConfigs = computed(() => {
  const text = keyword.value.trim().toLowerCase()
  if (!text) {
    return configs.value
  }
  return configs.value.filter(
    (item) =>
      (item.configKey || '').toLowerCase().includes(text) ||
      (item.remark || '').toLowerCase().includes(text) ||
      configLabel(item.configKey).toLowerCase().includes(text)
  )
})

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

function toNumber(value, fallback) {
  const num = Number(value)
  return Number.isFinite(num) ? num : fallback
}

function toBoolean(value, fallback) {
  if (value === undefined || value === null || value === '') {
    return fallback
  }
  return String(value).toLowerCase() === 'true' || String(value) === '1'
}

function applyAiConfig(data) {
  const cfg = data || {}
  ai.provider = cfg['ai.provider'] || 'local'
  ai.base_url = cfg['ai.base_url'] || ''
  ai.api_key = cfg['ai.api_key'] || ''
  ai.model = cfg['ai.model'] || ''
  ai.timeout_ms = toNumber(cfg['ai.timeout_ms'], 60000)
  ai.temperature = toNumber(cfg['ai.temperature'], 0.3)
  ai.embedding_provider = cfg['ai.embedding_provider'] || ai.provider
  ai.embedding_base_url = cfg['ai.embedding_base_url'] || ''
  ai.embedding_api_key = cfg['ai.embedding_api_key'] || ''
  ai.embedding_model = cfg['ai.embedding_model'] || 'bge-m3'
  ai.vector_enabled = toBoolean(cfg['ai.vector_enabled'], true)
  ai.chroma_url = cfg['ai.chroma_url'] || ''
  ai.chroma_collection = cfg['ai.chroma_collection'] || 'qa_knowledge'
  ai.similarity_threshold = toNumber(cfg['ai.similarity_threshold'], 0.45)
  ai.top_k = toNumber(cfg['ai.top_k'], 5)
}

function buildAiPayload() {
  return {
    'ai.provider': ai.provider,
    'ai.base_url': ai.base_url || '',
    'ai.api_key': ai.api_key || '',
    'ai.model': ai.model || '',
    'ai.timeout_ms': String(ai.timeout_ms ?? 60000),
    'ai.temperature': String(ai.temperature ?? 0.3),
    'ai.embedding_provider': ai.embedding_provider || ai.provider,
    'ai.embedding_base_url': ai.embedding_base_url || '',
    'ai.embedding_api_key': ai.embedding_api_key || '',
    'ai.embedding_model': ai.embedding_model || '',
    'ai.vector_enabled': ai.vector_enabled ? 'true' : 'false',
    'ai.chroma_url': ai.chroma_url || '',
    'ai.chroma_collection': ai.chroma_collection || '',
    'ai.similarity_threshold': String(ai.similarity_threshold ?? 0.45),
    'ai.top_k': String(ai.top_k ?? 5)
  }
}

async function loadData() {
  loading.value = true
  try {
    configs.value = (await listConfigs()) || []
  } catch (e) {
    configs.value = []
  } finally {
    loading.value = false
  }
}

async function loadAiConfig() {
  configLoading.value = true
  try {
    applyAiConfig(await getAiConfig())
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    configLoading.value = false
  }
}

async function loadAiStatus() {
  statusLoading.value = true
  try {
    const data = (await getAiStatus()) || {}
    Object.assign(status, data, { ollamaModels: data.ollamaModels || [] })
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    statusLoading.value = false
  }
}

async function handleRefreshModels() {
  modelLoading.value = true
  try {
    const list = await listAiModels(ai.provider)
    modelOptions.value = list || []
    if (!modelOptions.value.length) {
      ElMessage.warning('未获取到可选模型')
    }
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    modelLoading.value = false
  }
}

async function handleSaveAi() {
  savingAi.value = true
  try {
    await saveAiConfig(buildAiPayload())
    ElMessage.success('模型设置保存成功')
    await Promise.all([loadAiConfig(), loadAiStatus()])
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    savingAi.value = false
  }
}

async function handleTest() {
  testing.value = true
  try {
    testResult.value = await testAiConnection()
  } catch (e) {
    testResult.value = null
  } finally {
    testing.value = false
  }
}

async function handleRebuildIndex() {
  try {
    await ElMessageBox.confirm('确定重建知识向量索引吗？重建期间检索可能受影响。', '重建索引', {
      confirmButtonText: '重建',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  rebuilding.value = true
  try {
    const data = (await rebuildKnowledgeIndex()) || {}
    const message = data.message || '索引重建完成'
    ElMessage.success(
      `${message}（总数 ${data.total ?? 0}，成功 ${data.success ?? 0}，失败 ${data.fail ?? 0}）`
    )
    loadAiStatus()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    rebuilding.value = false
  }
}

async function handleSave() {
  if (!configs.value.length) {
    ElMessage.warning('暂无可保存的配置')
    return
  }
  saving.value = true
  try {
    const items = configs.value.map((item) => ({
      configKey: item.configKey,
      configValue: item.configValue
    }))
    await saveConfigs(items)
    ElMessage.success('参数保存成功')
    loadData()
  } catch (e) {
    /* 请求拦截器已统一提示 */
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadData()
  loadAiConfig()
  loadAiStatus()
})
</script>

<style scoped>
.ai-card {
  margin-bottom: 16px;
}

.ai-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.ai-title {
  font-weight: 600;
}

.ai-status {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.ai-section {
  font-weight: 600;
  margin: 8px 0 12px;
}

.ai-inline {
  display: flex;
  gap: 8px;
  width: 100%;
}

.ai-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.ai-test {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 16px;
}

.cfg-name {
  color: var(--el-text-color-primary);
  line-height: 1.4;
}

.cfg-key {
  margin-top: 2px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  font-family: Consolas, Monaco, monospace;
  line-height: 1.4;
}
</style>
