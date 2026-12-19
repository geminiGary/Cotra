<script setup>
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listMyTrips } from '@/api/trip'
import { useUserStore } from '@/store/user'
import { validateTripId } from '@/utils/trip'
import CollageButton from '@/components/auth/CollageButton.vue'
import TripCard from '@/components/trips/TripCard.vue'
import companions from '@/assets/trips/figma/companions-collage.png'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const filters = [{ value: 'all', label: '全部' }, { value: 'owner', label: '我创建的' }, { value: 'member', label: '我加入的' }]
const role = computed(() => ['owner', 'member'].includes(route.query.role) ? route.query.role : 'all')
const search = reactive({ keyword: '', startDate: '', endDate: '' })
const searchError = ref('')
const hasSearch = computed(() => Boolean(route.query.keyword || route.query.startDate || route.query.endDate))
const trips = ref([])
const state = ref('loading')
const queryId = ref('')
const queryError = ref('')
const queryInput = ref(null)
let activeRequest

async function load() {
  activeRequest?.abort()
  const controller = new AbortController()
  activeRequest = controller
  state.value = 'loading'
  trips.value = []
  try {
    const { keyword, startDate, endDate } = route.query
    const result = await listMyTrips({ role: role.value, keyword, startDate, endDate }, controller.signal)
    if (controller !== activeRequest || controller.signal.aborted) return
    trips.value = result
    state.value = 'ready'
  } catch (error) {
    if (controller.signal.aborted || controller !== activeRequest) return
    if (error.response?.status === 401) {
      userStore.clearSession()
      await router.replace({ path: '/login', query: { redirect: route.fullPath } })
      return
    }
    if (error.response?.status === 400) {
      searchError.value = error.response.data.message
      state.value = 'invalid'
    } else {
      state.value = 'error'
    }
  }
}
function applyFilters(value = role.value) {
  const { keyword, startDate, endDate } = search
  if (startDate && endDate && startDate > endDate) {
    searchError.value = '查询开始日期不能晚于截止日期'
    return
  }
  searchError.value = ''
  const query = {}
  if (value !== 'all') query.role = value
  if (keyword.trim()) query.keyword = keyword.trim()
  if (startDate) query.startDate = startDate
  if (endDate) query.endDate = endDate
  router.push({ name: 'trips', query })
}
function resetFilters() {
  search.keyword = search.startDate = search.endDate = ''
  applyFilters('all')
}
function lookup() {
  const id = queryId.value.trim()
  queryError.value = validateTripId(id)
  if (queryError.value) { queryInput.value?.focus(); return }
  router.push({ name: 'trip-detail', params: { tripId: id } })
}
const emptyTitle = computed(() => role.value === 'member' ? '还没有加入旅行' : role.value === 'owner' ? '还没有创建旅行' : '还没有旅行')
watch(() => route.query, query => {
  for (const key of Object.keys(search)) {
    search[key] = typeof query[key] === 'string' ? query[key] : ''
  }
  searchError.value = ''
  load()
}, { immediate: true })
onBeforeUnmount(() => activeRequest?.abort())
</script>

