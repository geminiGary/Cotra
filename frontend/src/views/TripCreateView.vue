<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createTrip, getTrip, updateTrip } from '@/api/trip'
import { useUserStore } from '@/store/user'
import CollageButton from '@/components/auth/CollageButton.vue'
import TripSessionDialog from '@/components/trips/TripSessionDialog.vue'
import createPaper from '@/assets/trips/figma/create-paper.png'
import posterPaper from '@/assets/trips/figma/poster-paper.png'
import sun from '@/assets/trips/figma/poster-sun.svg'
import lake from '@/assets/trips/figma/lake-illustration.png'
import water from '@/assets/trips/figma/lake-extension.png'

const props = defineProps({ editing: Boolean })
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const ownerId = userStore.userId
const tripId = String(route.params.tripId || '')
const draftKey = props.editing ? `cotra:trip-edit:${ownerId}:${tripId}` : `cotra:trip-create:${ownerId}`
const loadState = ref(props.editing ? 'loading' : 'ready')
const loadMessage = ref('')
const loadRetryable = ref(true)
const loadController = new AbortController()
const form = reactive({ title: '', startTime: '', endTime: '', description: '' })
const errors = reactive({ title: '', startTime: '', endTime: '', description: '' })
const saving = ref(false)
const submitted = ref(false)
const serverError = ref('')
const sessionExpired = ref(false)
const titleInput = ref(null)
const startInput = ref(null)
const endInput = ref(null)
const descriptionInput = ref(null)
const titleLength = computed(() => form.title.length)
const descriptionLength = computed(() => form.description.length)

function dateOnly(value) { return typeof value === 'string' ? value.slice(0, 10) : '' }
// Keep calendar dates local; the current API accepts LocalDateTime values.
function apiDate(value) { return value ? `${value}T00:00:00` : null }

function onStartChange(value) {
  errors.startTime = ''
  errors.endTime = ''
  if (!props.editing && value && !form.endTime) form.endTime = value
}

// A session-expiry draft belongs only to its author and this trip.
function restoreDraft() {
  try {
    const draft = JSON.parse(sessionStorage.getItem(draftKey) || 'null')
    if (draft && String(draft.ownerId) === String(ownerId)) {
      for (const key of Object.keys(form)) {
        if (typeof draft[key] === 'string') form[key] = ['startTime', 'endTime'].includes(key) ? dateOnly(draft[key]) : draft[key]
      }
      if (!form.endTime) form.endTime = form.startTime
    }
  } catch { /* Storage may be unavailable; the current form remains usable. */ }
}
if (!props.editing) restoreDraft()

async function loadEdit() {
  loadState.value = 'loading'
  if (!/^[1-9]\d{0,18}$/.test(tripId) || BigInt(tripId) > 9223372036854775807n) { loadMessage.value = '旅行链接无效'; loadRetryable.value = false; loadState.value = 'error'; return }
  try {
    const trip = await getTrip(tripId, loadController.signal)
    if (loadController.signal.aborted) return
    if (String(trip.creatorId) !== String(ownerId)) { loadMessage.value = '仅创建者可编辑旅行'; loadRetryable.value = false; loadState.value = 'error'; return }
    for (const key of Object.keys(form)) form[key] = ['startTime', 'endTime'].includes(key) ? dateOnly(trip[key]) : trip[key] || ''
    restoreDraft()
    loadState.value = 'ready'
  } catch (error) {
    if (loadController.signal.aborted) return
    if (error.response?.status === 401) {
      userStore.clearSession()
      await router.replace({ path: '/login', query: { redirect: route.fullPath } })
      return
    }
    loadRetryable.value = ![400, 403, 404].includes(error.response?.status)
    loadMessage.value = ({ 403: '无权修改此旅行', 404: '旅行不存在' })[error.response?.status] || '加载失败，请重试'
    loadState.value = 'error'
  }
}
onMounted(() => { if (props.editing) loadEdit() })
onBeforeUnmount(() => loadController.abort())

