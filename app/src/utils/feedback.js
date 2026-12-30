/** 轻提示，不挡操作 */
export const toast = (title) => uni.showToast({ title, icon: 'none', duration: 2400 })

/** 问一句再做，返回 true 表示点了确定 */
export const confirm = (content, confirmText = '确定') =>
  new Promise((resolve) => {
    uni.showModal({
      title: '',
      content,
      confirmText,
      confirmColor: '#B4532A',
      cancelColor: '#665448',
      success: (r) => resolve(r.confirm),
      fail: () => resolve(false),
    })
  })

/** 做一件事，出错就把原因提示出来。返回 undefined 表示没做成 */
export const attempt = async (work) => {
  try {
    return await work()
  } catch (e) {
    toast(e.message || '出错了，请稍后再试')
  }
}
