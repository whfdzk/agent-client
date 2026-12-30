import { defineComponent, h, ref } from 'vue'

/**
 * 原生多行输入框。uni 的 <textarea> 分不清回车和 Shift+回车，也不能让它跟着字数长高。
 * el 是真正的输入框元素，父组件可以直接操作它。
 */
export default defineComponent({
  name: 'NativeTextarea',
  props: { modelValue: { type: String, default: '' } },
  emits: ['update:modelValue'],
  setup(props, { emit, expose }) {
    const el = ref(null)
    expose({ el })
    return () =>
      h('textarea', {
        ref: el,
        value: props.modelValue,
        onInput: (e) => emit('update:modelValue', e.target.value),
      })
  },
})
