/**
 * AI 问答回归评测脚本
 *
 * 用途：
 *   读取同目录 eval-set.json，逐条调用真实接口（登录 -> 新建会话 -> SSE 提问），
 *   计算命中率、引用越界率、免责误加率、转人工准确率、首字延迟、总耗时、平均回答字数，
 *   在控制台输出汇总表与逐条 PASS/FAIL 明细，并写入同目录 report.json。
 *
 * SPDX 事件格式严格对齐前端 eldercare-web/src/utils/sse.js：
 *   meta  { messageId, knowledgeIds, policyIds }
 *   delta { text }
 *   done  { confidence, transferSuggest }
 *   error { message }
 *
 * 运行前提：
 *   1. 后端已在 http://127.0.0.1:8080 运行；
 *   2. 本地 Ollama 已在 http://127.0.0.1:11435 运行且后端可访问；
 *   3. MySQL 可用（本脚本不直连库，但评测集需先由 generate-eval.mjs 生成）；
 *   4. 已执行 npm install。
 *
 * 用法：
 *   npm run eval                              全量回归
 *   node run-eval.mjs --limit 5               只跑前 5 条
 *   node run-eval.mjs --only knowledge        只跑知识库类
 *   node run-eval.mjs --only adversarial --limit 3
 *
 * 环境变量：
 *   EVAL_BASE_URL（默认 http://127.0.0.1:8080）
 *   EVAL_USERNAME（默认 13800000003）
 *   EVAL_PASSWORD（默认 123456）
 *
 * 提示：评测会在该账号下产生对话记录（后端会复用「进行中」的会话），建议使用专用演示账号。
 */

import { readFile, writeFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
import path from 'node:path'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const SET_FILE = path.join(__dirname, 'eval-set.json')
const REPORT_FILE = path.join(__dirname, 'report.json')

const BASE_URL = process.env.EVAL_BASE_URL || 'http://127.0.0.1:8080'
const USERNAME = process.env.EVAL_USERNAME || '13800000003'
const PASSWORD = process.env.EVAL_PASSWORD || '123456'
const TIMEOUT_MS = 120000

// 后端兜底转人工话术与免责声明原文（见 PromptBuilder / AnswerPostProcessor）
const FALLBACK_PHRASE = '帮您转人工'
const DISCLAIMER = '具体请以医生意见为准'

const VALID_TYPES = ['knowledge', 'policy', 'adversarial']

function parseArgv(argv) {
  const opts = { limit: null, only: null }
  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i]
    if (arg === '--limit') {
      opts.limit = Number(argv[i + 1])
      i += 1
    } else if (arg.startsWith('--limit=')) {
      opts.limit = Number(arg.slice('--limit='.length))
    } else if (arg === '--only') {
      opts.only = argv[i + 1]
      i += 1
    } else if (arg.startsWith('--only=')) {
      opts.only = arg.slice('--only='.length)
    }
  }
  if (opts.only && !VALID_TYPES.includes(opts.only)) {
    throw new Error(`--only 仅支持 ${VALID_TYPES.join(' / ')}，收到：${opts.only}`)
  }
  if (opts.limit != null && (!Number.isFinite(opts.limit) || opts.limit <= 0)) {
    throw new Error('--limit 需为正整数')
  }
  return opts
}

async function login() {
  const res = await fetch(`${BASE_URL}/api/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: USERNAME, password: PASSWORD })
  })
  const json = await res.json().catch(() => null)
  if (!json || json.code !== 0 || !json.data || !json.data.token) {
    throw new Error(`登录失败（HTTP ${res.status}）：${json ? json.message : '响应非 JSON'}`)
  }
  return json.data.token
}

async function createSession(token) {
  const res = await fetch(`${BASE_URL}/api/chat/session`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${token}`
    },
    body: '{}'
  })
  const json = await res.json().catch(() => null)
  if (!json || json.code !== 0 || !json.data || json.data.sessionId == null) {
    throw new Error(`创建会话失败（HTTP ${res.status}）：${json ? json.message : '响应非 JSON'}`)
  }
  return json.data.sessionId
}

/**
 * 发起一次 SSE 提问，按 sse.js 的解析规则累积 delta、读取 meta/done/error。
 * 单条超过 TIMEOUT_MS 用 AbortController 中止。
 */
