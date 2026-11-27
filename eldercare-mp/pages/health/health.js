const api = require('../../api/index')
const { ensureElderly } = require('../../utils/auth')
const { getBaseUrl } = require('../../utils/config')
const util = require('../../utils/util')

const RECORD_TYPES = [
  { value: 1, name: '体检' },
  { value: 2, name: '就诊' },
  { value: 3, name: '自测' }
]

Page({
  data: {
    tab: 'record',
    profile: {},
    genderText: '',
    careTypeText: '',
    records: [],
    meds: [],
    loading: false,
    recordTypes: RECORD_TYPES.map((item) => item.name),
    showRecord: false,
    recordTypeIndex: 0,
    recordForm: {
      id: null,
      recordType: 1,
      recordDate: '',
      hospital: '',
      summary: '',
      reportUrl: ''
    },
    uploading: false,
    showMed: false,
    medForm: {
      id: null,
      drugName: '',
      dosage: '',
      frequency: '',
      startDate: '',
      endDate: '',
      remark: ''
    }
  },

  onShow() {
    if (!ensureElderly()) {
      return
    }
    this.loadProfile()
    this.loadRecords()
    this.loadMeds()
  },

  async loadProfile() {
    try {
      const res = await api.getProfileMe()
      const profile = (res && res.profile) || {}
      this.setData({
        profile,
        genderText: util.genderText(profile.gender),
        careTypeText: util.careTypeText(profile.careType)
      })
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  async loadRecords() {
    try {
      const res = await api.listHealthRecords({ page: 1, size: 50 })
      const records = ((res && res.records) || []).map((item) => ({
        id: item.id,
        recordType: item.recordType,
        typeText: util.recordTypeText(item.recordType),
        recordDate: item.recordDate || '',
        hospital: item.hospital || '',
        summary: item.summary || '',
        reportUrl: item.reportUrl || ''
      }))
      this.setData({ records })
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  async loadMeds() {
    try {
      const res = await api.listMedications({ page: 1, size: 50 })
      const meds = ((res && res.records) || []).map((item) => ({
        id: item.id,
        drugName: item.drugName,
        dosage: item.dosage || '',
        frequency: item.frequency || '',
        startDate: item.startDate || '',
        endDate: item.endDate || '',
        remark: item.remark || ''
      }))
      this.setData({ meds })
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  switchTab(e) {
    this.setData({ tab: e.currentTarget.dataset.tab })
  },

  /* -------------------- 体检就诊记录 -------------------- */

  openRecord() {
    this.setData({
      showRecord: true,
      recordTypeIndex: 0,
      recordForm: {
        id: null,
        recordType: 1,
        recordDate: util.today(),
        hospital: '',
        summary: '',
        reportUrl: ''
      }
    })
  },

  closeRecord() {
    this.setData({ showRecord: false })
  },

  editRecord(e) {
    const id = Number(e.currentTarget.dataset.id)
    const item = this.data.records.filter((r) => r.id === id)[0]
    if (!item) {
      return
    }
    let index = 0
    RECORD_TYPES.forEach((type, i) => {
      if (type.value === item.recordType) {
        index = i
      }
    })
    this.setData({
      showRecord: true,
      recordTypeIndex: index,
      recordForm: {
        id: item.id,
        recordType: item.recordType,
        recordDate: item.recordDate,
        hospital: item.hospital,
        summary: item.summary,
        reportUrl: item.reportUrl
      }
    })
  },

  onRecordType(e) {
    const index = Number(e.detail.value)
    this.setData({
      recordTypeIndex: index,
      ['recordForm.recordType']: RECORD_TYPES[index].value
    })
  },

  onRecordDate(e) {
    this.setData({ ['recordForm.recordDate']: e.detail.value })
  },

  onRecordField(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ ['recordForm.' + field]: e.detail.value })
  },

  chooseReport() {
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      success: async (res) => {
        const filePath = res.tempFiles[0].tempFilePath
        this.setData({ uploading: true })
        try {
          const uploaded = await api.uploadFile(filePath)
          this.setData({ ['recordForm.reportUrl']: uploaded.url })
          wx.showToast({ title: '报告已上传', icon: 'success' })
        } catch (e) {
          /* 错误提示已统一处理 */
        } finally {
          this.setData({ uploading: false })
        }
      }
    })
  },

  previewReport(e) {
    const url = e.currentTarget.dataset.url
    if (!url) {
      return
    }
    wx.previewImage({ urls: [getBaseUrl() + url] })
  },

  async saveRecord() {
    const form = this.data.recordForm
    if (!form.recordDate) {
      wx.showToast({ title: '请选择记录日期', icon: 'none' })
      return
    }
    const payload = {
      recordType: form.recordType,
      recordDate: form.recordDate,
      hospital: form.hospital,
      summary: form.summary,
      reportUrl: form.reportUrl
    }
    try {
      if (form.id) {
        await api.updateHealthRecord(form.id, payload)
      } else {
        await api.createHealthRecord(payload)
      }
      wx.showToast({ title: '已保存', icon: 'success' })
      this.setData({ showRecord: false })
      this.loadRecords()
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  deleteRecord(e) {
    const id = Number(e.currentTarget.dataset.id)
    wx.showModal({
      title: '删除记录',
      content: '确定删除这条记录吗？',
      success: async (res) => {
        if (!res.confirm) {
          return
        }
        try {
          await api.deleteHealthRecord(id)
          wx.showToast({ title: '已删除', icon: 'success' })
          this.loadRecords()
        } catch (err) {
          /* 错误提示已统一处理 */
        }
      }
    })
  },

  /* -------------------- 用药记录 -------------------- */

  openMed() {
    this.setData({
      showMed: true,
      medForm: {
        id: null,
        drugName: '',
        dosage: '',
        frequency: '',
        startDate: util.today(),
        endDate: '',
        remark: ''
      }
    })
  },

  closeMed() {
    this.setData({ showMed: false })
  },

  editMed(e) {
    const id = Number(e.currentTarget.dataset.id)
    const item = this.data.meds.filter((m) => m.id === id)[0]
    if (!item) {
      return
    }
    this.setData({ showMed: true, medForm: Object.assign({}, item) })
  },

  onMedField(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ ['medForm.' + field]: e.detail.value })
  },

  onMedDate(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ ['medForm.' + field]: e.detail.value })
  },

  async saveMed() {
    const form = this.data.medForm
    if (!(form.drugName || '').trim()) {
      wx.showToast({ title: '请填写药品名称', icon: 'none' })
      return
    }
    const payload = {
      drugName: form.drugName,
      dosage: form.dosage,
      frequency: form.frequency,
      startDate: form.startDate || null,
      endDate: form.endDate || null,
      remark: form.remark
    }
    try {
      if (form.id) {
        await api.updateMedication(form.id, payload)
      } else {
        await api.createMedication(payload)
      }
      wx.showToast({ title: '已保存', icon: 'success' })
      this.setData({ showMed: false })
      this.loadMeds()
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  deleteMed(e) {
    const id = Number(e.currentTarget.dataset.id)
    wx.showModal({
      title: '删除用药记录',
      content: '确定删除这条用药记录吗？',
      success: async (res) => {
        if (!res.confirm) {
          return
        }
        try {
          await api.deleteMedication(id)
          wx.showToast({ title: '已删除', icon: 'success' })
          this.loadMeds()
        } catch (err) {
          /* 错误提示已统一处理 */
        }
      }
    })
  },

  noop() {}
})