function validate() {
  Object.keys(errors).forEach(key => { errors[key] = '' })
  if (!form.title.trim()) errors.title = '请输入旅行标题'
  else if (form.title.trim().length > 100) errors.title = '标题最多 100 字'
  if (!form.startTime) errors.startTime = '请选择开始日期'
  if (!form.endTime) errors.endTime = '请选择结束日期'
  else if (form.startTime && form.endTime < form.startTime) errors.endTime = '结束日期不能早于开始日期'
  if (form.description.trim().length > 500) errors.description = '说明最多 500 字'
  const first = Object.keys(errors).find(key => errors[key])
  if (first) ({ title: titleInput, startTime: startInput, endTime: endInput, description: descriptionInput })[first].value?.focus()
  return !first
}

async function submit() {
  if (saving.value || submitted.value || loadState.value !== 'ready' || !validate()) return
  saving.value = true
  serverError.value = ''
  try {
    const payload = { title: form.title.trim(), startTime: apiDate(form.startTime), endTime: apiDate(form.endTime), description: form.description.trim() || null }
    const trip = await (props.editing ? updateTrip(tripId, payload) : createTrip(payload))
    submitted.value = true
    try { sessionStorage.removeItem(draftKey) } catch { /* No draft to clear. */ }
    ElMessage.success(props.editing ? '修改已保存' : '旅行已创建')
    await router.push({ name: 'trip-detail', params: { tripId: String(trip.tripId) } })
  } catch (error) {
    const status = error.response?.status
    if (status === 401) {
      try { sessionStorage.setItem(draftKey, JSON.stringify({ ownerId, ...form })) } catch { /* Keep input in the current page. */ }
      userStore.clearSession()
      sessionExpired.value = true
    } else if (status === 400) {
      const message = (error.response.data?.message || '请检查填写内容').replaceAll('开始时间', '开始日期').replaceAll('结束时间', '结束日期')
      const field = message.includes('标题') ? 'title' : message.includes('结束') ? 'endTime' : message.includes('开始') ? 'startTime' : message.includes('说明') ? 'description' : null
      if (field) errors[field] = message
      else serverError.value = message
    } else if (props.editing && status === 409) {
      serverError.value = error.response.data?.message || '请调整旅行日期，确保包含所有已有到访。'
    } else if (props.editing && [403, 404].includes(status)) {
      loadRetryable.value = false
      loadMessage.value = status === 403 ? '仅创建者可编辑旅行' : '旅行不存在'
      loadState.value = 'error'
    } else {
      serverError.value = ({ 403: '无权修改此旅行', 404: '旅行已不存在' })[status] || (props.editing ? '保存失败，请重试' : '创建失败，请重试')
    }
  } finally {
    saving.value = false
  }
}
function returnToTrips() {
  if (saving.value) return
  if (props.editing) {
    try { sessionStorage.removeItem(draftKey) } catch { /* The current editor can still be closed. */ }
  }
  router.push(props.editing ? { name: 'trip-detail', params: { tripId } } : '/trips')
}
function loginAgain() { router.push({ path: '/login', query: { redirect: route.fullPath } }) }
onBeforeRouteLeave(() => !saving.value || submitted.value)
</script>