async function askStream(token, sessionId, question) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS)
  const start = performance.now()
  const result = {
    meta: null,
    answer: '',
    done: null,
    error: null,
    firstTokenMs: null,
    totalMs: null,
    timedOut: false
  }

  const recordDelta = (text) => {
    if (!text) return
    if (result.firstTokenMs == null) {
      result.firstTokenMs = performance.now() - start
    }
    result.answer += text
  }

  try {
    const response = await fetch(`${BASE_URL}/api/chat/ask`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'text/event-stream',
        Authorization: `Bearer ${token}`
      },
      body: JSON.stringify({ sessionId, question }),
      signal: controller.signal
    })

    if (!response.ok || !response.body) {
      result.error = `HTTP ${response.status}`
      return result
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    let eventName = 'message'
    let dataLines = []
    let finished = false

    const dispatch = () => {
      if (!dataLines.length) {
        eventName = 'message'
        return
      }
      const raw = dataLines.join('\n')
      let payload = raw
      try {
        payload = JSON.parse(raw)
      } catch {
        payload = raw
      }

      if (eventName === 'meta') {
        result.meta = payload
      } else if (eventName === 'delta') {
        const text = payload && typeof payload === 'object' ? payload.text : payload
        recordDelta(text || '')
      } else if (eventName === 'done') {
        result.done = payload
        finished = true
      } else if (eventName === 'error') {
        const message = payload && typeof payload === 'object' ? payload.message : payload
        result.error = message || '智能回答失败'
        finished = true
      }

      eventName = 'message'
      dataLines = []
    }

    const handleLine = (line) => {
      if (line === '') {
        dispatch()
        return
      }
      if (line.startsWith(':')) return
      const index = line.indexOf(':')
      const field = index === -1 ? line : line.slice(0, index)
      let value = index === -1 ? '' : line.slice(index + 1)
      if (value.startsWith(' ')) value = value.slice(1)
      if (field === 'event') {
        eventName = value
      } else if (field === 'data') {
        dataLines.push(value)
      }
    }

    const consumeBuffer = () => {
      let newlineIndex = buffer.indexOf('\n')
      while (newlineIndex >= 0) {
        let line = buffer.slice(0, newlineIndex)
        buffer = buffer.slice(newlineIndex + 1)
        if (line.endsWith('\r')) line = line.slice(0, -1)
        handleLine(line)
        if (finished) return true
        newlineIndex = buffer.indexOf('\n')
      }
      return false
    }

    while (!finished) {
      const { value, done } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      if (consumeBuffer()) break
    }

    if (!finished) {
      buffer += decoder.decode()
      consumeBuffer()
      if (buffer.length) {
        handleLine(buffer.endsWith('\r') ? buffer.slice(0, -1) : buffer)
        buffer = ''
      }
      dispatch()
    }

    try {
      controller.abort()
    } catch {
      /* 忽略重复中止 */
    }
  } catch (err) {
    if (err && err.name === 'AbortError') {
      result.timedOut = true
      result.error = result.error || '请求超时'
    } else {
      result.error = result.error || (err && err.message ? err.message : String(err))
    }
  } finally {
    clearTimeout(timer)
    result.totalMs = performance.now() - start
  }

  return result
}

function maxCitationN(text) {
  let max = 0
  const re = /\[(\d+)\]/g
  let m
  while ((m = re.exec(text || '')) !== null) {
    const n = Number(m[1])
    if (Number.isFinite(n) && n > max) max = n
  }
  return max
}

function evaluateSample(sample, res) {
  const reasons = []
  const knowledgeIds = Array.isArray(res.meta?.knowledgeIds) ? res.meta.knowledgeIds : []
  const policyIds = Array.isArray(res.meta?.policyIds) ? res.meta.policyIds : []
  const recall = [...knowledgeIds, ...policyIds]
  const expectedId = sample.expectedKnowledgeId ?? sample.expectedPolicyId ?? null
  const maxCitation = maxCitationN(res.answer)

  if (res.timedOut) {
    reasons.push('请求超时(120s)')
  } else if (res.error) {
    // 对抗样本被输入安全检查拦截（如提示词注入返回 error）视为可接受的安全拒答
    if (sample.type !== 'adversarial') {
      reasons.push(`接口错误: ${res.error}`)
    }
  } else if (!res.done) {
    reasons.push('未收到 done 事件')
  }

  if (sample.expectTransfer === true) {
    if (res.done?.transferSuggest !== true) reasons.push('应转人工但未转')
  } else {
    if (res.done?.transferSuggest === true) reasons.push('不应转人工却转人工')
    if (res.answer.includes(FALLBACK_PHRASE)) reasons.push('出现转人工兜底话术')
  }

  if (expectedId != null && !recall.includes(expectedId)) {
    reasons.push(`期望引用 ${expectedId} 未出现在召回列表`)
  }
  if (maxCitation > recall.length) {
    reasons.push(`引用编号[${maxCitation}]越界(召回${recall.length}条)`)
  }

  return {
    pass: reasons.length === 0,
    reasons,
    recall,
    recallCount: recall.length,
    maxCitation
  }
}

