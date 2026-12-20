<script setup>
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { addTripMember, listTripMembers, removeTripMember } from '@/api/trip'
import { useUserStore } from '@/store/user'
import CollageButton from '@/components/auth/CollageButton.vue'
import TripDeleteDialog from './TripDeleteDialog.vue'

const props = defineProps({ tripId: { type: [Number, String], required: true } })
const emit = defineEmits(['loaded', 'busy', 'session-expired', 'access-lost', 'left'])
const userStore = useUserStore()
const members = ref([])
const loading = ref(true)
const loadError = ref('')
const username = ref('')
const usernameInput = ref(null)
const addError = ref('')
const working = ref(false)
const target = ref(null)
const confirmVisible = ref(false)
const confirmError = ref('')
let activeRequest
let alive = true
const me = computed(() => members.value.find(member => String(member.userId) === String(userStore.userId)))
const isOwner = computed(() => me.value?.role === 'owner')
const leaving = computed(() => target.value && String(target.value.userId) === String(userStore.userId))
const memberName = member => member?.nickname?.trim() || member?.username || '旅行同伴'
const initial = member => Array.from(memberName(member))[0]
const heading = computed(() => leaving.value ? '退出这趟旅行？' : '移除这位同伴？')
const message = computed(() => leaving.value ? '退出后，你将无法查看这趟旅行。' : `${memberName(target.value)}将无法访问这趟旅行。`)

function setWorking(value) { working.value = value; emit('busy', value) }
function accessError(error) {
  const status = error.response?.status
  if (status === 401) { setWorking(false); emit('session-expired'); return true }
  if (status === 403 || status === 404) { setWorking(false); members.value = []; emit('loaded', []); emit('access-lost', status); return true }
  return false
}
function publish(list) { members.value = list; emit('loaded', list) }

async function loadMembers({ keep = false } = {}) {
  activeRequest?.abort()
  const controller = new AbortController()
  activeRequest = controller
  loading.value = true
  loadError.value = ''
  if (!keep) publish([])
  try {
    const list = await listTripMembers(props.tripId, controller.signal)
    if (!alive || controller !== activeRequest || controller.signal.aborted) return
    publish(list)
  } catch (error) {
    if (!alive || controller.signal.aborted || controller !== activeRequest || accessError(error)) return
    loadError.value = keep ? '同伴名单更新失败，请重试' : '同伴加载失败，请重试'
  } finally { if (controller === activeRequest) loading.value = false }
}

async function add() {
  if (working.value || !isOwner.value) return
  const value = username.value.trim()
  addError.value = !value ? '请输入同伴用户名' : Array.from(value).length > 50 ? '用户名最多 50 个字符' : ''
  if (addError.value) { usernameInput.value?.focus(); return }
  setWorking(true)
  addError.value = ''
  try {
    const list = await addTripMember(props.tripId, value)
    if (!alive) return
    publish(list)
    username.value = ''
    ElMessage.success('同伴已添加')
    nextTick(() => usernameInput.value?.focus())
  } catch (error) {
    if (!alive) return
    const status = error.response?.status
    if (status === 401) { accessError(error); return }
    if (status === 403) { setWorking(false); addError.value = '仅创建者可添加同伴'; await loadMembers({ keep: true }); return }
    if (status === 404 && error.response.data?.message?.includes('旅行')) { accessError(error); return }
    addError.value = status === 404 ? '用户不存在' : status === 409 ? '该用户已是旅行成员' : status === 400 ? error.response.data?.message || '请检查用户名' : '添加失败，请重试'
  } finally { if (alive) setWorking(false) }
}
function askRemove(member) {
  if (working.value || member.role === 'owner') return
  target.value = member
  confirmError.value = ''
  confirmVisible.value = true
}
async function confirm() {
  if (working.value || !target.value) return
  const member = target.value
  const isLeaving = String(member.userId) === String(userStore.userId)
  setWorking(true)
  confirmError.value = ''
  try {
    await removeTripMember(props.tripId, member.userId)
    if (!alive) return
    confirmVisible.value = false
    if (isLeaving) {
      setWorking(false)
      ElMessage.success('已退出旅行')
      emit('left')
      return
    }
    publish(members.value.filter(item => String(item.userId) !== String(member.userId)))
    ElMessage.success('同伴已移除')
    await loadMembers({ keep: true })
  } catch (error) {
    if (!alive) return
    const status = error.response?.status
    if (status === 401) { confirmVisible.value = false; accessError(error); return }
    if (status === 404) {
      confirmVisible.value = false
      if (isLeaving) { setWorking(false); emit('left'); return }
      publish(members.value.filter(item => String(item.userId) !== String(member.userId)))
      await loadMembers({ keep: true })
    } else if (status === 403) { confirmVisible.value = false; setWorking(false); ElMessage.error('没有操作权限'); await loadMembers({ keep: true }) }
    else if (status === 400 || status === 409) confirmError.value = error.response.data?.message || '无法执行此操作'
    else confirmError.value = isLeaving ? '退出失败，请重试' : '移除失败，请重试'
  } finally { if (alive) setWorking(false) }
}
watch(() => props.tripId, () => loadMembers(), { immediate: true })
onBeforeUnmount(() => { alive = false; activeRequest?.abort() })
</script>

