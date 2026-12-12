import { computed, reactive } from 'vue'

export function useKfListQuery(initialQuery = {}) {
  const query = reactive({
    keyword: '',
    pageNo: 1,
    pageSize: 20,
    ...initialQuery
  })

  const cleanQuery = computed(() =>
    Object.fromEntries(
      Object.entries(query).filter(([, value]) => value !== '' && value !== null && value !== undefined)
    )
  )

  function resetPage() {
    query.pageNo = 1
  }

  function resetQuery(nextQuery = {}) {
    Object.keys(query).forEach((key) => {
      if (key === 'pageNo') query[key] = 1
      else if (key === 'pageSize') query[key] = nextQuery.pageSize || 20
      else query[key] = ''
    })
    Object.assign(query, nextQuery)
  }

  return {
    query,
    cleanQuery,
    resetPage,
    resetQuery
  }
}