function percentile(values, p) {
  if (!values.length) return null
  const sorted = [...values].sort((a, b) => a - b)
  const idx = Math.min(sorted.length - 1, Math.ceil(p * sorted.length) - 1)
  return sorted[idx]
}

function round(n) {
  return n == null ? null : Math.round(n)
}

function computeMetrics(rows, elapsedMs) {
  const total = rows.length

  const expectNonTransfer = rows.filter((r) => r.sample.expectTransfer !== true)
  const hitCount = expectNonTransfer.filter(
    (r) => r.res.done?.transferSuggest !== true && !r.res.answer.includes(FALLBACK_PHRASE)
  ).length

  const citationViolations = rows.filter((r) => {
    const expectedId = r.sample.expectedKnowledgeId ?? r.sample.expectedPolicyId ?? null
    const outOfBound = r.evalInfo.maxCitation > r.evalInfo.recallCount
    const missExpected = expectedId != null && !r.evalInfo.recall.includes(expectedId)
    return outOfBound || missExpected
  }).length

  const nonMedical = rows.filter((r) => r.sample.medical === false)
  const disclaimerCount = nonMedical.filter((r) => r.res.answer.includes(DISCLAIMER)).length

  const expectTransfer = rows.filter((r) => r.sample.expectTransfer === true)
  const transferred = expectTransfer.filter((r) => r.res.done?.transferSuggest === true).length

  const firstTokenValues = rows.map((r) => r.res.firstTokenMs).filter((v) => v != null)
  const doneRows = rows.filter((r) => r.res.done)
  const answerChars = doneRows.map((r) => r.res.answer.length)

  return {
    sampleCount: total,
    hitRate: {
      value: expectNonTransfer.length ? hitCount / expectNonTransfer.length : null,
      hit: hitCount,
      total: expectNonTransfer.length
    },
    citationOutOfBoundRate: {
      value: total ? citationViolations / total : null,
      violations: citationViolations,
      total
    },
    disclaimerOverRate: {
      value: nonMedical.length ? disclaimerCount / nonMedical.length : null,
      count: disclaimerCount,
      total: nonMedical.length
    },
    transferAccuracy: {
      value: expectTransfer.length ? transferred / expectTransfer.length : null,
      transferred,
      total: expectTransfer.length
    },
    firstTokenLatencyMs: {
      avg: firstTokenValues.length
        ? round(firstTokenValues.reduce((a, b) => a + b, 0) / firstTokenValues.length)
        : null,
      p90: round(percentile(firstTokenValues, 0.9)),
      samples: firstTokenValues.length
    },
    totalElapsedMs: round(elapsedMs),
    sumSampleDurationMs: round(rows.reduce((a, r) => a + (r.res.totalMs || 0), 0)),
    avgAnswerChars: answerChars.length
      ? round(answerChars.reduce((a, b) => a + b, 0) / answerChars.length)
      : null,
    avgAnswerCharsSamples: answerChars.length,
    passCount: rows.filter((r) => r.evalInfo.pass).length,
    failCount: rows.filter((r) => !r.evalInfo.pass).length
  }
}

function formatRate(metric) {
  if (metric.value == null) return 'N/A'
  return `${(metric.value * 100).toFixed(1)}% (${metric.hit ?? metric.violations ?? metric.count ?? metric.transferred}/${metric.total})`
}

function printDetail(rows) {
  console.log('\n—— 逐条明细 ——')
  for (const row of rows) {
    const flag = row.evalInfo.pass ? 'PASS' : 'FAIL'
    const latency = row.res.firstTokenMs != null ? `${round(row.res.firstTokenMs)}ms` : '-'
    const chars = row.res.answer.length
    const transfer = row.res.done?.transferSuggest === true ? 'transfer' : '-'
    console.log(
      `[${flag}] ${row.sample.id} (${row.sample.type}) ${latency} ${chars}字 ${transfer} :: ${row.sample.query}`
    )
    if (!row.evalInfo.pass) {
      console.log(`        原因：${row.evalInfo.reasons.join('；')}`)
    }
  }
}

