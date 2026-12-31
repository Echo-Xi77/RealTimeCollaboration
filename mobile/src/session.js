import { ref } from 'vue'
import { onShow, onHide, onUnload } from '@dcloudio/uni-app'

// Temporary classroom demo endpoint. Replace with the HTTPS domain for production builds.
let origin = 'http://114.132.103.191'
// #ifdef H5
origin = window.location.origin
// #endif
export const account = ref(uni.getStorageSync('rtc.account') || null)
export const currentTeam = ref(uni.getStorageSync('rtc.team') || null)
export const online = ref(false)
export const appActive = ref(true)
export const focusClock = ref('')
export const preview = ref(null)
let expiry, tick
let lastPreview = 0
let focusRequest = 0
let previewVersion = 0
let restTimer

function notifyExternal(row, teamName) {
  const title = row.senderName + ' · ' + teamName
  const text = row.content
  try {
    if (typeof window !== 'undefined' && window.RTCAndroid?.showNotification) {
      window.RTCAndroid.showNotification(title, text, Number(row.teamId), Number(row.conversationId), Number(row.id))
      return
    }
    if (typeof Notification !== 'undefined' && Notification.permission === 'granted') {
      const item = new Notification(title, { body: text, tag: 'rtc-chat-' + row.conversationId })
      item.onclick = () => {
        window.focus()
        openChat(row.teamId, row.conversationId)
        item.close()
      }
    }
  } catch { /* 系统通知不可用时仍保留应用内提示 */ }
}

function openChat(teamId, conversationId) {
  const path = '/pages/chat?team=' + teamId + '&room=' + conversationId
  const pages = getCurrentPages()
  if (pages[pages.length - 1]?.route === 'pages/chat') uni.redirectTo({ url: path })
  else uni.navigateTo({ url: path })
}

export function openPendingChat() {
  const pending = uni.getStorageSync('rtc.pendingChat')
  if (!pending || !account.value) return
  uni.removeStorageSync('rtc.pendingChat')
  setTimeout(() => openChat(pending.teamId, pending.conversationId), 350)
}

if (typeof window !== 'undefined') {
  window.__RTC_OPEN_CHAT__ = (teamId, conversationId) => {
    uni.setStorageSync('rtc.pendingChat', { teamId: Number(teamId), conversationId: Number(conversationId) })
    openPendingChat()
  }
}

export function dismissPreview() {
  previewVersion++
  clearTimeout(expiry)
  preview.value = null
}

async function showPreview({ teamId, conversationId }) {
  const version = previewVersion
  try {
    const [messages, teams] = await Promise.all([
      api('/chat/conversations/' + conversationId + '/messages?limit=1'),
      api('/teams/my'),
    ])
    const row = messages[0]
    const team = teams.find(item => item.id === teamId)
    if (!team || !row || row.teamId !== teamId || row.conversationId !== conversationId) return
    if (version !== previewVersion || row.id <= lastPreview || row.senderId === account.value?.userId) return
    const pages = getCurrentPages()
    const page = pages[pages.length - 1]
    if (page?.route === 'pages/chat' && Number(page.options?.room) === conversationId) return
    lastPreview = row.id
    if (!appActive.value) {
      notifyExternal(row, team.teamName)
      return
    }
    preview.value = { ...row, teamName: team.teamName }
    clearTimeout(expiry)
    expiry = setTimeout(dismissPreview, 4500)
  } catch {
    if (preview.value?.conversationId === conversationId) dismissPreview()
  }
}

export function remainingSeconds(record, now) {
  const start = Date.parse(record.startTime.slice(0,19) + '+08:00')
  const estimate = record.planMinutes * 60 - Math.floor((now - start) / 1000)
  return Math.max(0, Math.min(record.remainMinutes * 60, estimate))
}

export function updateClock(record) {
  focusRequest++
  clearInterval(tick)
  if (!record) {
    focusClock.value = ''
    return
  }
  function render() {
    const seconds = remainingSeconds(record, Date.now())
    focusClock.value = String(Math.floor(seconds / 60)).padStart(2, '0') + ':' + String(seconds % 60).padStart(2, '0')
    if (!seconds) clearInterval(tick)
  }
  tick = setInterval(render, 1000)
  render()
}

async function restoreClock() {
  const request = ++focusRequest
  try {
    const data = await api('/focus/my')
    if (request === focusRequest) updateClock(data.ongoing)
  } catch {
    // 重新连接时再次同步。
  }
}

let socket, heartbeat, retry
let backoff = 1000

export function choose(team) {
  currentTeam.value = team
  uni.setStorageSync('rtc.team', team)
}

