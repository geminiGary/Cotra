<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getTrip } from '@/api/trip'
import { useUserStore } from '@/store/user'
import cardPaper from '@/assets/trips/figma/card-paper.png'
import lake from '@/assets/trips/figma/lake-illustration.png'
import lakeExtension from '@/assets/trips/figma/lake-extension.png'
import queryPaper from '@/assets/trips/figma/query-paper.png'
import queryButton from '@/assets/trips/figma/query-button.png'
import ribbon from '@/assets/trips/figma/title-ribbon.svg'
import ribbonFold from '@/assets/trips/figma/ribbon-fold.svg'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const queryId = ref('')
const queryInput = ref(null)
const inputError = ref('')
const trip = ref(null)
const state = ref('idle')
const loadError = ref({ title: '', message: '', retryable: false })
let activeRequest = null

function validateId(value) {
  if (!/^[1-9]\d*$/.test(value)) return '请输入大于 0 的整数旅行编号'
  if (value.length > 19 || BigInt(value) > 9223372036854775807n) return '旅行编号超出范围，请检查后重试'
  return ''
}

function dateParts(value) {
  if (!value) return null
  const match = String(value).match(/^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2})/)
  return match ? { date: match[1], time: match[2] } : { date: String(value), time: '' }
}
const start = computed(() => dateParts(trip.value?.startTime))
const end = computed(() => dateParts(trip.value?.endTime))
const created = computed(() => {
  const parts = dateParts(trip.value?.createdAt)
  return parts ? `${parts.date} ${parts.time}`.trim() : '—'
})
const stateTitle = computed(() => state.value === 'loading' ? '正在加载旅行信息…' : state.value === 'error' ? loadError.value.title : '从一个旅行编号开始')
const stateMessage = computed(() => state.value === 'loading' ? '正在查找这段旅程，请稍候。' : state.value === 'error' ? loadError.value.message : '输入你创建的旅行编号，查看旅行时间与说明。')

async function loadTrip(id) {
  activeRequest?.abort()
  activeRequest = null
  trip.value = null
  inputError.value = ''
  if (!id) { state.value = 'idle'; return }
  inputError.value = validateId(id)
  if (inputError.value) {
    state.value = 'error'
    loadError.value = { title: '请检查旅行编号', message: inputError.value, retryable: false }
    return
  }
  const controller = new AbortController()
  activeRequest = controller
  state.value = 'loading'
  try {
    const result = await getTrip(id, controller.signal)
    if (controller !== activeRequest) return
    trip.value = result
    state.value = 'success'
  } catch (error) {
    if (controller.signal.aborted || controller !== activeRequest) return
    const status = error.response?.status
    if (status === 401) {
      userStore.clearSession()
      await router.replace({ path: '/login', query: { redirect: route.fullPath } })
      return
    }
    const titles = { 400: '请检查旅行编号', 403: '没有权限查看这趟旅行', 404: '没有找到这趟旅行' }
    const messages = { 400: '旅行编号不符合要求，请检查后重新查询。', 403: '仅可查看自己创建的旅行，请更换旅行编号。', 404: '这趟旅行不存在，请检查编号后重新查询。' }
    loadError.value = {
      title: titles[status] || '旅行信息暂时无法加载',
      message: messages[status] || (status ? '服务暂时不可用，请稍后重试。' : '暂时无法连接服务器，请检查连接后重试。'),
      retryable: ![400, 403, 404].includes(status)
    }
    state.value = 'error'
  } finally {
    if (activeRequest === controller) activeRequest = null
  }
}

async function searchTrip() {
  const id = queryId.value.trim()
  inputError.value = validateId(id)
  if (inputError.value) { queryInput.value?.focus(); return }
  queryId.value = id
  if (id === route.params.tripId) {
    if (state.value !== 'loading') await loadTrip(id)
  } else {
    await router.push({ name: 'trip-detail', params: { tripId: id } })
  }
}
function editQuery() {
  queryInput.value?.focus()
  queryInput.value?.select()
}
watch(() => route.params.tripId, id => {
  queryId.value = typeof id === 'string' ? id : ''
  loadTrip(queryId.value)
}, { immediate: true })
onBeforeUnmount(() => activeRequest?.abort())
</script>