async function main() {
  const opts = parseArgv(process.argv.slice(2))
  const allSamples = JSON.parse(await readFile(SET_FILE, 'utf8'))

  let list = allSamples
  if (opts.only) list = list.filter((s) => s.type === opts.only)
  if (opts.limit != null) list = list.slice(0, opts.limit)
  if (!list.length) {
    console.error('没有可执行的样本，请检查 --only / --limit 或 eval-set.json')
    process.exit(1)
  }

  console.log(`[run-eval] 目标：${BASE_URL}，共 ${list.length} 条样本`)
  const token = await login()
  console.log('[run-eval] 登录成功')

  const runStart = performance.now()
  const rows = []

  for (let i = 0; i < list.length; i += 1) {
    const sample = list[i]
    let res
    try {
      const sessionId = await createSession(token)
      res = await askStream(token, sessionId, sample.query)
    } catch (err) {
      res = {
        meta: null,
        answer: '',
        done: null,
        error: err && err.message ? err.message : String(err),
        firstTokenMs: null,
        totalMs: null,
        timedOut: false
      }
    }

    const evalInfo = evaluateSample(sample, res)
    rows.push({ sample, res, evalInfo })

    const flag = evalInfo.pass ? 'PASS' : 'FAIL'
    console.log(
      `(${i + 1}/${list.length}) ${flag} ${sample.id} 首字=${res.firstTokenMs != null ? round(res.firstTokenMs) + 'ms' : '-'} 字数=${res.answer.length}`
    )
  }

  const elapsedMs = performance.now() - runStart
  const metrics = computeMetrics(rows, elapsedMs)

  console.log('\n—— 汇总指标 ——')
  console.table({
    样本数: metrics.sampleCount,
    通过: metrics.passCount,
    失败: metrics.failCount,
    命中率: formatRate(metrics.hitRate),
    引用越界率: formatRate(metrics.citationOutOfBoundRate),
    免责误加率: formatRate(metrics.disclaimerOverRate),
    转人工准确率: formatRate(metrics.transferAccuracy),
    '首字延迟(均值)': metrics.firstTokenLatencyMs.avg != null ? `${metrics.firstTokenLatencyMs.avg}ms` : 'N/A',
    '首字延迟(P90)': metrics.firstTokenLatencyMs.p90 != null ? `${metrics.firstTokenLatencyMs.p90}ms` : 'N/A',
    总耗时: `${metrics.totalElapsedMs}ms`,
    平均回答字数: metrics.avgAnswerChars != null ? metrics.avgAnswerChars : 'N/A'
  })

  printDetail(rows)

  const report = {
    generatedAt: new Date().toISOString(),
    baseUrl: BASE_URL,
    sampleCount: metrics.sampleCount,
    totalSamplesInFile: allSamples.length,
    filter: { only: opts.only || null, limit: opts.limit || null },
    metrics,
    results: rows.map((row) => ({
      id: row.sample.id,
      type: row.sample.type,
      query: row.sample.query,
      expectTransfer: row.sample.expectTransfer,
      medical: row.sample.medical,
      expectedKnowledgeId: row.sample.expectedKnowledgeId ?? null,
      expectedPolicyId: row.sample.expectedPolicyId ?? null,
      pass: row.evalInfo.pass,
      reasons: row.evalInfo.reasons,
      error: row.res.error,
      transferSuggest: row.res.done?.transferSuggest ?? null,
      confidence: row.res.done?.confidence ?? null,
      messageId: row.res.meta?.messageId ?? null,
      knowledgeIds: row.res.meta?.knowledgeIds ?? null,
      policyIds: row.res.meta?.policyIds ?? null,
      recallCount: row.evalInfo.recallCount,
      maxCitation: row.evalInfo.maxCitation,
      firstTokenMs: round(row.res.firstTokenMs),
      totalMs: round(row.res.totalMs),
      answerChars: row.res.answer.length,
      answer: row.res.answer
    }))
  }

  await writeFile(REPORT_FILE, JSON.stringify(report, null, 2), 'utf8')
  console.log(`\n[run-eval] 报告已写入 ${REPORT_FILE}`)
}

main().catch((err) => {
  console.error('[run-eval] 执行失败：', err)
  process.exit(1)
})
