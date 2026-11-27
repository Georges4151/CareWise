<template>
  <div class="health-page">
    <h2 class="ec-page-title">健康档案</h2>

    <el-card class="ec-card section" shadow="never">
      <template #header>
        <div class="section-head">
          <el-icon><UserFilled /></el-icon>
          <span>基本信息</span>
        </div>
      </template>

      <el-form v-loading="baseLoading" :model="baseForm" label-position="top">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="姓名">
              <el-input v-model="baseForm.realName" maxlength="50" placeholder="请输入姓名" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="手机号">
              <el-input v-model="baseForm.phone" maxlength="11" placeholder="请输入手机号" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="性别">
              <el-radio-group v-model="baseForm.gender">
                <el-radio-button :value="1">男</el-radio-button>
                <el-radio-button :value="2">女</el-radio-button>
                <el-radio-button :value="0">不透露</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="出生日期">
              <el-date-picker
                v-model="baseForm.birthDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="请选择出生日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="省">
              <el-select
                v-model="baseForm.province"
                placeholder="请选择省份"
                filterable
                clearable
                :teleported="false"
                :value-on-clear="''"
                style="width: 100%"
              >
                <el-option v-for="item in provinceOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="市">
              <el-select
                v-model="baseForm.city"
                placeholder="请选择城市"
                filterable
                clearable
                :teleported="false"
                :value-on-clear="''"
                :disabled="!cityOptions.length"
                style="width: 100%"
              >
                <el-option v-for="item in cityOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="区县">
              <el-select
                v-model="baseForm.district"
                placeholder="请选择区县"
                filterable
                clearable
                :teleported="false"
                :value-on-clear="''"
                :disabled="!districtOptions.length"
                style="width: 100%"
              >
                <el-option v-for="item in districtOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="16">
            <el-form-item label="详细地址">
              <el-input v-model="baseForm.address" maxlength="255" placeholder="街道、小区、门牌号" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="居住照护情况">
              <el-select v-model="baseForm.careType" placeholder="请选择" clearable style="width: 100%">
                <el-option v-for="item in careTypes" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="紧急联系人">
              <el-input v-model="baseForm.emergencyContact" maxlength="50" placeholder="如：儿子 张先生" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="紧急联系电话">
              <el-input v-model="baseForm.emergencyPhone" maxlength="11" placeholder="请输入手机号" />
            </el-form-item>
          </el-col>
        </el-row>
        <div class="form-actions">
          <el-button type="primary" size="large" :loading="baseSaving" @click="saveBase">
            <el-icon><Check /></el-icon>
            <span>保存基本信息</span>
          </el-button>
        </div>
      </el-form>
    </el-card>

    <el-card class="ec-card section" shadow="never">
      <template #header>
        <div class="section-head">
          <el-icon><FirstAidKit /></el-icon>
          <span>体检与就诊记录</span>
          <div class="head-actions">
            <el-select
              v-model="recordType"
              placeholder="全部类型"
              clearable
              class="type-select"
              @change="loadRecords(1)"
            >
              <el-option label="体检" :value="1" />
              <el-option label="就诊" :value="2" />
              <el-option label="自测" :value="3" />
            </el-select>
            <el-button type="primary" @click="openRecordDialog()">
              <el-icon><Plus /></el-icon>
              <span>新增记录</span>
            </el-button>
          </div>
        </div>
      </template>

      <el-table
        v-loading="recordLoading"
        :data="records"
        empty-text="还没有体检就诊记录"
        style="width: 100%"
      >
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag effect="plain">{{ recordTypeText(row.recordType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="recordDate" label="日期" width="120" />
        <el-table-column prop="hospital" label="机构" min-width="140" show-overflow-tooltip />
        <el-table-column prop="summary" label="结果摘要" min-width="180" show-overflow-tooltip />
        <el-table-column label="报告" width="110">
          <template #default="{ row }">
            <template v-if="row.reportUrl">
              <el-image
                v-if="isImage(row.reportUrl)"
                :src="row.reportUrl"
                :preview-src-list="[row.reportUrl]"
                fit="cover"
                class="thumb"
                preview-teleported
              />
              <el-link v-else type="primary" :href="row.reportUrl" target="_blank" rel="noopener">
                查看报告
              </el-link>
            </template>
            <span v-else class="ec-text-light">无</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openRecordDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="removeRecord(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="recordTotal > 0" class="ec-pager">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="recordTotal"
          :page-size="pageSize"
          :current-page="recordPage"
          @current-change="loadRecords"
        />
      </div>
    </el-card>

    <el-card class="ec-card section" shadow="never">
      <template #header>
        <div class="section-head">
          <el-icon><Notebook /></el-icon>
          <span>用药记录</span>
          <div class="head-actions">
            <el-button type="primary" @click="openMedDialog()">
              <el-icon><Plus /></el-icon>
              <span>新增用药</span>
            </el-button>
          </div>
        </div>
      </template>

      <el-table
        v-loading="medLoading"
        :data="medications"
        empty-text="还没有用药记录"
        style="width: 100%"
      >
        <el-table-column prop="drugName" label="药品名称" min-width="130" />
        <el-table-column prop="dosage" label="用量" width="110" />
        <el-table-column prop="frequency" label="频次" width="120" />
        <el-table-column prop="startDate" label="开始日期" width="120" />
        <el-table-column label="结束日期" width="120">
          <template #default="{ row }">
            {{ isActive(row) ? '—' : row.endDate || '—' }}
          </template>
        </el-table-column>
        <el-table-column label="在用" width="100">
          <template #default="{ row }">
            <el-switch
              :model-value="isActive(row)"
              :loading="togglingId === row.id"
              @change="(val) => toggleActive(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openMedDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="removeMed(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="medTotal > 0" class="ec-pager">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="medTotal"
          :page-size="pageSize"
          :current-page="medPage"
          @current-change="loadMedications"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="recordDialog"
      :title="recordForm.id ? '编辑记录' : '新增记录'"
      :width="dialogWidth"
    >
      <el-form :model="recordForm" label-position="top">
        <el-form-item label="记录类型" required>
          <el-radio-group v-model="recordForm.recordType">
            <el-radio-button :value="1">体检</el-radio-button>
            <el-radio-button :value="2">就诊</el-radio-button>
            <el-radio-button :value="3">自测</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="日期">
          <el-date-picker
            v-model="recordForm.recordDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="机构名称">
          <el-input v-model="recordForm.hospital" maxlength="100" placeholder="如：市第一人民医院" />
        </el-form-item>
        <el-form-item label="结果摘要">
          <el-input
            v-model="recordForm.summary"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="简单写一下检查结果，例如：血压偏高，医生建议低盐饮食"
          />
        </el-form-item>
        <el-form-item label="报告图片 / PDF">
          <div class="upload-box">
            <el-upload
              :show-file-list="false"
              :http-request="handleUpload"
              accept=".jpg,.jpeg,.png,.webp,.pdf"
            >
              <el-button :loading="uploading">
                <el-icon><Upload /></el-icon>
                <span>上传报告</span>
              </el-button>
            </el-upload>
            <div v-if="recordForm.reportUrl" class="upload-preview">
              <el-image
                v-if="isImage(recordForm.reportUrl)"
                :src="recordForm.reportUrl"
                fit="cover"
                class="thumb"
              />
              <el-link v-else type="primary" :href="recordForm.reportUrl" target="_blank" rel="noopener">
                查看已上传报告
              </el-link>
              <el-button link type="danger" @click="recordForm.reportUrl = ''">移除</el-button>
            </div>
            <div class="ec-text-light upload-tip">支持 jpg / png / webp / pdf，最大 10MB</div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="recordDialog = false">取消</el-button>
        <el-button type="primary" :loading="recordSaving" @click="saveRecord">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="medDialog"
      :title="medForm.id ? '编辑用药' : '新增用药'"
      :width="dialogWidth"
    >
      <el-form :model="medForm" label-position="top">
        <el-form-item label="药品名称" required>
          <el-input v-model="medForm.drugName" maxlength="100" placeholder="如：苯磺酸氨氯地平片" />
        </el-form-item>
        <el-form-item label="用量">
          <el-input v-model="medForm.dosage" maxlength="50" placeholder="如：每次 1 片" />
        </el-form-item>
        <el-form-item label="频次">
          <el-input v-model="medForm.frequency" maxlength="50" placeholder="如：每日一次" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <el-form-item label="开始日期">
              <el-date-picker
                v-model="medForm.startDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="请选择"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="结束日期">
              <el-date-picker
                v-model="medForm.endDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="不填表示长期服用"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="medForm.remark" maxlength="255" placeholder="如：饭后服用、注意监测血压" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="medDialog = false">取消</el-button>
        <el-button type="primary" :loading="medSaving" @click="saveMed">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import regionData from '@/data/region'
import {
  getProfileMe,
  updateProfileMe,
  listHealthRecords,
  createHealthRecord,
  updateHealthRecord,
  deleteHealthRecord,
  listMedications,
  createMedication,
  updateMedication,
  deleteMedication,
  uploadProfileFile
} from '@/api/profile'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()

const isNarrow = typeof window !== 'undefined' && window.innerWidth < 768
const dialogWidth = isNarrow ? '92%' : '560px'
const pageSize = 5

const careTypes = [
  { value: 1, label: '独居' },
  { value: 2, label: '与配偶同住' },
  { value: 3, label: '与子女同住' },
  { value: 4, label: '养老机构' }
]

const baseLoading = ref(false)
const baseSaving = ref(false)
const baseForm = reactive({
  realName: '',
  phone: '',
  gender: 0,
  birthDate: '',
  province: '',
  city: '',
  district: '',
  address: '',
  careType: null,
  emergencyContact: '',
  emergencyPhone: ''
})

const provinceOptions = computed(() => Object.keys(regionData))
const cityOptions = computed(() => {
  const cities = regionData[baseForm.province]
  return cities ? Object.keys(cities) : []
})
const districtOptions = computed(() => {
  const cities = regionData[baseForm.province]
  if (!cities) {
    return []
  }
  return cities[baseForm.city] || []
})

let fillingBase = false

watch(
  () => baseForm.province,
  (province) => {
    if (fillingBase) return
    if (!province || !regionData[province]) {
      baseForm.city = ''
      baseForm.district = ''
      return
    }
    if (baseForm.city && !cityOptions.value.includes(baseForm.city)) {
      baseForm.city = ''
      baseForm.district = ''
    }
  },
  { flush: 'sync' }
)

watch(
  () => baseForm.city,
  (city) => {
    if (fillingBase) return
    if (city && !districtOptions.value.includes(baseForm.district)) {
      baseForm.district = ''
    }
  },
  { flush: 'sync' }
)

const records = ref([])
const recordTotal = ref(0)
const recordPage = ref(1)
const recordType = ref(null)
const recordLoading = ref(false)
const recordDialog = ref(false)
const recordSaving = ref(false)
const uploading = ref(false)
const recordForm = reactive({
  id: null,
  recordType: 1,
  recordDate: '',
  hospital: '',
  summary: '',
  reportUrl: ''
})

const medications = ref([])
const medTotal = ref(0)
const medPage = ref(1)
const medLoading = ref(false)
const medDialog = ref(false)
const medSaving = ref(false)
const togglingId = ref(null)
const medForm = reactive({
  id: null,
  drugName: '',
  dosage: '',
  frequency: '',
  startDate: '',
  endDate: '',
  remark: ''
})

onMounted(() => {
  loadBase()
  loadRecords(1)
  loadMedications(1)
})

async function loadBase() {
  baseLoading.value = true
  try {
    const data = await getProfileMe()
    const user = (data && data.user) || {}
    const profile = (data && data.profile) || {}
    fillingBase = true
    baseForm.realName = user.realName || ''
    baseForm.phone = user.phone || ''
    baseForm.gender = profile.gender === null || profile.gender === undefined ? 0 : profile.gender
    baseForm.birthDate = profile.birthDate || ''
    baseForm.province = profile.province || ''
    baseForm.city = profile.city || ''
    baseForm.district = profile.district || ''
    baseForm.address = profile.address || ''
    baseForm.careType = profile.careType === undefined ? null : profile.careType
    baseForm.emergencyContact = profile.emergencyContact || ''
    baseForm.emergencyPhone = profile.emergencyPhone || ''
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    fillingBase = false
    baseLoading.value = false
  }
}

function calcAge(birthDate) {
  if (!birthDate) {
    return null
  }
  const d = dayjs(birthDate)
  if (!d.isValid() || d.isAfter(dayjs(), 'day')) {
    return null
  }
  return dayjs().diff(d, 'year')
}

async function saveBase() {
  if (baseForm.phone && !/^1\d{10}$/.test(baseForm.phone)) {
    ElMessage.warning('手机号格式不正确，请填写 11 位手机号')
    return
  }
  if (baseForm.emergencyPhone && !/^1\d{10}$/.test(baseForm.emergencyPhone)) {
    ElMessage.warning('紧急联系电话格式不正确')
    return
  }
  baseSaving.value = true
  try {
    await updateProfileMe({
      realName: baseForm.realName.trim(),
      phone: baseForm.phone.trim(),
      gender: baseForm.gender,
      birthDate: baseForm.birthDate || null,
      age: calcAge(baseForm.birthDate),
      province: baseForm.province.trim(),
      city: baseForm.city.trim(),
      district: baseForm.district.trim(),
      address: baseForm.address.trim(),
      careType: baseForm.careType,
      emergencyContact: baseForm.emergencyContact.trim(),
      emergencyPhone: baseForm.emergencyPhone.trim()
    })
    ElMessage.success('基本信息保存成功')
    try {
      await userStore.fetchMe()
    } catch (e) {
      /* 刷新本地用户信息失败不阻断保存结果 */
    }
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    baseSaving.value = false
  }
}

async function loadRecords(page = 1) {
  recordPage.value = page
  recordLoading.value = true
  try {
    const params = { page, size: pageSize }
    if (recordType.value) {
      params.type = recordType.value
    }
    const res = await listHealthRecords(params)
    records.value = (res && res.records) || []
    recordTotal.value = Number(res && res.total) || 0
  } catch (e) {
    records.value = []
    recordTotal.value = 0
  } finally {
    recordLoading.value = false
  }
}

function recordTypeText(type) {
  const map = { 1: '体检', 2: '就诊', 3: '自测' }
  return map[type] || '其他'
}

function openRecordDialog(row) {
  recordForm.id = row ? row.id : null
  recordForm.recordType = row ? row.recordType : 1
  recordForm.recordDate = row && row.recordDate ? row.recordDate : dayjs().format('YYYY-MM-DD')
  recordForm.hospital = row ? row.hospital || '' : ''
  recordForm.summary = row ? row.summary || '' : ''
  recordForm.reportUrl = row ? row.reportUrl || '' : ''
  recordDialog.value = true
}

async function saveRecord() {
  if (!recordForm.recordType) {
    ElMessage.warning('请选择记录类型')
    return
  }
  recordSaving.value = true
  try {
    const payload = {
      recordType: recordForm.recordType,
      recordDate: recordForm.recordDate || null,
      hospital: recordForm.hospital.trim(),
      summary: recordForm.summary.trim(),
      reportUrl: recordForm.reportUrl || ''
    }
    if (recordForm.id) {
      await updateHealthRecord(recordForm.id, payload)
    } else {
      await createHealthRecord(payload)
    }
    recordDialog.value = false
    ElMessage.success('保存成功')
    loadRecords(recordForm.id ? recordPage.value : 1)
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    recordSaving.value = false
  }
}

async function removeRecord(row) {
  try {
    await ElMessageBox.confirm(`确定删除「${recordTypeText(row.recordType)} ${row.recordDate || ''}」这条记录吗？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteHealthRecord(row.id)
    ElMessage.success('已删除')
    loadRecords(recordPage.value)
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}

async function handleUpload(options) {
  uploading.value = true
  try {
    const res = await uploadProfileFile(options.file)
    recordForm.reportUrl = (res && res.url) || ''
    ElMessage.success('上传成功')
    if (options.onSuccess) {
      options.onSuccess(res)
    }
  } catch (e) {
    if (options.onError) {
      options.onError(e)
    }
  } finally {
    uploading.value = false
  }
}

function isImage(url) {
  return /\.(png|jpe?g|webp)$/i.test(url || '')
}

async function loadMedications(page = 1) {
  medPage.value = page
  medLoading.value = true
  try {
    const res = await listMedications({ page, size: pageSize })
    medications.value = (res && res.records) || []
    medTotal.value = Number(res && res.total) || 0
  } catch (e) {
    medications.value = []
    medTotal.value = 0
  } finally {
    medLoading.value = false
  }
}

function isActive(row) {
  if (!row || !row.endDate) {
    return true
  }
  return !dayjs(row.endDate).isBefore(dayjs(), 'day')
}

function openMedDialog(row) {
  medForm.id = row ? row.id : null
  medForm.drugName = row ? row.drugName || '' : ''
  medForm.dosage = row ? row.dosage || '' : ''
  medForm.frequency = row ? row.frequency || '' : ''
  medForm.startDate = row && row.startDate ? row.startDate : dayjs().format('YYYY-MM-DD')
  medForm.endDate = row && row.endDate ? row.endDate : ''
  medForm.remark = row ? row.remark || '' : ''
  medDialog.value = true
}

async function saveMed() {
  if (!medForm.drugName.trim()) {
    ElMessage.warning('请填写药品名称')
    return
  }
  medSaving.value = true
  try {
    const payload = {
      drugName: medForm.drugName.trim(),
      dosage: medForm.dosage.trim(),
      frequency: medForm.frequency.trim(),
      startDate: medForm.startDate || null,
      endDate: medForm.endDate || null,
      remark: medForm.remark.trim()
    }
    if (medForm.id) {
      await updateMedication(medForm.id, payload)
    } else {
      await createMedication(payload)
    }
    medDialog.value = false
    ElMessage.success('保存成功')
    loadMedications(medForm.id ? medPage.value : 1)
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    medSaving.value = false
  }
}

async function toggleActive(row, value) {
  togglingId.value = row.id
  try {
    await updateMedication(row.id, {
      drugName: row.drugName,
      dosage: row.dosage,
      frequency: row.frequency,
      startDate: row.startDate,
      endDate: value ? dayjs().format('YYYY-MM-DD') : dayjs().subtract(1, 'day').format('YYYY-MM-DD'),
      remark: row.remark
    })
    ElMessage.success(value ? '已标记为在用' : '已标记为停用')
    loadMedications(medPage.value)
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  } finally {
    togglingId.value = null
  }
}

async function removeMed(row) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.drugName}」这条用药记录吗？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteMedication(row.id)
    ElMessage.success('已删除')
    loadMedications(medPage.value)
  } catch (e) {
    /* 错误提示已由请求层统一处理 */
  }
}
</script>

<style scoped>
.health-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.section {
  padding: 18px 20px;
}

.section-head {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 1.1rem;
  font-weight: 600;
  color: var(--ec-primary-dark);
  flex-wrap: wrap;
}

.head-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.type-select {
  width: 130px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
}

.thumb {
  width: 56px;
  height: 56px;
  border-radius: 8px;
  border: 1px solid var(--ec-border);
  cursor: pointer;
}

.upload-box {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
}

.upload-preview {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.upload-tip {
  font-size: 0.88rem;
}

:deep(.el-table .cell) {
  line-height: 1.6;
}

@media (max-width: 768px) {
  .section {
    padding: 14px;
  }

  .head-actions {
    width: 100%;
    margin-left: 0;
    margin-top: 8px;
  }

  .form-actions .el-button {
    width: 100%;
  }
}
</style>
