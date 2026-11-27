const { getBaseUrl } = require('./config')
const { getToken, redirectToLogin, buildHeader } = require('./request')

/** 增量 UTF-8 解码，兼容多字节字符被切到两个分片的情况 */
function createUtf8Decoder() {
  let pending = new Uint8Array(0)

  function decode(bytes) {
    let out = ''
    let i = 0
    while (i < bytes.length) {
      const b = bytes[i]
      if (b < 0x80) {
        out += String.fromCharCode(b)
        i += 1
      } else if (b >= 0xc0 && b < 0xe0) {
        if (i + 1 >= bytes.length) break
        out += String.fromCharCode(((b & 0x1f) << 6) | (bytes[i + 1] & 0x3f))
        i += 2
      } else if (b >= 0xe0 && b < 0xf0) {
        if (i + 2 >= bytes.length) break
        out += String.fromCharCode(((b & 0x0f) << 12) | ((bytes[i + 1] & 0x3f) << 6) | (bytes[i + 2] & 0x3f))
        i += 3
      } else if (b >= 0xf0) {
        if (i + 3 >= bytes.length) break
        let cp = ((b & 0x07) << 18) | ((bytes[i + 1] & 0x3f) << 12) | ((bytes[i + 2] & 0x3f) << 6) | (bytes[i + 3] & 0x3f)
        cp -= 0x10000
        out += String.fromCharCode(0xd800 + (cp >> 10), 0xdc00 + (cp & 0x3ff))
        i += 4
      } else {
        i += 1
      }
    }
    pending = bytes.slice(i)
    return out
  }

  return {
    feed(arrayBuffer) {
      const incoming = new Uint8Array(arrayBuffer)
      const merged = new Uint8Array(pending.length + incoming.length)
      merged.set(pending, 0)
      merged.set(incoming, pending.length)
      return decode(merged)
    }
  }
}

function createSseParser(handlers) {
  let buffer = ''
  let eventName = 'message'
  let dataLines = []

  function dispatch() {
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
    if (eventName === 'meta' && handlers.onMeta) {
      handlers.onMeta(payload)
    } else if (eventName === 'delta' && handlers.onDelta) {
      const text = payload && typeof payload === 'object' ? payload.text : payload
      handlers.onDelta(text || '')
    } else if (eventName === 'done' && handlers.onDone) {
      handlers.onDone(payload)
    } else if (eventName === 'error' && handlers.onError) {
      const message = payload && typeof payload === 'object' ? payload.message : payload
      handlers.onError(message || '智能回答失败，请稍后再试')
    }
    eventName = 'message'
    dataLines = []
  }

  function handleLine(line) {
    if (line === '') {
      dispatch()
      return
    }
    if (line.charAt(0) === ':') {
      return
    }
    const index = line.indexOf(':')
    const field = index === -1 ? line : line.slice(0, index)
    let value = index === -1 ? '' : line.slice(index + 1)
    if (value.charAt(0) === ' ') {
      value = value.slice(1)
    }
    if (field === 'event') {
      eventName = value
    } else if (field === 'data') {
      dataLines.push(value)
    }
  }

  return {
    push(text) {
      if (!text) {
        return
      }
      buffer += text
      let index = buffer.indexOf('\n')
      while (index >= 0) {
        let line = buffer.slice(0, index)
        buffer = buffer.slice(index + 1)
        if (line.charAt(line.length - 1) === '\r') {
          line = line.slice(0, -1)
        }
        handleLine(line)
        index = buffer.indexOf('\n')
      }
    },
    flush() {
      if (buffer) {
        let line = buffer
        if (line.charAt(line.length - 1) === '\r') {
          line = line.slice(0, -1)
        }
        buffer = ''
        handleLine(line)
      }
      dispatch()
    }
  }
}

/**
 * 流式提问，返回 { abort }。
 * 优先使用分块接收；低版本基础库降级为整段返回。
 */
function askStream(options) {
  const opts = options || {}
  const token = getToken()
  let finished = false
  let gotChunk = false
  let task = null

  function finish() {
    finished = true
  }

  const parser = createSseParser({
    onMeta(payload) {
      if (!finished && opts.onMeta) {
        opts.onMeta(payload)
      }
    },
    onDelta(text) {
      if (!finished && opts.onDelta) {
        opts.onDelta(text)
      }
    },
    onDone(payload) {
      if (finished) {
        return
      }
      finish()
      if (opts.onDone) {
        opts.onDone(payload)
      }
    },
    onError(message) {
      if (finished) {
        return
      }
      finish()
      if (opts.onError) {
        opts.onError(message)
      }
    }
  })

  const decoder = createUtf8Decoder()

  task = wx.request({
    url: getBaseUrl() + '/api/chat/ask',
    method: 'POST',
    data: { sessionId: opts.sessionId, question: opts.question },
    header: buildHeader({ Accept: 'text/event-stream', Authorization: token ? 'Bearer ' + token : '' }),
    enableChunked: true,
    responseType: 'text',
    timeout: 120000,
    success(res) {
      if (res.statusCode === 401) {
        redirectToLogin()
        return
      }
      if (!gotChunk && typeof res.data === 'string') {
        parser.push(res.data)
      }
      try {
        parser.flush()
      } catch (e) {
        /* 已经结束 */
      }
      if (!finished) {
        finish()
        if (opts.onError) {
          opts.onError('回答中断了，请稍后再试')
        }
      }
    },
    fail() {
      if (!finished) {
        finish()
        if (opts.onError) {
          opts.onError('网络不太好，稍后再试')
        }
      }
    }
  })

  if (task && typeof task.onChunkReceived === 'function') {
    task.onChunkReceived((res) => {
      gotChunk = true
      if (!finished) {
        parser.push(decoder.feed(res.data))
      }
    })
  }

  return {
    abort() {
      finish()
      if (task && typeof task.abort === 'function') {
        task.abort()
      }
    }
  }
}

module.exports = {
  askStream,
  createUtf8Decoder,
  createSseParser
}