<template>
  <section class="trip-page" aria-labelledby="trip-page-title">
    <header class="trip-page__heading">
      <h1 id="trip-page-title">查看旅行</h1>
      <div class="trip-page__underline" aria-hidden="true"></div>
    </header>

    <form class="trip-search" novalidate @submit.prevent="searchTrip">
      <img class="trip-search__paper" :src="queryPaper" width="1224" height="160" alt="" aria-hidden="true" />
      <label for="trip-id">旅行编号</label>
      <div class="trip-search__field">
        <input id="trip-id" ref="queryInput" v-model="queryId" type="text" inputmode="numeric" autocomplete="off" placeholder="输入旅行编号，如 42" aria-describedby="trip-query-help trip-query-error" :aria-invalid="Boolean(inputError)" @input="inputError = ''" />
        <p id="trip-query-help">仅可查看自己创建的旅行</p>
        <p v-if="inputError" id="trip-query-error" class="trip-search__error" role="alert">{{ inputError }}</p>
      </div>
      <button class="trip-search__button" type="submit" :disabled="state === 'loading' && queryId.trim() === route.params.tripId" :aria-busy="state === 'loading'">
        <img :src="queryButton" width="320" height="72" alt="" aria-hidden="true" />
        <span>{{ state === 'loading' ? '正在查询…' : '查看旅行' }}</span>
      </button>
    </form>

    <article class="trip-card" :class="{ 'trip-card--state': state !== 'success' }" :aria-busy="state === 'loading'" aria-labelledby="trip-card-title">
      <img class="trip-card__paper" :src="cardPaper" width="1280" height="604" alt="" aria-hidden="true" />
      <div class="trip-card__ribbon">
        <img class="trip-card__fold" :src="ribbonFold" alt="" aria-hidden="true" />
        <img :src="ribbon" alt="" aria-hidden="true" />
        <h2 id="trip-card-title">旅行详情</h2>
      </div>

      <div v-if="trip" class="trip-card__intro">
        <p class="trip-card__id">#{{ trip.tripId }}</p>
        <h3 class="trip-card__title">{{ trip.title }}</h3>
      </div>
      <div v-else class="trip-card__state" :role="state === 'error' ? 'alert' : 'status'" aria-live="polite">
        <h3>{{ stateTitle }}</h3>
        <p>{{ stateMessage }}</p>
        <button v-if="state === 'error'" class="trip-card__retry" type="button" @click="loadError.retryable ? loadTrip(String(route.params.tripId)) : editQuery()">{{ loadError.retryable ? '重新加载' : '修改编号' }}</button>
      </div>

      <div class="trip-card__art" aria-hidden="true">
        <img class="trip-card__lake" :src="lake" width="768" height="256" alt="" />
        <img class="trip-card__water" :src="lakeExtension" width="424" height="104" alt="" />
      </div>

      <template v-if="trip">
        <dl class="trip-dates">
          <div>
            <dt>开始时间</dt>
            <dd><time v-if="start" :datetime="trip.startTime"><strong>{{ start.date }}</strong><span>{{ start.time }}</span></time><strong v-else>尚未设置</strong></dd>
          </div>
          <div>
            <dt>结束时间</dt>
            <dd><time v-if="end" :datetime="trip.endTime"><strong>{{ end.date }}</strong><span>{{ end.time }}</span></time><strong v-else class="trip-dates__unset">尚未设置</strong></dd>
          </div>
        </dl>
        <section class="trip-description" aria-labelledby="trip-description-title">
          <h4 id="trip-description-title">旅行说明</h4>
          <p :class="{ 'trip-description__empty': !trip.description?.trim() }">{{ trip.description?.trim() ? trip.description : '暂未填写旅行说明。' }}</p>
        </section>
        <dl class="trip-meta">
          <div><dt>创建者编号</dt><dd>{{ trip.creatorId }}</dd></div>
          <div><dt>创建时间</dt><dd><time v-if="trip.createdAt" :datetime="trip.createdAt">{{ created }}</time><span v-else>—</span></dd></div>
        </dl>
      </template>
    </article>
  </section>
</template>

