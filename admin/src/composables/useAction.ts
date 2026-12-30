import { ElMessage } from 'element-plus'
import { ref } from 'vue'
import { errorText } from './useRequest'

/**
 * 点按钮改数据：做的时候按钮转圈，成功和失败都给一句提示。
 * busyKey 记着正在处理哪一行，表格里只有被点的那个按钮转圈。
 */
export function useAction() {
  const busyKey = ref<string | number | null>(null)

  /** 返回做没做成，页面据此决定要不要关弹窗、刷新列表 */
  async function act(key: string | number, task: () => Promise<unknown>, successText: string) {
    if (busyKey.value !== null) return false // 上一个还没做完，防止连点
    busyKey.value = key
    try {
      await task()
      ElMessage.success(successText)
      return true
    } catch (e) {
      ElMessage.error(errorText(e))
      return false
    } finally {
      busyKey.value = null
    }
  }

  return { busyKey, act }
}
