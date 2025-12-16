/**
 * 兼容入口：保留原有 `import store from './store'` / `import store from '@/store'` 用法
 * 实际 store 实现在 src/stores/counter.ts
 */
import store from '@/stores/counter'

// 导出默认 store，供 main.ts 使用
export default store

// 提供一个便捷适配器给路由守卫或其它模块调用
export function useAuthStore() {
  return {
    get isAuthenticated() {
      return !!store.getters.isAuthenticated
    },
    get currentUser() {
      return store.getters.currentUser
    },
    dispatch: store.dispatch.bind(store),
    commit: store.commit.bind(store),
    state: store.state
  }
}
