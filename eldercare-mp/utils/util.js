function pad(num) {
  return num < 10 ? '0' + num : '' + num
}

function formatTime(value) {
  if (!value) {
    return ''
  }
  const text = String(value).replace('T', ' ')
  const date = new Date(text.replace(/-/g, '/'))
  if (isNaN(date.getTime())) {
    return String(value).slice(0, 16)
  }
  const now = new Date()
  const sameDay = date.getFullYear() === now.getFullYear()
    && date.getMonth() === now.getMonth()
    && date.getDate() === now.getDate()
  if (sameDay) {
    return '今天 ' + pad(date.getHours()) + ':' + pad(date.getMinutes())
  }
  return (date.getMonth() + 1) + '-' + pad(date.getDate()) + ' ' + pad(date.getHours()) + ':' + pad(date.getMinutes())
}

function today() {
  const now = new Date()
  return now.getFullYear() + '-' + pad(now.getMonth() + 1) + '-' + pad(now.getDate())
}

function maskPhone(phone) {
  if (!phone || phone.length < 7) {
    return phone || ''
  }
  return phone.slice(0, 3) + '****' + phone.slice(-4)
}

function recordTypeText(type) {
  const map = { 1: '体检', 2: '就诊', 3: '自测' }
  return map[Number(type)] || '记录'
}

function mealTypeText(type) {
  const map = { 1: '早餐', 2: '午餐', 3: '晚餐', 4: '加餐' }
  return map[Number(type)] || '餐食'
}

function sessionStatusText(status) {
  const map = { 0: '排队中', 1: 'AI 问答', 2: '人工服务中', 3: '已结束', 4: '已超时' }
  return map[Number(status)] || '未知'
}

function genderText(gender) {
  const map = { 1: '男', 2: '女' }
  return map[Number(gender)] || '未填写'
}

function careTypeText(type) {
  const map = { 1: '独居', 2: '与配偶同住', 3: '与子女同住', 4: '养老机构' }
  return map[Number(type)] || '未填写'
}

function parseIds(raw) {
  if (!raw) {
    return []
  }
  if (Array.isArray(raw)) {
    return raw.map((item) => Number(item)).filter((item) => !isNaN(item))
  }
  return String(raw)
    .split(/[^\d]+/)
    .filter(Boolean)
    .map((item) => Number(item))
}

module.exports = {
  formatTime,
  today,
  maskPhone,
  recordTypeText,
  mealTypeText,
  sessionStatusText,
  genderText,
  careTypeText,
  parseIds
}
