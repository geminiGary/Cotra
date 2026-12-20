<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { onBeforeRouteLeave, onBeforeRouteUpdate, useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { deleteTrip, getTrip } from '@/api/trip'
import CollageButton from '@/components/auth/CollageButton.vue'
import TripDeleteDialog from '@/components/trips/TripDeleteDialog.vue'
import TripMembers from '@/components/trips/TripMembers.vue'
import TripJournal from '@/components/journal/TripJournal.vue'
import { validateTripId } from '@/utils/trip'
import { useUserStore } from '@/store/user'
import cardPaper from '@/assets/trips/figma/card-paper.png'
import lake from '@/assets/trips/figma/lake-illustration.png'
import lakeExtension from '@/assets/trips/figma/lake-extension.png'
import queryPaper from '@/assets/trips/figma/query-paper-title.png'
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
const members = ref([])
const membersBusy = ref(false)
const state = ref('idle')
const errorTitle = ref('')
const retryable = ref(false)
const deleteVisible = ref(false)
const deleting = ref(false)
const deleteError = ref('')
let activeRequest = null
let alive = true

const start = computed(() => dateOnly(trip.value?.startTime))
const end = computed(() => dateOnly(trip.value?.endTime))
const singleDay = computed(() => !end.value || end.value === start.value)
const creatorName = computed(() => {
  const creator = members.value.find(member => String(member.userId) === String(trip.value?.creatorId))
  return creator?.nickname?.trim() || creator?.username || ''
})
const canManage = computed(() => members.value.some(member => String(member.userId) === String(userStore.userId) && member.role === 'owner'))
const created = computed(() => String(trip.value?.createdAt || '').replace('T', ' ').slice(0, 16))

function dateOnly(value) { return value ? String(value).slice(0, 10) : '' }

async function expireSession() {
  membersBusy.value = false
  userStore.clearSession()
  await router.replace({ path: '/login', query: { redirect: route.fullPath } })
}

async function load() {
  activeRequest?.abort()
  activeRequest = null
  trip.value = null
  members.value = []
  deleteVisible.value = false
  errorTitle.value = ''
  const id = String(route.params.tripId || '')
  queryId.value = id
  inputError.value = id ? validateTripId(id) : ''
  if (!id || inputError.value) { state.value = 'idle'; return }
  const controller = new AbortController()
  activeRequest = controller
  state.value = 'loading'
  try {
    const result = await getTrip(id, controller.signal)
    if (!alive || controller !== activeRequest) return
    trip.value = result
    state.value = 'detail'
  } catch (error) {
    if (!alive || controller.signal.aborted || controller !== activeRequest) return
    const status = error.response?.status
    if (status === 401) { await expireSession(); return }
    errorTitle.value = ({ 400: '编号不正确', 403: '无权查看此旅行', 404: '旅行不存在' })[status] || '加载失败，请重试'
    retryable.value = ![400, 403, 404].includes(status)
    state.value = 'error'
  } finally {
    if (activeRequest === controller) activeRequest = null
  }
}

async function searchTrip() {
  if (deleting.value || membersBusy.value) return
  const id = queryId.value.trim()
  inputError.value = validateTripId(id)
  if (inputError.value) { queryInput.value?.focus(); return }
  queryId.value = id
  if (id === route.params.tripId) await load()
  else await router.push({ name: 'trip-detail', params: { tripId: id } })
}
function editQuery() { queryInput.value?.focus(); queryInput.value?.select() }
function openDelete() { if (!canManage.value || membersBusy.value) return; deleteError.value = ''; deleteVisible.value = true }
function membersAccessLost(status) {
  membersBusy.value = false
  members.value = []
  trip.value = null
  deleteVisible.value = false
  state.value = 'error'
  errorTitle.value = status === 404 ? '旅行不存在' : '已无法访问此旅行'
  retryable.value = false
}
function leftTrip() { membersBusy.value = false; router.replace('/trips') }
async function confirmDelete() {
  if (deleting.value || membersBusy.value || !trip.value || !canManage.value) return
  const id = String(trip.value.tripId)
  deleting.value = true
  deleteError.value = ''
  try {
    await deleteTrip(id)
    if (!alive) return
    deleteVisible.value = false
    trip.value = null
    ElMessage.success('旅行已删除')
    deleting.value = false
    await router.replace('/trips')
  } catch (error) {
    if (!alive) return
    const status = error.response?.status
    if (status === 401) { deleting.value = false; deleteVisible.value = false; await expireSession(); return }
    if (status === 404) {
      deleteVisible.value = false
      trip.value = null
      state.value = 'error'
      errorTitle.value = '旅行已不存在'
      retryable.value = false
    } else {
      if (status === 403) { deleteVisible.value = false; membersAccessLost(403) }
      else deleteError.value = '删除失败，请重试'
    }
  } finally { deleting.value = false }
}
watch(() => route.params.tripId, load, { immediate: true })
onBeforeRouteLeave(() => !deleting.value && !membersBusy.value)
onBeforeRouteUpdate(() => !deleting.value && !membersBusy.value)
onBeforeUnmount(() => { alive = false; activeRequest?.abort() })
</script>

<template>
  <section class="trip-page" aria-labelledby="trip-page-title">
    <header class="trip-page__heading">
      <h1 id="trip-page-title">查看旅行</h1>
      <CollageButton variant="travel" to="/trip-create">新建旅行</CollageButton>
    </header>
    <form class="trip-search" novalidate @submit.prevent="searchTrip">
      <img class="trip-search__paper" :src="queryPaper" width="1224" height="120" alt="" aria-hidden="true" />
      <label for="trip-id">旅行编号</label>
      <div class="trip-search__field">
        <input id="trip-id" ref="queryInput" v-model="queryId" type="text" inputmode="numeric" autocomplete="off" :disabled="deleting || membersBusy" :aria-describedby="inputError ? 'trip-search-error' : undefined" :aria-invalid="Boolean(inputError)" @input="inputError = ''" />
        <p v-if="inputError" id="trip-search-error" class="trip-search__error" role="alert">{{ inputError }}</p>
      </div>
      <button class="trip-search__button" type="submit" :disabled="state === 'loading' || deleting || membersBusy" :aria-busy="state === 'loading'">
        <img :src="queryButton" width="320" height="72" alt="" aria-hidden="true" />
        <span>{{ state === 'loading' ? '搜索中…' : '搜索旅行' }}</span>
      </button>
    </form>

    <div v-if="state === 'loading'" class="trip-feedback" role="status">加载中…</div>
    <div v-else-if="state === 'error'" class="trip-feedback" role="alert">
      <p>{{ errorTitle }}</p>
      <button class="trip-link-button" type="button" @click="retryable ? load() : editQuery()">{{ retryable ? '重试' : '重新搜索' }}</button>
    </div>

    <article v-if="trip" class="trip-card" aria-labelledby="trip-card-title">
      <img class="trip-card__paper" :src="cardPaper" width="1280" height="604" alt="" aria-hidden="true" />
      <div class="trip-card__ribbon">
        <img class="trip-card__fold" :src="ribbonFold" alt="" aria-hidden="true" />
        <img :src="ribbon" alt="" aria-hidden="true" />
        <h2 id="trip-card-title">旅行详情</h2>
      </div>
      <div class="trip-card__intro"><p class="trip-card__id">#{{ trip.tripId }}</p><h3 class="trip-card__title">{{ trip.title }}</h3></div>
      <div class="trip-card__art" aria-hidden="true"><img class="trip-card__lake" :src="lake" width="768" height="256" alt="" /><img class="trip-card__water" :src="lakeExtension" width="424" height="104" alt="" /></div>
      <dl class="trip-dates" :class="{ 'trip-dates--single': singleDay }">
        <div v-if="start"><dt>{{ singleDay ? '旅行日期' : '开始日期' }}</dt><dd><time :datetime="start">{{ start }}</time></dd></div>
        <div v-if="!singleDay"><dt>结束日期</dt><dd><time :datetime="end">{{ end }}</time></dd></div>
      </dl>
      <section v-if="trip.description?.trim()" class="trip-description" aria-labelledby="trip-description-title"><h4 id="trip-description-title">旅行说明</h4><p>{{ trip.description }}</p></section>
      <dl class="trip-meta">
        <div v-if="creatorName"><dt>创建者</dt><dd>{{ creatorName }}</dd></div>
        <div v-if="trip.createdAt"><dt>创建时间</dt><dd><time :datetime="trip.createdAt">{{ created }}</time></dd></div>
      </dl>
      <div v-if="canManage" class="trip-card__actions">
        <CollageButton variant="travel" :to="{ name: 'trip-edit', params: { tripId: String(trip.tripId) } }">修改旅行</CollageButton>
        <button class="trip-card__delete" type="button" @click="openDelete">删除旅行</button>
      </div>
    </article>
    <TripJournal v-if="trip" :trip="trip" :members="members" />
    <TripMembers v-if="trip" :trip-id="trip.tripId" @loaded="members = $event" @busy="membersBusy = $event" @session-expired="expireSession" @access-lost="membersAccessLost" @left="leftTrip" />
    <TripDeleteDialog v-model="deleteVisible" :title="trip?.title || ''" :loading="deleting" :error="deleteError" @confirm="confirmDelete" />
  </section>
</template>

<style scoped>
.trip-page { position: relative; left: 8px; width: calc(100% - 96px); max-width: 1312px; margin: 0 auto; padding-top: 40px; }
.trip-page__heading { display: flex; align-items: center; justify-content: space-between; gap: 32px; margin: 0 72px 0 48px; }
.trip-page h1 { margin: 0; font-size: 76px; font-weight: 900; line-height: 96px; }
.trip-search { position: relative; isolation: isolate; display: grid; grid-template-columns: 140px minmax(0, 1fr) 332px; align-items: start; gap: 24px; margin: 72px 44px 40px 36px; padding: 24px 52px 28px; overflow: hidden; border: 4px solid #f7eedc; border-radius: 12px; background: #f7eedc; }
.trip-search__paper { position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; object-fit: cover; pointer-events: none; }
.trip-search label { padding-top: 19px; font-size: 26px; font-weight: 700; line-height: 32px; }
.trip-search__field { min-width: 0; }
.trip-search input { display: block; width: 100%; height: 72px; padding: 0 22px; border: 1px solid #33416a; border-radius: 8px; background: #fff; color: inherit; font: inherit; font-size: 30px; line-height: 36px; }
.trip-search input[aria-invalid='true'] { border-color: #b42318; }
.trip-search__error { margin: 8px 0 0; color: #b42318; font-size: 16px; line-height: 24px; }
.trip-search__button { position: relative; width: 320px; height: 72px; margin-left: 12px; padding: 0 16px 0 4px; overflow: hidden; border: 0; border-right: 12px solid #ffbd0a; border-radius: 7px; background: var(--cotra-color-blue); color: #fff; font: inherit; font-size: 28px; font-weight: 700; line-height: 36px; cursor: pointer; }
.trip-search__button img { position: absolute; inset: 0; width: 100%; height: 100%; pointer-events: none; }
.trip-search__button span { position: relative; }
.trip-search__button:hover { filter: brightness(1.08); }
.trip-search__button:disabled { cursor: wait; opacity: .7; }
button:focus-visible, input:focus-visible, a:focus-visible { outline: 3px solid #0043e066; outline-offset: 4px; }
.trip-feedback { display: flex; align-items: center; justify-content: space-between; gap: 24px; margin: 0 44px 0 36px; padding: 16px 20px; border-radius: 8px; background: #f7eedc; color: #33416a; font-size: 18px; line-height: 30px; }
.trip-feedback p { margin: 0; }
.trip-link-button { flex: none; padding: 6px 16px; border: 1.5px solid var(--cotra-color-blue); border-radius: 6px; background: #fbf9f4; color: var(--cotra-color-blue); font: inherit; font-size: 16px; line-height: 26px; cursor: pointer; }
.trip-card { position: relative; isolation: isolate; min-height: 0; padding: 84px 52px 40px; }
.trip-card::before { content: ''; position: absolute; inset: -8px -16px -24px; z-index: -3; border: 32px solid transparent; border-image: url('@/assets/trips/figma/detail-paper-outline-title.svg') 32 fill / 32px / 0 stretch; pointer-events: none; }
.trip-card__paper { position: absolute; inset: 12px auto auto 12px; z-index: -2; width: calc(100% - 32px); height: calc(100% - 36px); object-fit: cover; pointer-events: none; }
.trip-card__ribbon { position: absolute; top: -8px; left: 7px; z-index: 1; width: 268px; height: 72px; }
.trip-card__ribbon > img:not(.trip-card__fold) { position: absolute; top: 0; left: 0; }
.trip-card__fold { position: absolute; top: 0; left: 240px; }
.trip-card__ribbon h2 { position: relative; margin: 7px 0 0 38px; font-size: 32px; font-weight: 900; line-height: 50px; }
.trip-card__intro { width: 48%; min-height: 160px; margin-bottom: 8px; }
.trip-card__id { margin: 0; color: #66708b; font-size: 20px; line-height: 32px; }
.trip-card__title { margin: 6px 0 0; overflow-wrap: anywhere; font-size: clamp(36px, 4.625vw, 74px); font-weight: 900; line-height: 1.3; }
.trip-card__art { position: absolute; top: 0; right: 0; z-index: -1; width: 58.5366%; aspect-ratio: 768 / 360; overflow: hidden; border-top-right-radius: 12px; pointer-events: none; }
.trip-card__lake { display: block; width: 100%; height: auto; }
.trip-card__water { position: absolute; top: 71.1111%; right: 0; width: 55.2083%; height: auto; }
.trip-dates { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 48px; max-width: 968px; margin: 0; padding-bottom: 24px; }
.trip-dates--single { grid-template-columns: 1fr; }
.trip-dates > div + div { padding-left: 48px; border-left: 2px solid #dfdacf; }
.trip-dates dt { color: #33416a; font-size: 22px; line-height: 30px; }
.trip-dates dd { margin: 6px 0 0; font-size: 38px; font-weight: 700; line-height: 48px; }
.trip-description { padding-top: 20px; border-top: 2px solid #dfdacf; color: #33416a; }
.trip-description h4 { margin: 0; font-size: 24px; font-weight: 700; line-height: 34px; }
.trip-description p { margin: 12px 0 0; overflow-wrap: anywhere; white-space: pre-wrap; font-size: 28px; font-weight: 500; line-height: 44px; }
.trip-meta { display: flex; flex-wrap: wrap; gap: 16px 44px; margin: 24px 0 0; padding-top: 24px; border-top: 2px solid #dfdacf; font-size: 22px; line-height: 32px; }
.trip-meta > div { display: flex; flex-wrap: wrap; gap: 8px 32px; min-width: 0; }
.trip-meta > div + div { padding-left: 44px; border-left: 2px solid #dfdacf; }
.trip-meta dt { color: #33416a; }
.trip-meta dd { margin: 0; overflow-wrap: anywhere; font-weight: 600; }
.trip-card__actions { display: flex; flex-wrap: wrap; align-items: center; gap: 24px; margin-top: 32px; }
.trip-card__delete { width: 160px; height: 52px; padding: 0 24px; border: 1.5px solid #0e1a42; border-radius: 8px; background: transparent; color: inherit; font: inherit; font-size: 22px; font-weight: 700; cursor: pointer; }
.trip-card__delete:hover { background: #f7eedc; }
@media (max-width: 1250px) {
  .trip-page { width: calc(100% - 64px); }
  .trip-page__heading { margin-inline: 16px; }
  .trip-search { grid-template-columns: 110px minmax(0, 1fr) 220px; gap: 20px; margin-inline: 16px; padding-inline: 24px; }
  .trip-search label { font-size: 22px; }
  .trip-search__button { width: 208px; font-size: 24px; }
  .trip-card { padding-inline: 36px; }
  .trip-dates { gap: 24px; }
  .trip-dates > div + div { padding-left: 24px; }
  .trip-dates dd { font-size: 30px; }
  .trip-description p { font-size: 24px; line-height: 40px; }
  .trip-meta { gap: 16px; font-size: 18px; }
  .trip-meta > div + div { padding-left: 16px; }
}
@media (max-width: 900px) {
  .trip-page { left: 0; padding-top: 32px; }
  .trip-page h1 { font-size: 48px; line-height: 64px; }
  .trip-page__heading { flex-wrap: wrap; gap: 20px; }
  .trip-search { grid-template-columns: minmax(0, 1fr) 192px; margin-top: 36px; padding: 24px; }
  .trip-search label { grid-column: 1 / -1; padding: 0; }
  .trip-search input, .trip-search__button { height: 60px; }
  .trip-search input { font-size: 24px; }
  .trip-search__button { width: 180px; }
  .trip-card__intro { min-height: 140px; }
  .trip-feedback { margin-inline: 16px; }
}
@media (max-width: 650px) {
  .trip-page { width: calc(100% - 48px); padding-top: 24px; }
  .trip-page__heading { margin: 0; }
  .trip-page h1 { font-size: 40px; line-height: 56px; }
  .trip-search { grid-template-columns: minmax(0, 1fr); gap: 14px; margin: 24px 0 32px; padding: 20px; }
  .trip-search label { font-size: 20px; line-height: 28px; }
  .trip-search input { height: 56px; padding-inline: 16px; }
  .trip-search__button { width: 100%; height: 56px; margin: 4px 0 0; font-size: 22px; }
  .trip-feedback { margin: 0; padding: 14px 16px; font-size: 16px; }
  .trip-card { padding: 84px 24px 28px; }
  .trip-card__ribbon { left: 4px; }
  .trip-card__intro { width: 100%; min-height: 0; margin: 0; }
  .trip-card__title { font-size: 36px; line-height: 48px; }
  .trip-card__art { position: relative; top: auto; right: auto; width: calc(100% + 48px); margin: 20px -24px 8px; border-radius: 0; }
  .trip-dates { grid-template-columns: 1fr; gap: 18px; }
  .trip-dates > div + div { padding: 18px 0 0; border-left: 0; border-top: 1px solid #dfdacf; }
  .trip-dates dt { font-size: 17px; line-height: 26px; }
  .trip-dates dd { font-size: 28px; line-height: 40px; }
  .trip-description h4 { font-size: 20px; line-height: 30px; }
  .trip-description p { font-size: 18px; line-height: 32px; }
  .trip-meta { display: grid; gap: 18px; font-size: 16px; line-height: 26px; }
  .trip-meta > div { display: block; }
  .trip-meta > div + div { padding: 0; border: 0; }
  .trip-meta dd { margin-top: 4px; }
  .trip-card__actions { justify-content: center; }
  .trip-card__delete { width: 160px; font-size: 20px; }
}
</style>
