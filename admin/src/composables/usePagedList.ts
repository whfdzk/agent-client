import { computed, onMounted, reactive, ref, watch } from 'vue'
import type { Page, PageQuery } from '@/api/types'
import { useRequest } from './useRequest'

/**
 * 带搜索、筛选、翻页的列表都是同一套动作，几个页面共用。
 *
 * @param fetchPage 取一页数据的接口
 * @param filters   除了关键字以外的筛选条件，要用 reactive 建，一改就会重新取
 */
export function usePagedList<P extends Page<unknown>, F extends object>(
  fetchPage: (query: PageQuery & F) => Promise<P>,
  filters: F = {} as F,
) {
  const pager = reactive({ page: 1, size: 20 })

  // keyword 是输入框里的字；真正拿去查的是 searched，点了搜索才更新。
  // 直接用 keyword 的话，翻页时会拿打了一半的字去查
  const keyword = ref('')
  let searched = ''

  const request = useRequest(() =>
    // 空着的条件传 undefined，axios 会自动去掉它，后端就不会收到 q= 这样的空参数
    fetchPage({ ...pager, ...filters, q: searched || undefined }),
  )
  const list = computed<P['list']>(() => request.data.value?.list ?? [])
  const total = computed(() => request.data.value?.total ?? 0)

  /** 换了条件要回到第 1 页：原来在第 5 页，搜完可能总共就 1 页，不回去就是一片空白 */
  function search() {
    searched = keyword.value.trim()
    if (pager.page === 1) void request.run()
    else pager.page = 1 // 页码一变，下面的 watch 会去取数据
  }

  watch(() => pager.page, () => request.run())
  // 把条件摊开成一份新的再看，哪一项变了都能发现
  watch([() => pager.size, () => ({ ...filters })], search)
  onMounted(() => request.run())

  return {
    pager,
    keyword,
    /** 接口返回的整个对象，除了列表还带别的数字时用（比如合计） */
    result: request.data,
    list,
    total,
    loading: request.loading,
    error: request.error,
    search,
    reload: request.run,
  }
}
