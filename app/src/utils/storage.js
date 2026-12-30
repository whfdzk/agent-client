/**
 * 本地存储，能按标签页隔离登录信息。
 *
 * 平时一个浏览器只登录一个人。演示时想在同一个浏览器里开两个标签页、登录两位顾客，
 * 就在地址里带上 ?u=，例如：
 *   http://localhost:5174/?u=abei
 *   http://localhost:5174/?u=xiaoyu
 * u 的值会加到每个键名后面，两个标签页各存各的，互不影响；刷新或关掉再打开也还在。
 * u 可以随便起，如果正好是测试账号，登录页会顺手填上。
 */

export const tabName = readTabName()

function readTabName() {
  const inSearch = new URLSearchParams(location.search).get('u')
  if (inSearch) return inSearch
  // 有人会写成 /#/pages/login/login?u=xxx，跳一次页面 # 后面的参数就没了，所以挪到 # 前面去
  const hashQuery = location.hash.split('?')[1]
  const inHash = hashQuery && new URLSearchParams(hashQuery).get('u')
  if (!inHash) return ''
  history.replaceState(history.state, '', `${location.pathname}?u=${encodeURIComponent(inHash)}${location.hash}`)
  return inHash
}

const keyOf = (name) => (tabName ? `xunda.${name}@${tabName}` : `xunda.${name}`)

export const storage = {
  get: (name) => uni.getStorageSync(keyOf(name)) || null,
  set: (name, value) => uni.setStorageSync(keyOf(name), value),
  remove: (name) => uni.removeStorageSync(keyOf(name)),
}
