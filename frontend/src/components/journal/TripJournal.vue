<script setup>
import { ref } from 'vue'
import { tripJournal } from '@/api/journal'
import { area, time, useAction, useQuery, visitLabel } from './useJournal'
import RegionPicker from './RegionPicker.vue'
import LoadState from './LoadState.vue'
import TripPhotos from './TripPhotos.vue'
import TripNotes from './TripNotes.vue'
import TripExpenses from './TripExpenses.vue'
import './journal.css'

const props = defineProps({ trip: Object, members: Array })
const api = tripJournal(props.trip.tripId)
const query = useQuery(api.visits, [])
const visits = query.data
const { busy, run, confirmDelete } = useAction()
const tab = ref('visits')
const albumLocked = ref(false)
const filter = ref(null)
const draft = ref(null)
const start = props.trip.startTime.slice(0, 10)
const end = props.trip.endTime?.slice(0, 10) || start
const tabs = { visits: '到访记录', photos: '旅行相册', notes: '同行游记', expenses: '费用分摊' }

function show(key, visitId = null) {
  tab.value = key
  filter.value = visitId
}
function edit(visit) {
  draft.value = {
    id: visit?.visitId,
    province: visit?.parentRegionId ?? visit?.regionId ?? null,
    city: visit?.parentRegionId ? visit.regionId : null,
    locationName: visit?.locationName || '',
    visitedAt: visit?.visitedAt || start + 'T09:00'
  }
}
async function save() {
  const { id, province, city, locationName, visitedAt } = draft.value
  if (!province || !locationName.trim()) return
  if (await run(() => api.saveVisit(id, {
    regionId: city || province, locationName: locationName.trim(),
    visitedAt: visitedAt.length === 16 ? visitedAt + ':00' : visitedAt
  }), '到访已保存')) {
    draft.value = null
    query.reload()
  }
}
async function remove(visit) {
  const removed = await run(async () => {
    try {
      await api.deleteVisit(visit.visitId)
    } catch (error) {
      const { status, data } = error.response || {}
      if (status !== 409 || data?.code !== 'VISIT_HAS_DEPARTED_NOTES' || !data.message) throw error
      if (await confirmDelete(data.message, '移回旅行并删除到访')) {
        await api.deleteVisit(visit.visitId, { detachDepartedNotes: true })
      }
    }
  }, '到访已删除', '删除「' + visitLabel(visit) + '」这次到访？如有关联图文，请先移动照片并由作者调整游记归属。')
  if (removed) query.reload()
}
</script>

<template>
  <section class="journal" aria-label="旅行记录">
    <nav class="jr-tabs" aria-label="旅行内容">
      <button v-for="(label, key) in tabs" :key="key" :aria-pressed="tab === key" :disabled="albumLocked" @click="show(key)">{{ label }}</button>
    </nav>
    <TripExpenses v-if="tab === 'expenses'" :api="api" :trip="trip" :members="members" />
    <LoadState v-else :query="query">
      <template v-if="tab === 'visits'">
        <div class="jr-row">
          <h2>足迹时间轴 <small>{{ visits.length }} 次到访</small></h2>
          <button class="primary" @click="edit()">＋ 添加到访</button>
        </div>
        <p v-if="!visits.length" class="jr-hint">还没有到访记录。添加去过的地点，就能把照片和游记归到那次到访。</p>
        <article v-for="v in visits" :key="v.visitId" class="jr-item jr-stop">
          <div>
            <small><time :datetime="v.visitedAt">{{ time(v.visitedAt) }}</time>　<span>{{ area(v) }}</span></small>
            <h3>{{ v.locationName }}</h3>
          </div>
          <div class="jr-actions">
            <button @click="show('photos', v.visitId)">照片</button>
            <button @click="show('notes', v.visitId)">游记</button>
            <button @click="edit(v)">编辑</button>
            <button class="danger" :disabled="busy" @click="remove(v)">删除</button>
          </div>
        </article>
      </template>
      <TripPhotos v-else-if="tab === 'photos'" :api="api" :visits="visits" :initial="filter" @locked="albumLocked = $event" />
      <TripNotes v-else :api="api" :visits="visits" :members="members" :initial="filter" />
    </LoadState>
    <el-dialog :model-value="!!draft" :title="draft?.id ? '编辑到访' : '添加到访'" :before-close="() => { if (!busy) draft = null }" :close-on-click-modal="false">
      <form v-if="draft" class="jr-form" @submit.prevent="save">
        <RegionPicker v-model:province="draft.province" v-model:city="draft.city" required />
        <label>地点名称<input v-model="draft.locationName" required maxlength="100" placeholder="例如，西湖断桥" /></label>
        <label>到访时间<input v-model="draft.visitedAt" type="datetime-local" step="1" required :min="start + 'T00:00:00'" :max="end + 'T23:59:59'" /></label>
        <small>旅行日期　{{ start }} 至 {{ end }}</small>
        <button class="primary" :disabled="busy || !draft.province || !draft.locationName.trim()">保存到访</button>
      </form>
    </el-dialog>
  </section>
</template>
