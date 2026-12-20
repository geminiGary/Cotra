<script setup>
import { computed, onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { onBeforeRouteLeave, onBeforeRouteUpdate } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAction, useQuery, visitLabel } from './useJournal'
import LoadState from './LoadState.vue'
import PhotoGrid from './PhotoGrid.vue'

const props = defineProps({ api: Object, visits: Array, initial: Number })
const emit = defineEmits(['locked'])
const mode = ref('browse')
const draft = shallowRef([])
const sorting = computed(() => mode.value === 'sort')
const scope = ref(props.initial)
const target = ref(props.initial)
const selection = ref([])
const files = ref(null)
const progress = ref('')
const pending = new AbortController()
onBeforeUnmount(() => pending.abort())
const { busy, run } = useAction()
const locations = computed(() => Array.from(new Map(props.visits.map(v => [v.locationId, v])).values()))
const query = useQuery(signal => {
  const key = scope.value
  const params = key === 'trip' ? { unclassified: true }
    : typeof key === 'string' ? { locationId: Number(key.slice(1)) } : { visitId: key }
  return props.api.photos(signal, params)
}, [])
const photos = query.data
const dirty = computed(() => sorting.value && draft.value.some((p, i) => p !== photos.value[i]))

watch(() => busy.value || sorting.value, locked => emit('locked', locked))
watch(dirty, (changed, _, onCleanup) => {
  if (!changed) return
  const warn = event => {
    event.preventDefault()
    event.returnValue = true
  }
  window.addEventListener('beforeunload', warn)
  onCleanup(() => window.removeEventListener('beforeunload', warn))
})
function canLeave(to) {
  if (to.path === '/login' || !sorting.value) return true
  if (busy.value) return false
  return !dirty.value || window.confirm('照片顺序尚未保存，确定放弃调整并离开吗？')
}
onBeforeRouteLeave(canLeave)
onBeforeRouteUpdate(canLeave)

function changeMode(next) {
  if (busy.value) return
  selection.value = []
  draft.value = next === 'sort' ? photos.value.slice() : []
  mode.value = next
}
function reorder(from, to) {
  if (!sorting.value || busy.value || from === to || to < 0 || to >= draft.value.length) return
  const next = draft.value.slice()
  const [photo] = next.splice(from, 1)
  next.splice(to, 0, photo)
  draft.value = next
}
async function saveOrder() {
  if (!dirty.value || busy.value) return
  // 查询结果保留进入排序时的顺序，取消无需回写，保存时由服务器核对是否过期。
  const original = photos.value.map(p => p.photoId)
  const ordered = draft.value.map(p => p.photoId)
  let conflict = false
  const saved = await run(async () => {
    try {
      await props.api.reorderPhotos(original, ordered)
    } catch (error) {
      conflict = error.response?.status === 409
      throw error
    }
  }, '照片顺序已保存')
  if (saved || conflict) {
    changeMode('browse')
    query.reload()
  }
}

watch(scope, key => {
  selection.value = []
  target.value = typeof key === 'number' ? key : null
})
function refresh(destination) {
  changeMode('browse')
  if (scope.value && destination !== undefined) scope.value = destination || 'trip'
  query.reload()
}
async function upload(event) {
  const batch = Array.from(event.target.files)
  event.target.value = ''
  if (!batch.length || busy.value || mode.value !== 'browse') return
  const destination = target.value
  let count = 0
  const ok = await run(async () => {
    for (const file of batch) {
      progress.value = '上传中 ' + (count + 1) + ' / ' + batch.length
      if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 10 * 1024 * 1024) {
        throw new Error(file.name + ' 需要是 10 MB 以内的 JPG 或 PNG 图片')
      }
      pending.signal.throwIfAborted()
      await props.api.upload(file, destination, pending.signal)
      count++
    }
  }, '已上传 ' + batch.length + ' 张照片')
  if (pending.signal.aborted) return
  progress.value = ''
  if (!ok && count < batch.length) ElMessage.warning('已上传 ' + count + ' 张，剩余文件请从「' + batch[count].name + '」开始重试')
  if (count) refresh(destination)
}
async function move() {
  if (await run(() => props.api.movePhotos(selection.value, target.value), '照片已移动')) refresh(target.value)
}
async function remove() {
  if (await run(() => props.api.deletePhotos(selection.value), '照片已删除',
    '永久删除选中的 ' + selection.value.length + ' 张共享照片？所有同伴都将无法查看。')) refresh()
}
</script>

<template>
  <div class="jr-row jr-album-bar">
    <div class="jr-actions">
      <select v-model="scope" :disabled="busy || sorting" aria-label="照片筛选">
        <option :value="null">全部照片</option>
        <option value="trip">未分类照片</option>
        <optgroup label="按到访">
          <option v-for="v in visits" :key="v.visitId" :value="v.visitId">{{ visitLabel(v) }}</option>
        </optgroup>
        <optgroup label="按地点">
          <option v-for="v in locations" :key="v.locationId" :value="'L' + v.locationId">{{ v.regionName }} · {{ v.locationName }}</option>
        </optgroup>
      </select>
      <small v-if="!query.loading.value && !query.error.value">{{ photos.length }} 张</small>
    </div>
    <div v-if="sorting" class="jr-actions">
      <button :disabled="busy" @click="changeMode('browse')">取消</button>
      <button class="primary" :disabled="busy || !dirty" @click="saveOrder">{{ busy ? '保存中…' : '保存顺序' }}</button>
    </div>
    <div v-else-if="mode === 'manage'" class="jr-actions">
      <span aria-live="polite">已选 {{ selection.length }} / 50</span>
      <button v-if="selection.length" :disabled="busy" @click="selection = []">取消选择</button>
      <button class="primary" :disabled="busy" @click="changeMode('browse')">完成管理</button>
    </div>
    <div v-else class="jr-actions">
      <button v-if="scope == null && photos.length > 1" :disabled="busy" @click="changeMode('sort')">调整顺序</button>
      <button v-if="photos.length" :disabled="busy" @click="changeMode('manage')">管理照片</button>
      <input ref="files" type="file" accept="image/jpeg,image/png" multiple hidden @change="upload" />
      <button class="primary" :disabled="busy" @click="files.click()">{{ progress || '＋ 上传照片' }}</button>
    </div>
  </div>
  <small v-if="sorting">拖动照片或用箭头调整位置，保存后所有同伴都能看到新顺序。</small>
  <div v-else-if="mode === 'browse' || selection.length" class="jr-actions jr-album-target">
    <label v-if="visits.length">{{ mode === 'manage' ? '移动到' : '上传到' }}
      <select v-model="target" :disabled="busy" :aria-label="mode === 'manage' ? '移动到' : '上传到'">
        <option :value="null">旅行相册（未分类）</option>
        <option v-for="v in visits" :key="v.visitId" :value="v.visitId">{{ visitLabel(v) }}</option>
      </select>
    </label>
    <template v-if="mode === 'manage'">
      <button v-if="visits.length" :disabled="busy" @click="move">移动 {{ selection.length }} 张</button>
      <button class="danger" :disabled="busy" @click="remove">删除所选</button>
    </template>
    <small v-else>JPG / PNG，每张最多 10 MB<span v-if="scope != null"> · 切换到全部照片可调整顺序</span></small>
  </div>
  <small v-else>点击照片进行多选，可批量移动或删除共享照片。</small>
  <LoadState :query="query" empty="这里还没有照片。">
    <PhotoGrid v-model="selection" :photos="sorting ? draft : photos" :mode="mode" :visits="visits"
      :busy="busy" @reorder="reorder" />
  </LoadState>
</template>