<template>
  <section class="trip-create" aria-labelledby="create-title">
    <header class="trip-create__heading">
      <h1 id="create-title">{{ editing ? '编辑旅行' : '新建旅行' }}</h1>
      <div class="trip-create__underline" aria-hidden="true"></div>
      <p v-if="!editing">把下一段旅程，先写在这里。</p>
    </header>

    <div v-if="loadState === 'loading'" class="trip-create__load" role="status">加载中…</div>
    <div v-else-if="loadState === 'error'" class="trip-create__load" role="alert"><p>{{ loadMessage }}</p><button v-if="loadRetryable" type="button" @click="loadEdit">重试</button><router-link v-else to="/trips">返回我的旅行</router-link></div>
    <div v-else class="trip-create__columns">
      <form class="trip-create__form" novalidate :aria-busy="saving" @submit.prevent="submit">
        <img class="trip-create__paper" :src="createPaper" width="824" height="735" alt="" aria-hidden="true" />
        <h2>旅行信息</h2>
        <p v-if="serverError" class="trip-create__failure" role="alert">{{ serverError }}</p>
        <fieldset :disabled="saving || submitted">
          <div class="trip-field">
            <div class="trip-field__label"><label for="create-trip-title">旅行标题 <span aria-hidden="true">*</span></label><span class="trip-field__counter">{{ titleLength }} / 100</span></div>
            <input id="create-trip-title" ref="titleInput" v-model="form.title" type="text" required autocomplete="off" :aria-invalid="Boolean(errors.title)" :aria-describedby="errors.title ? 'create-title-error' : undefined" @input="errors.title = ''" />
            <p v-if="errors.title" id="create-title-error" class="trip-field__error" role="alert">{{ errors.title }}</p>
          </div>
          <div class="trip-create__dates">
            <div class="trip-field" :class="{ 'is-invalid': errors.startTime }">
              <label for="create-trip-start">开始日期 <span aria-hidden="true">*</span></label>
              <el-date-picker id="create-trip-start" ref="startInput" v-model="form.startTime" type="date" format="YYYY-MM-DD" value-format="YYYY-MM-DD" :placeholder="''" :disabled="saving || submitted" :aria-invalid="Boolean(errors.startTime)" :aria-describedby="errors.startTime ? 'create-start-error' : undefined" aria-required="true" popper-class="travel-calendar" @change="onStartChange" />
              <p v-if="errors.startTime" id="create-start-error" class="trip-field__error" role="alert">{{ errors.startTime }}</p>
            </div>
            <div class="trip-field" :class="{ 'is-invalid': errors.endTime }">
              <label for="create-trip-end">结束日期 <span aria-hidden="true">*</span></label>
              <el-date-picker id="create-trip-end" ref="endInput" v-model="form.endTime" type="date" format="YYYY-MM-DD" value-format="YYYY-MM-DD" placeholder="可与开始日期相同" :disabled="saving || submitted" :aria-invalid="Boolean(errors.endTime)" :aria-describedby="errors.endTime ? 'create-end-error' : undefined" aria-required="true" popper-class="travel-calendar" @change="errors.endTime = ''" />
              <p v-if="errors.endTime" id="create-end-error" class="trip-field__error" role="alert">{{ errors.endTime }}</p>
            </div>
          </div>
          <div class="trip-field">
            <div class="trip-field__label"><label for="create-trip-description">旅行说明<span class="trip-field__optional">（选填）</span></label><span class="trip-field__counter">{{ descriptionLength }} / 500</span></div>
            <textarea id="create-trip-description" ref="descriptionInput" v-model="form.description" rows="3" :aria-invalid="Boolean(errors.description)" :aria-describedby="errors.description ? 'create-description-error' : undefined" @input="errors.description = ''"></textarea>
            <p v-if="errors.description" id="create-description-error" class="trip-field__error" role="alert">{{ errors.description }}</p>
          </div>
          <div class="trip-create__actions">
            <CollageButton variant="travel" :loading="saving" :disabled="submitted" :loading-text="editing ? '正在保存…' : '正在创建…'">{{ editing ? '保存修改' : '创建旅行' }}</CollageButton>
            <button class="trip-create__return" type="button" :disabled="saving || submitted" @click="returnToTrips">{{ editing ? '取消' : '返回我的旅行' }}</button>
          </div>
        </fieldset>
      </form>

      <aside class="trip-create__poster" aria-label="旅行拼贴">
        <img class="trip-create__poster-paper" :src="posterPaper" width="408" height="468" alt="" aria-hidden="true" />
        <div class="trip-create__blue-paper" aria-hidden="true"></div>
        <img class="trip-create__sun" :src="sun" alt="" aria-hidden="true" />
        <div class="trip-create__yellow-paper" aria-hidden="true"></div>
        <p class="trip-create__slogan">下一站，<br />从这里出发。</p>
        <img class="trip-create__lake" :src="lake" width="768" height="256" alt="" aria-hidden="true" />
        <img class="trip-create__water" :src="water" width="424" height="104" alt="" aria-hidden="true" />
        <p class="trip-create__stamp">COTRA / TRAVEL NOTES</p>
      </aside>
      <div class="trip-create__mobile-art" aria-hidden="true">
        <img :src="lake" width="768" height="256" alt="" />
        <img :src="water" width="424" height="104" alt="" />
      </div>
    </div>
    <TripSessionDialog v-model="sessionExpired" @login="loginAgain" />
  </section>
</template>

