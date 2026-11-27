const api = require('../../api/index')
const { getUser } = require('../../utils/request')
const { ensureElderly } = require('../../utils/auth')
const { askStream } = require('../../utils/sse')
const { createStomp } = require('../../utils/stomp')
const util = require('../../utils/util')

const STATUS_QUEUE = 0
const STATUS_AI = 1
const STATUS_HUMAN = 2
const STATUS_END = 3
const STATUS_TIMEOUT = 4

function buildRefs(knowledgeIds, policyIds) {
  const refs = []
  util.parseIds(knowledgeIds).forEach((id) => {
    refs.push({ type: 'knowledge', id, label: '知识 ' + id })
  })
  util.parseIds(policyIds).forEach((id) => {
    refs.push({ type: 'policy', id, label: '政策 ' + id })
  })
  return refs
}

function nowText() {
  const d = new Date()
  const p = (n) => (n < 10 ? '0' + n : '' + n)
  return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate())
    + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds())
}

function toViewMessage(raw) {
  return {
    key: 'm' + raw.id,
    id: raw.id,
    senderType: raw.senderType,
    content: raw.content || '',
    time: util.formatTime(raw.createTime),
    refs: buildRefs(raw.refKnowledgeIds, raw.refPolicyIds),
    streaming: false,
    error: false
  }
}

