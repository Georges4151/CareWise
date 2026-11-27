import { Client } from '@stomp/stompjs'

const MAX_RETRY = 5
const RETRY_DELAY = 5000

let client = null
let retryCount = 0
let manualClosed = false
// 保存订阅，重连后自动恢复
let subscriptions = []

function buildBrokerURL(token) {
  const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
  const query = token ? `?token=${encodeURIComponent(token)}` : ''
  return `${protocol}://${window.location.host}/ws${query}`
}

/**
 * 建立 STOMP 连接。
 * @param {string} token JWT
 * @param {{onConnect?:Function,onDisconnect?:Function,onError?:Function}} handlers 连接状态回调
 * @returns {Client} stomp 客户端实例
 */
export function connect(token, handlers = {}) {
  disconnect()
  manualClosed = false
  retryCount = 0

  client = new Client({
    brokerURL: buildBrokerURL(token),
    reconnectDelay: RETRY_DELAY,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    onConnect: () => {
      retryCount = 0
      subscriptions.forEach((item) => {
        item.sub = client.subscribe(item.destination, item.callback)
      })
      handlers.onConnect && handlers.onConnect()
    },
    onDisconnect: () => {
      handlers.onDisconnect && handlers.onDisconnect()
    },
    onWebSocketClose: () => {
      handlers.onDisconnect && handlers.onDisconnect()
      if (manualClosed) {
        return
      }
      retryCount += 1
      if (retryCount >= MAX_RETRY) {
        manualClosed = true
        handlers.onError && handlers.onError('实时连接已断开，请刷新页面后重试')
        if (client) {
          client.deactivate()
        }
      }
    },
    onStompError: (frame) => {
      const message = (frame && frame.headers && frame.headers.message) || '实时通信异常'
      handlers.onError && handlers.onError(message)
    }
  })

  client.activate()
  return client
}

/**
 * 订阅主题，重连后自动恢复。
 * @returns {Function} 取消订阅函数
 */
export function subscribeTopic(destination, callback) {
  const item = { destination, callback, sub: null }
  subscriptions.push(item)
  if (client && client.connected) {
    item.sub = client.subscribe(destination, callback)
  }
  return () => {
    if (item.sub) {
      try {
        item.sub.unsubscribe()
      } catch (e) {
        /* 忽略已失效订阅 */
      }
    }
    subscriptions = subscriptions.filter((current) => current !== item)
  }
}

/** 发送消息到 /app 前缀的目的地 */
export function publish(destination, body) {
  if (!client || !client.connected) {
    return false
  }
  client.publish({
    destination,
    body: typeof body === 'string' ? body : JSON.stringify(body)
  })
  return true
}

/** 主动断开并清空订阅 */
export function disconnect() {
  subscriptions = []
  if (client) {
    manualClosed = true
    try {
      client.deactivate()
    } catch (e) {
      /* 忽略断开异常 */
    }
    client = null
  }
}

export function isConnected() {
  return !!(client && client.connected)
}