<style scoped>
.trip-create { width: calc(100% - 96px); max-width: 1280px; margin: 0 auto; padding-top: 44px; }
.trip-create__load { display: flex; align-items: center; justify-content: space-between; gap: 24px; margin-top: 32px; padding: 20px 24px; border-radius: 8px; background: #f7eedc; font-size: 20px; line-height: 32px; }
.trip-create__load p { margin: 0; }
.trip-create__load a { color: #0043e0; font: inherit; text-decoration: none; }
.trip-create__load button { border: 1px solid #0043e0; border-radius: 6px; padding: 8px 16px; background: #fbf9f4; color: #0043e0; font: inherit; cursor: pointer; }
.trip-create__heading h1 { margin: 0; font-size: 64px; font-weight: 900; line-height: 88px; }
.trip-create__underline { width: 116px; height: 6px; margin-top: 12px; background: var(--cotra-color-yellow); }
.trip-create__heading > p { margin: 12px 0 0; color: #33416a; font-size: 24px; font-weight: 500; line-height: 36px; }
.trip-create__columns { display: grid; grid-template-columns: minmax(0, 824fr) minmax(0, 408fr); gap: 48px; align-items: start; margin-top: 32px; }
.trip-create__form { position: relative; isolation: isolate; min-width: 0; padding: 36px; overflow: hidden; border-radius: 12px; background: #fbf9f4; box-shadow: 0 6px 20px #33291414; }
.trip-create__paper { position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; object-fit: cover; pointer-events: none; }
.trip-create__form h2 { margin: 0 0 24px; font-size: 30px; font-weight: 700; line-height: 42px; }
.trip-create__form fieldset { display: grid; gap: 24px; min-width: 0; margin: 0; padding: 0; border: 0; }
.trip-field { display: grid; align-content: start; gap: 8px; min-width: 0; }
.trip-field label { font-size: 22px; font-weight: 700; line-height: 32px; }
.trip-field__label { display: flex; justify-content: space-between; align-items: baseline; gap: 16px; }
.trip-field__optional { white-space: nowrap; }
.trip-field__counter { flex: none; color: #33416a; font-size: 16px; font-weight: 400; line-height: 26px; }
.trip-field > input, .trip-field > textarea { display: block; box-sizing: border-box; width: 100%; min-width: 0; margin: 0; padding: 15px 20px; border: 1px solid #33416a; border-radius: 8px; background: #fff; color: inherit; font: inherit; font-size: 22px; font-weight: 400; line-height: 32px; }
.trip-field > input { height: 64px; }
.trip-field > textarea { min-height: 144px; resize: vertical; }
.trip-field > input:focus-visible, .trip-field > textarea:focus-visible { outline: 3px solid #0043e033; outline-offset: 3px; }
.trip-field [aria-invalid='true'] { border-color: #b42318; }
.trip-field > input:disabled, .trip-field > textarea:disabled { background: #f7eedc; cursor: wait; }
.trip-create__dates { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 24px; }
.trip-field :deep(.el-date-editor.el-input) { width: 100%; height: 64px; --el-input-height: 64px; --el-font-size-base: 22px; }
.trip-field :deep(.el-input__wrapper) { padding: 0 20px; border: 1px solid #33416a; border-radius: 8px; background: #fff; box-shadow: none; }
.trip-field :deep(.el-input__prefix) { display: none; }
.trip-field :deep(.el-input__inner) { height: 62px; color: #0e1a42; font-family: 'Cotra Travel', 'Noto Sans SC', 'Microsoft YaHei', sans-serif; font-size: 22px; font-weight: 400; line-height: 32px; }
.trip-field :deep(.el-input__wrapper.is-focus) { border-color: #0043e0; outline: 3px solid #0043e033; outline-offset: 3px; }
.trip-field.is-invalid :deep(.el-input__wrapper) { border-color: #b42318; }
.trip-field :deep(.el-input.is-disabled .el-input__wrapper) { background: #f7eedc; }
.trip-field__error { margin: 0; color: #b42318; font-size: 16px; font-weight: 400; line-height: 24px; }
.trip-create__failure { margin: 0 0 24px; padding: 14px 16px; border: 1px solid #b42318; border-radius: 8px; background: #f7eedc; color: #b42318; font-size: 18px; line-height: 28px; }
.trip-create__actions { display: flex; align-items: center; gap: 24px; }
.trip-create__return { padding: 0; border: 0; background: none; color: #0242fa; font: inherit; font-size: 20px; font-weight: 700; line-height: 30px; cursor: pointer; }
.trip-create__return:focus-visible { outline: 3px solid #0043e0; outline-offset: 5px; }
.trip-create__return:disabled { opacity: .45; cursor: wait; }
.trip-create__poster { position: relative; isolation: isolate; aspect-ratio: 408 / 468; overflow: hidden; border-radius: 12px; background: #f7eedc; }
.trip-create__poster-paper { position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; object-fit: cover; }
.trip-create__blue-paper { position: absolute; left: 59.8%; top: 2.56%; width: 46.57%; height: 19.66%; transform: rotate(8deg); transform-origin: top left; background: #0043e0; }
.trip-create__sun { position: absolute; left: 72.55%; top: 32.05%; }
.trip-create__yellow-paper { position: absolute; left: 7.35%; top: 50.85%; width: 46.08%; height: 3.42%; transform: rotate(-3deg); transform-origin: top left; background: #fcb90e; }
.trip-create__slogan { position: absolute; left: 7.84%; top: 8.97%; margin: 0; font-size: clamp(28px, 2.5vw, 40px); font-weight: 900; line-height: 1.5; }
.trip-create__lake { position: absolute; left: 0; top: 58.12%; width: 100%; height: auto; }
.trip-create__water { position: absolute; right: 0; top: 87.18%; width: 55.2083%; height: auto; }
.trip-create__stamp { position: absolute; top: 91.45%; left: 7.84%; margin: 0; color: #0043e0; font-family: 'Poppins', sans-serif; font-size: 13px; font-weight: 800; line-height: 24px; }
.trip-create__mobile-art { display: none; }
@media (max-width: 1250px) {
  .trip-create { width: calc(100% - 64px); }
  .trip-create__columns { grid-template-columns: minmax(0, 2fr) minmax(0, 1fr); gap: 28px; }
  .trip-create__form { padding: 28px; }
  .trip-create__dates { grid-template-columns: 1fr; }
  .trip-create__actions { flex-wrap: wrap; gap: 20px; }
  .trip-create__sun { transform: scale(.75); transform-origin: top left; }
  .trip-create__stamp { font-size: 10px; line-height: 18px; }
}
@media (max-width: 900px) {
  .trip-create__columns { grid-template-columns: 1fr; }
  .trip-create__poster { display: none; }
  .trip-create__dates { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .trip-create__heading h1 { font-size: 48px; line-height: 64px; }
}
@media (max-width: 650px) {
  .trip-create { width: calc(100% - 48px); padding-top: 24px; }
  .trip-create__heading h1 { font-size: 40px; line-height: 56px; }
  .trip-create__heading > p { font-size: 18px; line-height: 30px; }
  .trip-create__columns { gap: 24px; margin-top: 24px; }
  .trip-create__form { padding: 24px; }
  .trip-create__form h2 { font-size: 26px; line-height: 36px; }
  .trip-create__dates { grid-template-columns: 1fr; }
  .trip-field__label { gap: 8px; }
  .trip-field__counter { font-size: 14px; }
  .trip-field label { font-size: 20px; }
  .trip-field > textarea { min-height: 176px; }
  .trip-create__actions { flex-direction: column; align-items: center; }
  .trip-create__return { font-size: 18px; }
  .trip-create__mobile-art { position: relative; display: block; aspect-ratio: 768 / 360; overflow: hidden; }
  .trip-create__mobile-art img:first-child { display: block; width: 100%; height: auto; }
  .trip-create__mobile-art img:last-child { position: absolute; top: 71.1111%; right: 0; width: 55.2083%; height: auto; }
}
</style>

<style>
.travel-calendar.el-picker__popper { --el-color-primary: #0043e0; --el-text-color-primary: #0e1a42; --el-text-color-regular: #33416a; --el-bg-color-overlay: #fbf9f4; font-family: 'Cotra Travel', 'Noto Sans SC', 'Microsoft YaHei', sans-serif; }
.travel-calendar .el-picker-panel { color: #0e1a42; background: #fbf9f4; }
.travel-calendar .el-date-picker { width: min(322px, calc(100vw - 26px)); }
.travel-calendar .el-date-picker .el-picker-panel__content { width: auto; }
</style>
