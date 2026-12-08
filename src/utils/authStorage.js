/**
 * 登录态存储
 * - 默认只写 sessionStorage：关闭浏览器即失效
 * - 勾选「记住我」时额外写一份 30 天有效的 cookie（只存令牌，不存账号密码）
 * - 自动登录时用 cookie 里的令牌调用 /auth/current 校验，通过后才恢复登录态
 */
const TOKEN_KEY = 'ACCESS_TOKEN'
const PROFILE_KEY = 'AUTH_PROFILE'
const REMEMBER_COOKIE = 'CAREPORTAL_REMEMBER'
const REMEMBER_PROFILE_KEY = 'AUTH_PROFILE_PERSIST'
const LAST_USERNAME_KEY = 'LAST_USERNAME'

export const REMEMBER_DAYS = 30

function readCookie(name) {
  const hit = document.cookie
    .split(';')
    .map((part) => part.trim())
    .find((part) => part.startsWith(`${name}=`))
  if (!hit) return ''
  const value = hit.slice(name.length + 1)
  try { return decodeURIComponent(value) } catch { return value }
}

function writeCookie(name, value, maxAgeSeconds) {
  document.cookie = `${name}=${encodeURIComponent(value)}; Max-Age=${maxAgeSeconds}; Path=/; SameSite=Lax`
}

function removeCookie(name) {
  document.cookie = `${name}=; Max-Age=0; Path=/; SameSite=Lax`
}

/** 当前可用的令牌：优先本次会话，其次「记住我」的持久令牌 */
export function getToken() {
  return sessionStorage.getItem(TOKEN_KEY) || readCookie(REMEMBER_COOKIE) || ''
}

export function getSessionProfile() {
  try { return JSON.parse(sessionStorage.getItem(PROFILE_KEY) || 'null') } catch { return null }
}

export function getPersistedProfile() {
  try { return JSON.parse(localStorage.getItem(REMEMBER_PROFILE_KEY) || 'null') } catch { return null }
}

/** 写入本次会话的登录态（原有行为不变） */
export function setSessionAuth(token, profile) {
  sessionStorage.setItem(TOKEN_KEY, token)
  sessionStorage.setItem(PROFILE_KEY, JSON.stringify(profile))
}

/** 勾选「记住我」：持久化令牌与基础资料；不保存密码 */
export function enableRemember(token, profile) {
  writeCookie(REMEMBER_COOKIE, token, REMEMBER_DAYS * 24 * 3600)
  localStorage.setItem(REMEMBER_PROFILE_KEY, JSON.stringify(profile || {}))
}

/** 取消「记住我」：清除持久令牌与持久资料 */
export function disableRemember() {
  removeCookie(REMEMBER_COOKIE)
  localStorage.removeItem(REMEMBER_PROFILE_KEY)
}

/** 登出或令牌失效时清理全部登录态 */
export function clearAuth() {
  sessionStorage.removeItem(TOKEN_KEY)
  sessionStorage.removeItem(PROFILE_KEY)
  // 五端演示身份和正式令牌一起清掉，避免退出后还能打开另一个角色的页面。
  sessionStorage.removeItem('ROLE_DEMO_ROLE')
  sessionStorage.removeItem('FAMILY_DEMO_AUTH')
  disableRemember()
}

export function hasPersistentToken() {
  return !!readCookie(REMEMBER_COOKIE)
}

export function rememberLastUsername(username) {
  if (username) localStorage.setItem(LAST_USERNAME_KEY, username)
}

export function getLastUsername() {
  return localStorage.getItem(LAST_USERNAME_KEY) || ''
}
