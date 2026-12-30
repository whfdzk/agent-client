/// <reference types="vite/client" />

import 'vue-router'

// 给路由的 meta 补上类型，写错字段名时编辑器会直接提示
declare module 'vue-router' {
  interface RouteMeta {
    /** 浏览器标签上显示的名字 */
    title?: string
    /** 不登录也能打开 */
    public?: boolean
    /** 只有管理员能进 */
    admin?: boolean
  }
}
