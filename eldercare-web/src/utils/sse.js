/**
 * SSE 流式问答。
 *
 * 后端接口：POST /api/chat/ask，请求体 { sessionId, question }，
 * 事件顺序：meta -> delta（多次）-> done，异常时下发 error。
 * 事件数据结构：
 *   meta  { messageId, knowledgeIds, policyIds }
 *   delta { text }
 *   done  { confidence, transferSuggest }
 *   error { message }
 */
export function askQuestionStream(options = {}) {
  const {
    sessionId,
    question,
    onMeta,
    onDelta,
    onDone,
    onError,
    signal: externalSignal
  } = options

  const controller = new AbortController()
  if (externalSignal) {
    if (externalSignal.aborted) {
      controller.abort()
    } else {
      externalSignal.addEventListener('abort', () => controller.abort(), { once: true })
    }
  }

  const token = localStorage.getItem('ec_token') || ''
  let finished = false

  const finish = () => {
    finished = true
    try {
      controller.abort()
    } catch (e) {
      /* 忽略重复中止 */
    }
  }

  const run = async () => {
    try {
      const response = await fetch('/api/chat/ask', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Accept: 'text/event-stream',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify({ sessionId, question }),
        signal: controller.signal
      })

      if (response.status === 401) {
        localStorage.removeItem('ec_token')
        localStorage.removeItem('ec_user')
        const current = `${window.location.pathname}${window.location.search}`
        window.location.href = `/login?redirect=${encodeURIComponent(current)}`
        return
      }

      if (!response.ok || !response.body) {
        onError && onError('服务暂时不可用，请稍后再试')
        return
      }

      const reader = response.body.getReader()
      const decoder = new TextDecoder('utf-8')
      let buffer = ''
      let eventName = 'message'
      let dataLines = []

      const dispatch = () => {
        if (!dataLines.length) {
          eventName = 'message'
          return
        }
        const raw = dataLines.join('\n')
        let payload = raw
        try {
          payload = JSON.parse(raw)
        } catch (e) {
          payload = raw
        }

        if (eventName === 'meta') {
          onMeta && onMeta(payload)
        } else if (eventName === 'delta') {
          const text = payload && typeof payload === 'object' ? payload.text : payload
          onDelta && onDelta(text || '')
        } else if (eventName === 'done') {
          onDone && onDone(payload)
          finish()
        } else if (eventName === 'error') {
          const message = payload && typeof payload === 'object' ? payload.message : payload
          onError && onError(message || '智能回答失败，请稍后再试')
          finish()
        }

        eventName = 'message'
        dataLines = []
      }

      /** 处理单行；空行代表一个事件结束 */
      const handleLine = (line) => {
        if (line === '') {
          dispatch()
          return
        }
        if (line.startsWith(':')) {
          return
        }
        const index = line.indexOf(':')
        const field = index === -1 ? line : line.slice(0, index)
        let value = index === -1 ? '' : line.slice(index + 1)
        if (value.startsWith(' ')) {
          value = value.slice(1)
        }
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
          if (line.endsWith('\r')) {
            line = line.slice(0, -1)
          }
          handleLine(line)
          if (finished) {
            return true
          }
          newlineIndex = buffer.indexOf('\n')
        }
        return false
      }

      while (!finished) {
        const { value, done } = await reader.read()
        if (done) {
          break
        }
        buffer += decoder.decode(value, { stream: true })
        if (consumeBuffer()) {
          break
        }
      }

      if (!finished) {
        buffer += decoder.decode()
        // 处理最后一个跨 chunk 的半行数据
        consumeBuffer()
        if (buffer.length) {
          handleLine(buffer.endsWith('\r') ? buffer.slice(0, -1) : buffer)
          buffer = ''
        }
        dispatch()
      }
    } catch (error) {
      if (error && error.name === 'AbortError') {
        return
      }
      onError && onError('网络不太好，稍后再试')
    }
  }

  run()

  return {
    abort: () => {
      finish()
    }
  }
}