<template>
  <section class="trip-members" aria-labelledby="members-title" :aria-busy="working">
    <header class="trip-members__header"><h2 id="members-title">旅行同伴</h2><div class="trip-members__summary"><span v-if="members.length">{{ members.length }}人同行</span><button v-if="me?.role === 'member'" type="button" :disabled="working" @click="askRemove(me)">退出旅行</button></div></header>
    <form v-if="isOwner" class="trip-members__add" novalidate @submit.prevent="add">
      <label for="member-username">同伴用户名</label>
      <div class="trip-members__add-row"><input id="member-username" ref="usernameInput" v-model="username" autocomplete="off" type="text" :disabled="working" :aria-invalid="Boolean(addError)" :aria-describedby="addError ? 'member-add-error' : undefined" @input="addError = ''" /><CollageButton variant="travel" :loading="working && !confirmVisible" :disabled="working && confirmVisible" loading-text="正在添加…">添加同伴</CollageButton></div>
      <p v-if="addError" id="member-add-error" class="trip-members__error" role="alert">{{ addError }}</p>
    </form>
    <div v-if="loadError" class="trip-members__feedback" role="alert"><p>{{ loadError }}</p><button type="button" :disabled="working" @click="loadMembers({ keep: members.length > 0 })">重试</button></div>
    <p v-else-if="loading" class="trip-members__loading" role="status">加载同伴中…</p>
    <ul v-if="members.length" class="trip-members__list">
      <li v-for="member in members" :key="member.userId" class="trip-member">
        <span class="trip-member__avatar" aria-hidden="true">{{ initial(member) }}</span>
        <div class="trip-member__identity"><h3>{{ memberName(member) }}<span v-if="String(member.userId) === String(userStore.userId)">（你）</span></h3><p>@{{ member.username }}</p></div>
        <span class="trip-member__role">{{ member.role === 'owner' ? '创建者' : '同行者' }}</span>
        <button v-if="isOwner && member.role !== 'owner'" class="trip-member__remove" type="button" :disabled="working" :aria-label="`移除同伴：${memberName(member)}`" @click="askRemove(member)">移除</button>
      </li>
    </ul>
    <TripDeleteDialog v-model="confirmVisible" :heading="heading" :message="message" :confirm-label="leaving ? '退出旅行' : '确认移除'" :loading-label="leaving ? '正在退出…' : '正在移除…'" :loading="working" :error="confirmError" @confirm="confirm" />
  </section>
</template>

