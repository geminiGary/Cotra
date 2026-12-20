<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useAction, useQuery, visitLabel } from './useJournal'
import LoadState from './LoadState.vue'
import PhotoGrid from './PhotoGrid.vue'

const props = defineProps({ api: Object, visits: Array, initial: Number })
const emit = defineEmits(['uploading'])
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

watch(scope, key => {
  selection.value = []
  target.value = typeof key === 'number' ? key : null
})
function refresh(destination) {
  selection.value = []
  if (scope.value && destination !== undefined) scope.value = destination || 'trip'
  query.reload()
}
async function upload(event) {
  const batch = Array.from(event.target.files)
  event.target.value = ''
  if (!batch.length || busy.value) return
  emit('uploading', true)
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
  emit('uploading', false)
  progress.value = ''
  if (!ok) ElMessage.warning('已上传 ' + count + ' 张，剩余文件请从「' + batch[count].name + '」开始重试')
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
  <div class="jr-row">
    <select v-model="scope" :disabled="busy" aria-label="照片筛选">
      <option :value="null">全部照片</option>
      <option value="trip">未分类照片</option>
      <optgroup label="按到访">
        <option v-for="v in visits" :key="v.visitId" :value="v.visitId">{{ visitLabel(v) }}</option>
      </optgroup>
      <optgroup label="按地点">
        <option v-for="v in locations" :key="v.locationId" :value="'L' + v.locationId">{{ v.regionName }} · {{ v.locationName }}</option>
      </optgroup>
    </select>
    <small>所有同伴可管理照片 · JPG / PNG，每张最多 10 MB</small>
  </div>
  <div class="jr-actions jr-tools">
    <label>{{ selection.length ? '移动到' : '上传到' }}
      <select v-model="target" :disabled="busy">
        <option :value="null">旅行相册（未分类）</option>
        <option v-for="v in visits" :key="v.visitId" :value="v.visitId">{{ visitLabel(v) }}</option>
      </select>
    </label>
    <template v-if="selection.length">
      <button class="primary" :disabled="busy" @click="move">移动 {{ selection.length }} 张</button>
      <button class="danger" :disabled="busy" @click="remove">删除所选</button>
      <button :disabled="busy" @click="selection = []">取消选择</button>
    </template>
    <template v-else>
      <input ref="files" type="file" accept="image/jpeg,image/png" multiple hidden @change="upload" />
      <button class="primary" :disabled="busy" @click="files.click()">{{ progress || '＋ 上传照片' }}</button>
    </template>
  </div>
  <LoadState :query="query" empty="这里还没有照片。">
    <small>点开照片可预览，勾选后可移动或删除，每次最多 50 张。</small>
    <PhotoGrid v-model="selection" :photos="query.data.value" :visits="visits" :busy="busy" selectable />
  </LoadState>
</template>