export function enter(login) {
  account.value = login
  uni.setStorageSync('rtc.account', login)
  connect()
  uni.reLaunch({ url: '/pages/teams', complete: () => setTimeout(openPendingChat, 500) })
}

export function logout() {
  disconnect()
  lastPreview = 0
  updateClock(null)
  account.value = null
  currentTeam.value = null
  uni.removeStorageSync('rtc.account')
  uni.removeStorageSync('rtc.team')
  uni.reLaunch({ url: '/pages/login' })
}

export function disconnect() {
  dismissPreview()
  clearTimeout(retry)
  clearInterval(heartbeat)
  const old = socket
  socket = null
  online.value = false
  old?.close()
}

let badgeVersion = 0
export async function unread() {
  const version = ++badgeVersion
  try {
    const count = await api('/notifications/unread-count')
    if (version !== badgeVersion) return
    if (count) await uni.setTabBarBadge({ index: 2, text: count > 99 ? '99+' : String(count) })
    else await uni.removeTabBarBadge({ index: 2 })
  } catch { /* onShow and reconnect retry the count */ }
}

export function connect() {
  if (!account.value || socket) return
  clearTimeout(retry)
  void restoreClock()
  const client = uni.connectSocket({
    url: origin.replace(/^http/, 'ws') + '/api/ws?token=' + encodeURIComponent(account.value.token),
    complete() {},
  })
  socket = client
  client.onOpen(() => {
    if (socket !== client) return
    online.value = true
    backoff = 1000
    unread()
    uni.$emit('changed', 'open')
    heartbeat = setInterval(() => client.send({ data: '{"type":"PING"}' }), 25000)
  })
  client.onMessage(({ data }) => {
    if (socket !== client) return
    let message
    try { message = JSON.parse(data) } catch { return }
    if (typeof message?.type !== 'string' || message.type === 'PONG') return
    if (message.type.startsWith('TASK_')) unread()
    if (message.type === 'CHAT_MESSAGE') void showPreview(message.data)
    if (message.type.startsWith('FOCUS_') && message.data?.userId === account.value.userId) void restoreClock()
    uni.$emit('changed', message.type)
  })
  function reconnect() {
    if (socket !== client) return
    disconnect()
    retry = setTimeout(connect, backoff)
    backoff = Math.min(backoff * 2, 30000)
  }
  client.onClose(reconnect)
  client.onError(reconnect)
}

export async function api(path, method = 'GET', data) {
  const token = account.value?.token
  let response
  try {
    response = await uni.request({
      url: origin + '/api' + path, method, data, timeout: 15000,
      header: token ? { Authorization: 'Bearer ' + token } : {},
    })
  } catch {
    throw new Error('连接失败，请检查网络和服务器后重试')
  }
  if (token !== account.value?.token) throw new Error('账号已切换')
  if (response.statusCode === 401 && token) {
    logout()
    throw new Error('登录已失效')
  }
  if (response.data?.code !== 200) {
    const msg = response.data?.msg
    throw new Error(msg && /[一-鿿]/.test(msg) ? msg : '请求失败，请检查输入或稍后重试')
  }
  return response.data.data
}

export function useAction() {
  const busy = ref(false)
  const error = ref('')
  async function run(fn) {
    if (busy.value) return
    busy.value = true
    error.value = ''
    try { await fn() }
    catch (e) { error.value = e.message }
    finally { busy.value = false }
  }
  return { busy, error, run }
}

export function usePage(fetchData, apply, events = []) {
  const loading = ref(false)
  const problem = ref('')
  let version = 0
  async function reload() {
    if (!account.value) return logout()
    const id = ++version
    loading.value = true
    problem.value = ''
    try {
      const value = await fetchData()
      if (version === id) apply(value)
    } catch (e) {
      if (version === id) problem.value = e.message
    } finally {
      if (version === id) loading.value = false
    }
  }
  function refresh(type) {
    if (events.includes(type) || (events.length && type === 'open')) reload()
  }
  function stop() {
    version++
    uni.$off('changed', refresh)
  }
  onShow(() => {
    uni.$off('changed', refresh)
    uni.$on('changed', refresh)
    if (account.value && getCurrentPages().length === 1) unread()
    reload()
  })
  onHide(stop)
  onUnload(stop)
  return { reload, loading, problem }
}

export function go(page) { uni.navigateTo({ url: '/pages/' + page }) }

export async function confirm(content) {
  const answer = await uni.showModal({ title: '请确认', content, confirmColor: '#806337' })
  return answer.confirm
}
