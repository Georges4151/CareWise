const { getWsUrl } = require('./config')
const { getToken } = require('./request')

/**
 * 轻量 STOMP 客户端，只实现订阅与接收，发送统一走 HTTP 接口。
 * 连接地址 /ws?token=xxx，主题形如 /topic/user/{id}/reply。
 */
function createStomp(options) {
  const opts = options || {}
  const token = getToken()
  let socket = null
  let connected = false
  let closedByUser = false
  let retry = 0
  let buffer = ''
  let subId = 0
  const subscriptions = []

  function sendFrame(command, headers, body) {
    if (!socket) {
      return false
    }
    let frame = command + '\n'
    const h = headers || {}
    Object.keys(h).forEach((key) => {
      frame += key + ':' + h[key] + '\n'
    })
    frame += '\n' + (body || '') + '\u0000'
    socket.send({ data: frame })
    return true
  }

  function handleFrame(raw) {
    const text = raw.replace(/\u0000/g, '').trim()
    if (!text) {
      return
    }
    const split = text.indexOf('\n\n')
    const head = split === -1 ? text : text.slice(0, split)
    const body = split === -1 ? '' : text.slice(split + 2)
    const lines = head.split('\n')
    const command = lines.shift()
    const headers = {}
    lines.forEach((line) => {
      const index = line.indexOf(':')
      if (index > 0) {
        headers[line.slice(0, index)] = line.slice(index + 1)
      }
    })

    if (command === 'CONNECTED') {
      connected = true
      retry = 0
      subscriptions.forEach((item) => {
        sendFrame('SUBSCRIBE', { id: 'sub-' + item.id, destination: item.destination })
      })
      if (opts.onState) {
        opts.onState('open')
      }
    } else if (command === 'MESSAGE') {
      let payload = null
      try {
        payload = JSON.parse(body)
      } catch (e) {
        payload = null
      }
      if (payload && opts.onMessage) {
        opts.onMessage(payload)
      }
    } else if (command === 'ERROR') {
      if (opts.onError) {
        opts.onError(headers.message || '实时连接异常')
      }
    }
  }

  function consume(data) {
    if (typeof data !== 'string') {
      return
    }
    buffer += data
    let index = buffer.indexOf('\u0000')
    while (index >= 0) {
      const frame = buffer.slice(0, index + 1)
      buffer = buffer.slice(index + 1)
      handleFrame(frame)
      index = buffer.indexOf('\u0000')
    }
  }

  function connect() {
    closedByUser = false
    socket = wx.connectSocket({ url: getWsUrl(token), fail() {} })
    socket.onOpen(() => {
      sendFrame('CONNECT', {
        'accept-version': '1.2',
        'heart-beat': '0,0',
        Authorization: 'Bearer ' + token
      })
    })
    socket.onMessage((res) => consume(res.data))
    socket.onError(() => {
      if (opts.onState) {
        opts.onState('error')
      }
    })
    socket.onClose(() => {
      connected = false
      if (opts.onState) {
        opts.onState('close')
      }
      if (!closedByUser && retry < 3) {
        retry += 1
        setTimeout(connect, 3000)
      }
    })
  }

  connect()

  return {
    subscribe(destination) {
      subId += 1
      subscriptions.push({ id: subId, destination })
      if (connected) {
        sendFrame('SUBSCRIBE', { id: 'sub-' + subId, destination })
      }
    },
    isConnected() {
      return connected
    },
    close() {
      closedByUser = true
      subscriptions.length = 0
      if (socket) {
        try {
          sendFrame('DISCONNECT', {})
          socket.close({})
        } catch (e) {
          /* 忽略关闭异常 */
        }
        socket = null
      }
    }
  }
}

module.exports = {
  createStomp
}
