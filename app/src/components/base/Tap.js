import { defineComponent, h } from 'vue'

/**
 * 能点的东西都用它：渲染成浏览器原生的 <button>。
 * uni-app 会把模板里的 <button> 换成自己的组件，那个组件不能用 Tab 键选中，所以这里用 h() 直接画原生的。
 */
export default defineComponent({
  name: 'Tap',
  setup: (_, { slots }) => () => h('button', { type: 'button', class: 'tap' }, slots.default?.()),
})