<style scoped>
.trip-page { position: relative; width: calc(100% - 96px); max-width: 1312px; margin: 0 auto; padding-top: 64px; }
.trip-page__heading { margin-inline: 36px; }
.trip-page h1 { margin: 0; font-size: 64px; line-height: 84px; font-weight: 700; }
.trip-page__underline { width: 116px; height: 6px; margin-top: 12px; background: var(--cotra-color-yellow); }
.trip-search { position: relative; isolation: isolate; display: grid; grid-template-columns: 130px minmax(0, 1fr) 260px; align-items: start; gap: 24px; margin: 52px 36px 48px; padding: 28px 32px; overflow: hidden; border: 4px solid #f7eedc; border-radius: 12px; background: #f7eedc; }
.trip-search__paper { object-fit: cover; position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; pointer-events: none; }
.trip-search label { padding-top: 18px; font-size: 24px; line-height: 32px; }
.trip-search__field { min-width: 0; }
.trip-search input { display: block; width: 100%; height: 68px; padding: 0 22px; border: 1px solid #33416a; border-radius: 8px; background: #fff; color: var(--cotra-color-ink); font: inherit; font-size: 26px; line-height: 36px; }
.trip-search input::placeholder { color: #66708b; font-size: 20px; }
.trip-search input[aria-invalid='true'] { border-color: #b42318; }
.trip-search__field p { margin: 10px 0 0; color: #33416a; font-size: 16px; line-height: 24px; font-weight: 500; }
.trip-search__field .trip-search__error { margin-top: 4px; color: #b42318; }
.trip-search__button { position: relative; height: 68px; padding: 0 16px 0 4px; overflow: hidden; border: 0; border-right: 12px solid #ffbd0a; border-radius: 7px; background: var(--cotra-color-blue); color: #fff; font: inherit; font-size: 26px; line-height: 36px; cursor: pointer; }
.trip-search__button img { position: absolute; inset: 0; width: 100%; height: 100%; pointer-events: none; }
.trip-search__button span { position: relative; }
.trip-search__button:hover { filter: brightness(1.08); }
.trip-search__button:disabled { cursor: wait; opacity: .7; }
.trip-search input:focus-visible, .trip-search button:focus-visible, .trip-card__retry:focus-visible { outline: 3px solid #0043e066; outline-offset: 4px; }
.trip-card { position: relative; isolation: isolate; min-height: 620px; padding: 84px 52px 40px; border-radius: 12px 12px 32px 32px; background: var(--cotra-color-paper); box-shadow: 0 7px 18px #33291412; }
.trip-card__paper { object-fit: cover; position: absolute; inset: 0; z-index: -2; width: 100%; height: 100%; border-radius: inherit; pointer-events: none; }
.trip-card__ribbon { position: absolute; top: -8px; left: 7px; z-index: 1; width: 268px; height: 72px; }
.trip-card__ribbon > img:not(.trip-card__fold) { position: absolute; top: 0; left: 0; }
.trip-card__fold { position: absolute; top: 0; left: 240px; }
.trip-card__ribbon h2 { position: relative; margin: 7px 0 0 38px; font-size: 32px; line-height: 50px; font-weight: 700; }
.trip-card__intro { min-height: 160px; width: 48%; margin-bottom: 8px; }
.trip-card__id { margin: 0; color: #66708b; font-size: 20px; line-height: 32px; font-weight: 500; }
.trip-card__title { margin: 6px 0 0; overflow-wrap: anywhere; font-size: clamp(36px, 3.8vw, 60px); line-height: 1.3; font-weight: 700; }
.trip-card__art { position: absolute; top: 0; right: 0; z-index: -1; width: 58.5366%; aspect-ratio: 768 / 360; overflow: hidden; border-top-right-radius: 12px; pointer-events: none; }
.trip-card__lake { display: block; width: 100%; height: auto; }
.trip-card__water { position: absolute; top: 71.1111%; right: 0; width: 55.2083%; height: auto; }
.trip-dates { position: relative; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 48px; max-width: 968px; margin: 0; padding: 0 0 24px; }
.trip-dates > div + div { border-left: 2px solid #dfdacf; padding-left: 48px; }
.trip-dates dt { color: #33416a; font-size: 20px; line-height: 30px; font-weight: 500; }
.trip-dates dd { margin: 6px 0 0; }
.trip-dates time { display: flex; align-items: baseline; flex-wrap: wrap; column-gap: 12px; }
.trip-dates strong { font-size: 32px; line-height: 44px; font-weight: 700; }
.trip-dates time span { font-size: 18px; line-height: 28px; }
.trip-dates .trip-dates__unset { color: #66708b; font-size: 26px; }
.trip-description { position: relative; padding-top: 20px; border-top: 2px solid #dfdacf; color: #33416a; }
.trip-description h4 { margin: 0; font-size: 22px; line-height: 32px; font-weight: 700; }
.trip-description p { min-height: 80px; margin: 12px 0 0; overflow-wrap: anywhere; white-space: pre-wrap; font-size: 24px; line-height: 40px; font-weight: 500; }
.trip-description .trip-description__empty { color: #66708b; }
.trip-meta { display: flex; flex-wrap: wrap; column-gap: 44px; row-gap: 16px; margin: 24px 0 0; padding-top: 24px; border-top: 2px solid #dfdacf; font-size: 18px; line-height: 28px; }
.trip-meta > div { display: flex; flex-wrap: wrap; gap: 12px 32px; }
.trip-meta > div + div { padding-left: 44px; border-left: 2px solid #dfdacf; }
.trip-meta dt { color: #33416a; font-weight: 500; }
.trip-meta dd { margin: 0; overflow-wrap: anywhere; }
.trip-card--state { min-height: 380px; }
.trip-card__state { max-width: 46%; padding: 24px 0; }
.trip-card__state h3 { margin: 0; font-size: 30px; line-height: 44px; font-weight: 700; }
.trip-card__state p { margin: 16px 0 0; color: #33416a; font-size: 18px; line-height: 32px; font-weight: 500; }
.trip-card__retry { margin-top: 24px; padding: 10px 20px; border: 1.5px solid var(--cotra-color-blue); border-radius: 6px; background: #fbf9f4; color: var(--cotra-color-blue); font: inherit; font-size: 18px; line-height: 28px; cursor: pointer; }
@media (max-width: 1200px) {
  .trip-page { width: calc(100% - 64px); }
  .trip-page__heading { margin-inline: 16px; }
  .trip-search { grid-template-columns: 110px minmax(0, 1fr) 200px; gap: 20px; margin-inline: 16px; padding-inline: 24px; }
  .trip-search label { font-size: 22px; }
  .trip-search__button { font-size: 23px; }
  .trip-card { padding-inline: 36px; }
  .trip-dates { gap: 24px; }
  .trip-dates > div + div { padding-left: 24px; }
  .trip-dates strong { font-size: 28px; }
}
@media (max-width: 900px) {
  .trip-page { padding-top: 48px; }
  .trip-page h1 { font-size: 48px; line-height: 64px; }
  .trip-search { grid-template-columns: minmax(0, 1fr) 180px; gap: 16px; margin-top: 36px; }
  .trip-search label { grid-column: 1 / -1; padding: 0; }
  .trip-search input, .trip-search__button { height: 60px; }
  .trip-search input { font-size: 22px; }
  .trip-search input::placeholder { font-size: 18px; }
  .trip-card__intro { min-height: 140px; }
  .trip-meta { gap: 16px; }
  .trip-meta > div + div { padding-left: 16px; }
}
@media (max-width: 650px) {
  .trip-page { width: calc(100% - 40px); padding-top: 40px; }
  .trip-page__heading { margin: 0; }
  .trip-page h1 { font-size: 36px; line-height: 48px; }
  .trip-page__underline { width: 84px; height: 4px; margin-top: 8px; }
  .trip-search { grid-template-columns: minmax(0, 1fr); gap: 14px; margin: 28px 0 40px; padding: 22px 20px; }
  .trip-search label { font-size: 20px; line-height: 28px; }
  .trip-search input { height: 56px; padding-inline: 16px; }
  .trip-search input::placeholder { font-size: 16px; }
  .trip-search__button { height: 56px; margin-top: 4px; font-size: 22px; }
  .trip-search__field p { font-size: 14px; line-height: 22px; }
  .trip-card { padding: 84px 24px 28px; }
  .trip-card__ribbon { left: 4px; }
  .trip-card__intro { width: 100%; min-height: 0; margin: 0; }
  .trip-card__title { margin-top: 6px; font-size: 36px; line-height: 48px; }
  .trip-card__art { position: relative; top: auto; right: auto; width: calc(100% + 48px); margin: 20px -24px 8px; border-radius: 0; }
  .trip-dates { grid-template-columns: 1fr; gap: 18px; padding-bottom: 24px; }
  .trip-dates > div + div { padding: 18px 0 0; border-left: 0; border-top: 1px solid #dfdacf; }
  .trip-dates dt { font-size: 17px; line-height: 26px; }
  .trip-dates strong { font-size: 28px; line-height: 40px; }
  .trip-dates time span { font-size: 17px; }
  .trip-description h4 { font-size: 20px; line-height: 30px; }
  .trip-description p { min-height: 0; font-size: 18px; line-height: 32px; }
  .trip-meta { display: grid; gap: 18px; font-size: 16px; line-height: 26px; }
  .trip-meta > div { display: block; }
  .trip-meta > div + div { padding: 0; border: 0; }
  .trip-meta dd { margin-top: 4px; }
  .trip-card--state { padding-bottom: 0; }
  .trip-card__state { max-width: 100%; padding: 0; }
  .trip-card__state h3 { font-size: 26px; line-height: 38px; }
  .trip-card__state p { font-size: 17px; line-height: 30px; }
}
</style>