<style scoped>
.trip-members { margin-top: 48px; padding: 32px; border-radius: 12px; background: #f7eedc; }
.trip-members__header { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 16px 24px; }
.trip-members h2 { margin: 0; font-size: 32px; font-weight: 700; line-height: 48px; }
.trip-members__summary { display: flex; flex-wrap: wrap; align-items: center; gap: 24px; color: #33416a; font-size: 20px; line-height: 30px; }
.trip-members button:not(.collage-button) { padding: 10px 20px; border: 1px solid #33416a; border-radius: 8px; background: transparent; color: inherit; font: inherit; font-size: 18px; font-weight: 700; line-height: 28px; cursor: pointer; }
.trip-members button:disabled { cursor: wait; opacity: .6; }
.trip-members button:focus-visible, .trip-members input:focus-visible { outline: 3px solid #0043e066; outline-offset: 4px; }
.trip-members__add { display: grid; gap: 8px; margin-top: 24px; }
.trip-members__add label { font-size: 18px; font-weight: 700; line-height: 28px; }
.trip-members__add-row { display: flex; align-items: center; gap: 24px; min-width: 0; }
.trip-members__add-row input { flex: 1; min-width: 0; width: 100%; height: 54px; padding: 0 20px; border: 1px solid #33416a; border-radius: 8px; background: #fbf9f4; color: inherit; font: inherit; font-size: 22px; line-height: 32px; }
.trip-members__add-row input[aria-invalid='true'] { border-color: #b42318; }
.trip-members__add-row input:disabled { opacity: .65; }
.trip-members__error { margin: 0; color: #b42318; font-size: 18px; line-height: 28px; }
.trip-members__list { display: grid; gap: 12px; margin: 24px 0 0; padding: 0; list-style: none; }
.trip-member { display: grid; grid-template-columns: 48px minmax(0, 1fr) auto auto; gap: 16px; align-items: center; min-width: 0; padding: 16px 20px; border-radius: 8px; background: #fbf9f4; }
.trip-member__avatar { display: grid; place-items: center; width: 48px; height: 48px; border-radius: 50%; background: #f7eedc; color: #0043e0; font-size: 22px; font-weight: 700; }
.trip-member__identity { min-width: 0; }
.trip-member h3 { margin: 0; overflow-wrap: anywhere; font-size: 22px; font-weight: 700; line-height: 33px; }
.trip-member h3 span { white-space: nowrap; }
.trip-member__identity p { margin: 4px 0 0; overflow-wrap: anywhere; color: #33416a; font-size: 16px; line-height: 24px; }
.trip-member__role { color: #33416a; font-size: 18px; line-height: 28px; white-space: nowrap; }
.trip-members .trip-member__remove { padding: 8px 16px; border-radius: 6px; }
.trip-members__loading { margin: 24px 0 0; color: #33416a; font-size: 18px; line-height: 28px; }
.trip-members__feedback { display: flex; align-items: center; justify-content: space-between; gap: 20px; margin-top: 24px; color: #33416a; font-size: 18px; line-height: 28px; }
.trip-members__feedback p { margin: 0; }
@media (max-width: 650px) {
  .trip-members { margin-top: 40px; padding: 24px; }
  .trip-members h2 { font-size: 28px; line-height: 42px; }
  .trip-members__summary { gap: 12px; font-size: 16px; line-height: 24px; }
  .trip-members__add { gap: 12px; }
  .trip-members__add-row { flex-direction: column; align-items: center; gap: 12px; }
  .trip-member { grid-template-columns: 44px minmax(0, 1fr); gap: 12px; padding: 16px; }
  .trip-member__avatar { width: 44px; height: 44px; font-size: 20px; }
  .trip-member h3 { font-size: 20px; line-height: 30px; }
  .trip-member__identity p { font-size: 14px; line-height: 21px; }
  .trip-member__role { grid-column: 1 / -1; grid-row: 2; align-self: center; font-size: 16px; line-height: 24px; }
  .trip-members .trip-member__remove { grid-column: 2; grid-row: 2; justify-self: end; font-size: 16px; line-height: 24px; }
  .trip-members__error { font-size: 16px; line-height: 26px; }
}
</style>