Page({
  data: {
    sessionId: null,
    status: STATUS_AI,
    statusText: 'AI 问答',
    messages: [],
    inputText: '',
    inputHint: '说说您想了解的问题',
    streaming: false,
    sending: false,
    scrollInto: '',
    similar: [],
    lastQuestion: '',
    canFavorite: false,
    showTransfer: false,
    transferReason: '',
    showEval: false,
    evalRating: 5,
    evalContent: '',
    evaluating: false
  },

  onLoad(options) {
    if (!ensureElderly()) {
      return
    }
    this.user = getUser() || {}
    this.msgSeq = 0
    this.botToggle = false
    this.aiIndex = -1
    this.aiContent = ''
    this.aiMeta = null
    this.pendingQuestion = options.question ? decodeURIComponent(options.question) : ''
    this.pollTimer = null
    this.stomp = null
    this.lastRemoteId = 0

    if (options.sessionId) {
      this.setData({ sessionId: Number(options.sessionId) })
      this.init()
    } else {
      this.init()
    }
  },

  onUnload() {
    this.stopPolling()
    this.stopStream()
    if (this.stomp) {
      this.stomp.close()
      this.stomp = null
    }
  },

  onHide() {
    this.stopPolling()
  },

  onShow() {
    if (this.data.sessionId && (this.data.status === STATUS_QUEUE || this.data.status === STATUS_HUMAN)) {
      this.startHumanMode()
    }
  },

  async init() {
    try {
      if (!this.data.sessionId) {
        const created = await api.createSession({ source: '小程序问答' })
        this.setData({
          sessionId: created.sessionId,
          status: created.status == null ? STATUS_AI : created.status
        })
      }
      this.syncStatus(this.data.status)
      await this.loadMessages()
      if (this.data.status === STATUS_QUEUE || this.data.status === STATUS_HUMAN) {
        this.startHumanMode()
      }
      if (this.pendingQuestion) {
        const question = this.pendingQuestion
        this.pendingQuestion = ''
        this.ask(question)
      }
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  syncStatus(status) {
    const value = Number(status)
    const text = util.sessionStatusText(value)
    let hint = '说说您想了解的问题'
    if (value === STATUS_QUEUE) {
      hint = '正在为您排队，客服接入后会尽快回复'
    } else if (value === STATUS_HUMAN) {
      hint = '输入消息，发送给客服'
    }
    this.setData({ status: value, statusText: text, inputHint: hint })
  },

  async loadMessages() {
    if (!this.data.sessionId) {
      return
    }
    try {
      const res = await api.listSessionMessages(this.data.sessionId, { page: 1, size: 50 })
      const records = (res && res.records) || []
      const messages = mapRecords(records, this.data.messages)
      if (!messages.length) {
        messages.push({
          key: 'welcome',
          id: 0,
          senderType: 4,
          content: '您好，我是养老小助手，政策和健康问题都可以问我。',
          time: util.formatTime(nowText()),
          refs: [],
          feedback: 0,
          streaming: false,
          error: false
        })
      }
      let lastQuestion = ''
      let lastAnswer = ''
      records.forEach((item) => {
        if (item.senderType === 1) {
          lastQuestion = item.content || ''
        } else if (item.senderType === 2) {
          lastAnswer = item.content || ''
        }
      })
      this.lastRemoteId = records.length ? records[records.length - 1].id : 0
      this.setData({
        messages,
        lastQuestion,
        canFavorite: !!lastQuestion
      })
      this.scrollBottom()
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  async refreshSession() {
    if (!this.data.sessionId) {
      return
    }
    try {
      const detail = await api.getSessionDetail(this.data.sessionId)
      if (!detail) {
        return
      }
      if (detail.status !== this.data.status) {
        this.syncStatus(detail.status)
        if (detail.status === STATUS_QUEUE || detail.status === STATUS_HUMAN) {
          this.startHumanMode()
        } else if (detail.status === STATUS_END || detail.status === STATUS_TIMEOUT) {
          this.stopPolling()
        }
      }
    } catch (e) {
      /* 轮询失败忽略 */
    }
  },

  startHumanMode() {
    if (!this.pollTimer) {
      this.pollTimer = setInterval(() => {
        this.refreshSession()
        this.pollMessages()
      }, 5000)
    }
    if (!this.stomp && this.user && this.user.id) {
      this.stomp = createStomp({
        onMessage: (payload) => this.onWsMessage(payload),
        onState: () => {}
      })
      this.stomp.subscribe('/topic/user/' + this.user.id + '/reply')
    }
  },

  stopPolling() {
    if (this.pollTimer) {
      clearInterval(this.pollTimer)
      this.pollTimer = null
    }
  },

  async pollMessages() {
    if (!this.data.sessionId || this.data.streaming) {
      return
    }
    try {
      const res = await api.listSessionMessages(this.data.sessionId, { page: 1, size: 50 })
      const records = (res && res.records) || []
      const lastId = records.length ? records[records.length - 1].id : 0
      if (lastId && lastId !== this.lastRemoteId) {
        this.lastRemoteId = lastId
        const messages = mapRecords(records, this.data.messages)
        let lastQuestion = this.data.lastQuestion
        let lastAnswer = ''
        records.forEach((item) => {
          if (item.senderType === 1) {
            lastQuestion = item.content || ''
          } else if (item.senderType === 2 || item.senderType === 3) {
            lastAnswer = item.content || ''
          }
        })
        this.setData({ messages, lastQuestion, canFavorite: !!lastQuestion })
        this.scrollBottom()
      }
    } catch (e) {
      /* 轮询失败忽略 */
    }
  },

  onWsMessage(payload) {
    if (!payload || Number(payload.sessionId) !== Number(this.data.sessionId)) {
      return
    }
    if (payload.senderType === 1) {
      return
    }
    if (payload.id && payload.id <= this.lastRemoteId) {
      return
    }
    this.lastRemoteId = payload.id || this.lastRemoteId
    const messages = this.data.messages.concat({
      key: 'ws' + (payload.id || Date.now()),
      id: payload.id,
      senderType: payload.senderType || 3,
      content: payload.content || '',
      time: util.formatTime(payload.createTime),
      refs: [],
      streaming: false,
      error: false
    })
    this.setData({ messages })
    this.scrollBottom()
  },

  onInput(e) {
    this.setData({ inputText: e.detail.value })
  },

  send() {
    const text = (this.data.inputText || '').trim()
    if (!text || this.data.sending || this.data.streaming) {
      return
    }
    if (this.data.status === STATUS_END || this.data.status === STATUS_TIMEOUT) {
      wx.showToast({ title: '本次咨询已结束', icon: 'none' })
      return
    }
    this.setData({ inputText: '' })
    if (this.data.status === STATUS_AI) {
      this.ask(text)
    } else {
      this.sendHuman(text)
    }
  },

  appendLocal(senderType, content) {
    this.msgSeq += 1
    const messages = this.data.messages.concat({
      key: 'local' + this.msgSeq,
      id: 0,
      senderType,
      content,
      time: util.formatTime(nowText()),
      refs: [],
      streaming: false,
      error: false
    })
    this.setData({ messages })
    this.scrollBottom()
  },

  async sendHuman(text) {
    this.setData({ sending: true })
    this.appendLocal(1, text)
    try {
      await api.sendHumanMessage(this.data.sessionId, text)
    } catch (e) {
      /* 错误提示已统一处理 */
    } finally {
      this.setData({ sending: false })
    }
  },

  ask(question) {
    const text = (question || '').trim()
    if (!text || this.data.streaming) {
      return
    }
    if (this.data.status === STATUS_HUMAN || this.data.status === STATUS_QUEUE) {
      this.sendHuman(text)
      return
    }
    if (this.data.status === STATUS_END || this.data.status === STATUS_TIMEOUT) {
      wx.showToast({ title: '本次咨询已结束，可在咨询记录里发起新咨询', icon: 'none' })
      return
    }
    this.appendLocal(1, text)
    this.msgSeq += 1
    this.aiContent = ''
    this.aiMeta = null
    const messages = this.data.messages.concat({
      key: 'ai' + this.msgSeq,
      id: 0,
      senderType: 2,
      content: '',
      time: util.formatTime(nowText()),
      refs: [],
      feedback: 0,
      streaming: true,
      error: false
    })
    this.aiIndex = messages.length - 1
    this.setData({
      messages,
      streaming: true,
      similar: [],
      lastQuestion: text,
      canFavorite: false
    })
    this.scrollBottom()

    this.stream = askStream({
      sessionId: this.data.sessionId,
      question: text,
      onMeta: (meta) => {
        this.aiMeta = meta || null
        const refs = meta ? buildRefs(meta.knowledgeIds, meta.policyIds) : []
        this.setData({
          ['messages[' + this.aiIndex + '].refs']: refs,
          ['messages[' + this.aiIndex + '].id']: meta ? meta.messageId : 0
        })
      },
      onDelta: (chunk) => {
        this.aiContent += chunk
        this.setData({ ['messages[' + this.aiIndex + '].content']: this.aiContent })
        this.scrollBottom()
      },
      onDone: (payload) => {
        const info = payload || {}
        this.setData({
          ['messages[' + this.aiIndex + '].streaming']: false,
          streaming: false,
          canFavorite: !!this.aiContent
        })
        this.lastAnswer = this.aiContent
        this.refreshSession()
        this.loadSimilar(text)
        if (info.transferSuggest) {
          wx.showToast({ title: '这个问题建议转人工客服', icon: 'none' })
        }
      },
      onError: (message) => {
        const content = this.aiContent
          ? this.aiContent + '\n（回答中断了，请稍后再试）'
          : (message || '智能回答失败，请稍后再试')
        this.setData({
          ['messages[' + this.aiIndex + '].content']: content,
          ['messages[' + this.aiIndex + '].streaming']: false,
          ['messages[' + this.aiIndex + '].error']: true,
          streaming: false,
          canFavorite: !!this.aiContent
        })
      }
    })
  },

  stopStream() {
    if (this.stream) {
      this.stream.abort()
      this.stream = null
    }
    if (this.data.streaming) {
      this.setData({ streaming: false })
    }
  },

  async loadSimilar(question) {
    try {
      const list = await api.listSimilarQuestions(question)
      this.setData({ similar: list || [] })
    } catch (e) {
      /* 忽略 */
    }
  },

  useSimilar(e) {
    const question = e.currentTarget.dataset.question
    if (question) {
      this.ask(question)
    }
  },

  scrollBottom() {
    this.botToggle = !this.botToggle
    this.setData({ scrollInto: this.botToggle ? 'bot-a' : 'bot-b' })
  },

  openRef(e) {
    const { type, id } = e.currentTarget.dataset
    if (type === 'policy' && id) {
      wx.navigateTo({ url: '/pages/policy/detail?id=' + id })
      return
    }
    wx.showToast({ title: '该回答参考了知识库内容', icon: 'none' })
  },

  onFeedbackUseful(e) {
    const index = Number(e.currentTarget.dataset.index)
    this.submitFeedback(index, 1, '')
  },

  onFeedbackUseless(e) {
    const index = Number(e.currentTarget.dataset.index)
    const message = this.data.messages[index]
    if (!message || !message.id || message.feedback) {
      return
    }
    const labels = ['答非所问', '信息过时', '看不懂', '涉及医疗不敢信', '其他']
    const codes = ['irrelevant', 'outdated', 'confusing', 'medical', 'other']
    wx.showActionSheet({
      itemList: labels,
      success: (res) => {
        const reason = codes[res.tapIndex] || 'other'
        this.submitFeedback(index, -1, reason)
      }
    })
  },

  async submitFeedback(index, rating, reason) {
    const message = this.data.messages[index]
    if (!message || !message.id || message.feedback) {
      return
    }
    try {
      await api.submitMessageFeedback(message.id, { rating, reason: reason || '', remark: '' })
      this.setData({ ['messages[' + index + '].feedback']: rating })
      wx.showToast({ title: '感谢您的反馈', icon: 'none' })
    } catch (e) {
      /* 失败提示已由请求层统一处理 */
    }
  },

  async favorite() {
    const question = this.data.lastQuestion
    if (!question) {
      return
    }
    try {
      await api.addFavoriteQuestion({ question })
      wx.showToast({ title: '已收藏', icon: 'success' })
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  openTransfer() {
    if (this.data.status === STATUS_HUMAN) {
      wx.showToast({ title: '已经在人工服务中', icon: 'none' })
      return
    }
    if (this.data.status === STATUS_END || this.data.status === STATUS_TIMEOUT) {
      wx.showToast({ title: '本次咨询已结束', icon: 'none' })
      return
    }
    this.setData({ showTransfer: true, transferReason: '' })
  },

  closeTransfer() {
    this.setData({ showTransfer: false })
  },

  onTransferReason(e) {
    this.setData({ transferReason: e.detail.value })
  },

  async confirmTransfer() {
    if (this.data.status === STATUS_AI && this.data.streaming) {
      wx.showToast({ title: '请等回答完成后再转人工', icon: 'none' })
      return
    }
    const requestId = 'mp-' + Date.now() + '-' + Math.floor(Math.random() * 10000)
    try {
      wx.showLoading({ title: '正在转接' })
      const res = await api.transferToAgent(this.data.sessionId, {
        reason: this.data.transferReason,
        requestId
      })
      wx.hideLoading()
      this.setData({ showTransfer: false })
      const status = res && res.online ? STATUS_HUMAN : STATUS_QUEUE
      this.syncStatus(status)
      wx.showToast({ title: (res && res.message) || (res && res.online ? '客服已接入' : '已提交，请稍候'), icon: 'none' })
      this.startHumanMode()
      this.loadMessages()
    } catch (e) {
      wx.hideLoading()
    }
  },

  openEval() {
    this.setData({ showEval: true, evalRating: 5, evalContent: '' })
  },

  closeEval() {
    this.setData({ showEval: false })
  },

  setRating(e) {
    this.setData({ evalRating: Number(e.currentTarget.dataset.value) })
  },

  onEvalContent(e) {
    this.setData({ evalContent: e.detail.value })
  },

  async submitEval() {
    if (this.data.evaluating) {
      return
    }
    this.setData({ evaluating: true })
    try {
      await api.submitEvaluation(this.data.sessionId, {
        rating: this.data.evalRating,
        content: this.data.evalContent
      })
      wx.showToast({ title: '感谢您的评价', icon: 'success' })
      this.setData({ showEval: false })
    } catch (e) {
      /* 错误提示已统一处理 */
    } finally {
      this.setData({ evaluating: false })
    }
  },

  goSessions() {
    wx.navigateTo({ url: '/pages/sessions/sessions' })
  },

  noop() {}
})
