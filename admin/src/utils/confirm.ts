import { ElMessageBox } from 'element-plus'

interface ConfirmOptions {
  title: string
  message: string
  /** 按钮上直接写要做的事，比“确定”更不容易点错 */
  confirmText: string
  danger?: boolean
}

/** 做之前再问一句。点确认返回 true，点取消或关掉返回 false */
export async function askConfirm({ title, message, confirmText, danger = false }: ConfirmOptions) {
  try {
    await ElMessageBox.confirm(message, title, {
      confirmButtonText: confirmText,
      cancelButtonText: '先不',
      confirmButtonType: danger ? 'danger' : 'primary',
      // 危险操作不把焦点放在确认按钮上，免得顺手一个回车就执行了
      autofocus: !danger,
    })
    return true
  } catch {
    return false
  }
}

interface ReasonOptions extends ConfirmOptions {
  placeholder: string
  /** 可以不写时传 true */
  optional?: boolean
}

/** 让人写一句原因再继续。取消返回 null */
export async function askReason({
  title,
  message,
  confirmText,
  placeholder,
  danger = false,
  optional = false,
}: ReasonOptions) {
  try {
    const result = await ElMessageBox.prompt(message, title, {
      confirmButtonText: confirmText,
      cancelButtonText: '先不',
      confirmButtonType: danger ? 'danger' : 'primary',
      inputType: 'textarea',
      inputPlaceholder: placeholder,
      inputValidator: (value) => {
        const text = (value ?? '').trim()
        if (!text && !optional) return '要写一句原因'
        return text.length <= 200 || '最多 200 个字'
      },
    })
    return ((result as { value?: string }).value ?? '').trim()
  } catch {
    return null
  }
}