<template>
  <section class="journeys" aria-labelledby="journeys-title">
    <header class="journeys__hero">
      <div class="journeys__intro"><h1 id="journeys-title">我的旅行</h1><div class="journeys__line" aria-hidden="true"></div><p>下一段旅程，一起出发。</p><CollageButton variant="travel" to="/trip-create">新建旅行</CollageButton></div>
      <img class="journeys__art" :src="companions" width="1536" height="864" alt="" aria-hidden="true" />
    </header>
    <div class="journeys__toolbar">
      <div class="journeys__filters" role="group" aria-label="旅行筛选">
        <button v-for="filter in filters" :key="filter.value" type="button" :aria-pressed="role === filter.value" @click="applyFilters(filter.value)">{{ filter.label }}</button>
      </div>
      <form class="journeys__lookup" novalidate @submit.prevent="lookup">
        <label for="journey-id">旅行编号</label>
        <div class="journeys__input"><input id="journey-id" ref="queryInput" v-model="queryId" type="text" inputmode="numeric" autocomplete="off" :aria-invalid="Boolean(queryError)" :aria-describedby="queryError ? 'journey-query-error' : undefined" @input="queryError = ''" /></div>
        <button type="submit">查看</button>
        <p v-if="queryError" id="journey-query-error" role="alert">{{ queryError }}</p>
      </form>
      <form class="journeys__search" role="search" aria-label="按名称和日期筛选旅行" @submit.prevent="applyFilters()" @input="searchError = ''">
        <label>旅行名称<input v-model="search.keyword" type="search" placeholder="输入名称关键词" maxlength="100" /></label>
        <label>开始日期<input v-model="search.startDate" type="date" min="1000-01-01" max="9999-12-31" /></label>
        <label>截止日期<input v-model="search.endDate" type="date" min="1000-01-01" max="9999-12-31" /></label>
        <div class="journeys__actions">
          <button type="submit">查询</button>
          <button type="button" @click="resetFilters">重置</button>
        </div>
        <p v-if="searchError" role="alert">{{ searchError }}</p>
      </form>
    </div>
    <div v-if="state === 'loading'" class="journeys__feedback" role="status">加载中…</div>
    <div v-else-if="state === 'error'" class="journeys__feedback" role="alert"><p>旅行加载失败，请重试</p><button type="button" @click="load">重试</button></div>
    <template v-else-if="state === 'ready'">
      <p class="journeys__count" aria-live="polite">共 {{ trips.length }} 趟旅行</p>
      <div v-if="trips.length" class="journeys__grid"><TripCard v-for="trip in trips" :key="trip.tripId" :trip="trip" /></div>
      <div v-else-if="hasSearch" class="journeys__empty"><h2>没有符合条件的旅行</h2><p>试试其他名称或日期范围。</p></div>
      <div v-else class="journeys__empty"><h2>{{ emptyTitle }}</h2><CollageButton v-if="role !== 'member'" variant="travel" to="/trip-create">新建旅行</CollageButton><p v-else>同伴添加你后，旅行会出现在这里。</p></div>
    </template>
  </section>
</template>

<style scoped>
.journeys { width: calc(100% - 96px); max-width: 1280px; margin: 0 auto; padding-top: 44px; }
.journeys__hero { display: grid; grid-template-columns: minmax(0, 752fr) minmax(0, 480fr); gap: 48px; align-items: center; }
.journeys__intro h1 { margin: 0; font-size: 64px; font-weight: 900; line-height: 96px; }
.journeys__line { width: 116px; height: 6px; margin-top: 12px; background: var(--cotra-color-yellow); }
.journeys__intro > p { margin: 12px 0; color: #33416a; font-size: 24px; line-height: 36px; }
.journeys__art { display: block; width: 100%; height: auto; border-radius: 12px; }
.journeys__toolbar { display: flex; flex-wrap: wrap; align-items: start; justify-content: space-between; gap: 24px; margin-top: 32px; padding: 16px 20px; border-radius: 12px; background: #f7eedc; }
.journeys__filters { display: flex; gap: 12px; }
.journeys__filters button { height: 54px; padding: 0 20px; border: 1px solid #f7eedc; border-radius: 8px; background: #fbf9f4; color: #33416a; font: inherit; font-size: 20px; font-weight: 700; line-height: 30px; cursor: pointer; }
.journeys__filters button[aria-pressed='true'] { border-color: #0043e0; background: #0043e0; color: #fff; }
.journeys__lookup { display: grid; grid-template-columns: auto 180px auto; align-items: center; gap: 12px; margin: 0; }
.journeys__lookup label { font-size: 18px; font-weight: 700; line-height: 28px; }
.journeys__input { min-width: 0; }
.journeys__toolbar input { width: 100%; min-width: 0; height: 52px; padding: 0 16px; border: 1px solid #33416a; border-radius: 8px; background: #fbf9f4; color: inherit; font: inherit; font-size: 20px; }
.journeys__lookup input[aria-invalid='true'] { border-color: #b42318; }
.journeys__lookup > button, .journeys__actions button { height: 52px; padding: 0 24px; border: 0; border-radius: 8px; background: #0043e0; color: #fff; font: inherit; font-size: 20px; font-weight: 700; cursor: pointer; }
.journeys__lookup > p { grid-column: 2 / -1; margin: 0; color: #b42318; font-size: 16px; line-height: 24px; }
.journeys__search { display: grid; width: 100%; grid-template-columns: minmax(180px, 1.5fr) repeat(2, minmax(180px, 1fr)) auto; align-items: end; gap: 16px; }
.journeys__search label { display: grid; gap: 6px; min-width: 0; font-size: 16px; font-weight: 700; }
.journeys__search input { font-size: 17px; font-weight: 400; padding: 0 12px; }
.journeys__actions { display: flex; gap: 12px; }
.journeys__actions button[type="button"] { border: 1px solid #0043e0; background: #fbf9f4; color: #0043e0; }
.journeys__search p { grid-column: 1 / -1; margin: 0; color: #b42318; }
.journeys button:focus-visible, .journeys input:focus-visible { outline: 3px solid #0043e066; outline-offset: 4px; }
.journeys__count { margin: 24px 0 18px; color: #33416a; font-size: 18px; line-height: 28px; }
.journeys__grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 32px; align-items: stretch; }
.journeys__empty, .journeys__feedback { margin-top: 24px; padding: 32px 40px; border-radius: 12px; background: #f7eedc; font-size: 20px; line-height: 32px; }
.journeys__empty h2 { margin: 0 0 20px; font-size: 28px; line-height: 42px; }
.journeys__empty p { margin: 0; color: #33416a; }
.journeys__feedback { display: flex; align-items: center; justify-content: space-between; gap: 24px; }
.journeys__feedback p { margin: 0; }
.journeys__feedback button { padding: 8px 20px; border: 1px solid #0043e0; border-radius: 6px; background: #fbf9f4; color: #0043e0; font: inherit; cursor: pointer; }
@media (max-width: 1250px) { .journeys { width: calc(100% - 64px); } .journeys__hero { gap: 28px; } .journeys__toolbar { align-items: center; } .journeys__lookup { grid-template-columns: auto 150px auto; } }
@media (max-width: 900px) { .journeys__intro h1 { font-size: 48px; line-height: 64px; } .journeys__hero { grid-template-columns: minmax(0, 1fr) minmax(0, .8fr); } .journeys__intro > p { font-size: 20px; line-height: 32px; } .journeys__grid { gap: 24px; } }
@media (max-width: 940px) {
  .journeys__search { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .journeys__search label:first-child, .journeys__actions { grid-column: 1 / -1; }
  .journeys__actions button { flex: 1; }
}
@media (max-width: 650px) {
  .journeys { width: calc(100% - 48px); padding-top: 24px; }
  .journeys__hero { display: block; }
  .journeys__intro h1 { font-size: 40px; line-height: 60px; }
  .journeys__line { width: 84px; height: 4px; }
  .journeys__intro > p { font-size: 18px; line-height: 30px; }
  .journeys__art { display: none; }
  .journeys__toolbar { display: grid; gap: 24px; margin-top: 24px; padding: 0; background: none; }
  .journeys__filters { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px; }
  .journeys__filters button { height: 48px; padding: 0 8px; font-size: 16px; line-height: 24px; }
  .journeys__lookup { grid-template-columns: minmax(0, 1fr) auto; gap: 12px; padding: 20px; border-radius: 12px; background: #f7eedc; }
  .journeys__lookup label { grid-column: 1 / -1; }
  .journeys__lookup > button { padding: 0 20px; font-size: 18px; }
  .journeys__lookup > p { grid-column: 1 / -1; }
  .journeys__search { gap: 12px; padding: 20px; border-radius: 12px; background: #f7eedc; }
  .journeys__search input { font-size: 16px; padding: 0 8px; }
  .journeys__actions button { padding: 0 12px; font-size: 18px; }
  .journeys__count { margin-top: 24px; font-size: 16px; line-height: 26px; }
  .journeys__grid { grid-template-columns: 1fr; gap: 24px; }
  .journeys__empty, .journeys__feedback { padding: 24px; font-size: 18px; line-height: 28px; }
  .journeys__empty h2 { font-size: 24px; line-height: 36px; }
}
@media (max-width: 440px) {
  .journeys__search { grid-template-columns: minmax(0, 1fr); }
}
</style>
