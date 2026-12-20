<script setup>
import { computed, reactive, ref } from 'vue'
import { listMyTrips } from '@/api/trip'
import { footprints, statistics, memories, myNote } from '@/api/journal'
import { area, time, useQuery, visitLabel } from './useJournal'
import FootprintMap from './FootprintMap.vue'
import RegionPicker from './RegionPicker.vue'
import LoadState from './LoadState.vue'
import PhotoGrid from './PhotoGrid.vue'
import './journal.css'

const stats = useQuery(statistics)
const map = useQuery(footprints, [])
const trips = useQuery(signal => listMyTrips({}, signal), [])
const labels = { tripCount: '旅行', provinceCount: '省级地区', cityCount: '城市', locationCount: '地点', visitCount: '到访', photoCount: '照片' }
const tabs = { map: '足迹地图', visits: '到访时间轴', photos: '共享相册', notes: '我的游记' }
const tab = ref('map')
const noteId = ref(null)
const detail = useQuery(signal => noteId.value ? myNote(noteId.value, signal) : null)
const defaults = () => ({ province: null, city: null, startDate: '', endDate: '', tripId: null, tripOnly: false, locationId: null, visitId: null })
const filters = reactive(defaults())
const media = computed(() => ['photos', 'notes'].includes(tab.value))
const visits = useQuery(signal => media.value && !filters.tripOnly ? memories('visits', {}, signal) : [], [])
const choices = computed(() => visits.data.value.filter(v => !filters.tripId || filters.tripId === v.tripId))
const locations = computed(() => [...new Map(choices.value.map(v => [v.locationId, v])).values()])
const invalid = computed(() => filters.endDate && filters.startDate > filters.endDate)
const results = useQuery(signal => {
  if (tab.value === 'map' || (invalid.value && !filters.tripOnly)) return []
  const { tripOnly, tripId, province, city, startDate, endDate, visitId, locationId } = filters
  const params = {}
  if (media.value && tripId) params.tripId = tripId
  if (media.value && tripOnly) {
    params[tab.value === 'photos' ? 'unclassified' : 'tripOnly'] = true
  } else {
    if (province) params.regionId = city || province
    if (startDate) params.startDate = startDate
    if (endDate) params.endDate = endDate
    if (media.value && locationId) params.locationId = locationId
    if (media.value && visitId) params.visitId = visitId
  }
  return memories(tab.value, params, signal)
}, [])

function showTab(key) {
  tab.value = key
  if (!media.value) {
    Object.assign(filters, { tripOnly: false, visitId: null, locationId: null, tripId: null })
  }
}
function pickRegion(province, city) {
  Object.assign(filters, defaults(), { province: province.regionId, city: city?.regionId || null })
  tab.value = 'visits'
}
function openMedia(key, v) {
  Object.assign(filters, defaults(), { tripId: v.tripId, visitId: v.visitId })
  tab.value = key
}
</script>

<template>
  <section class="journal" aria-label="个人旅行回顾">
    <LoadState :query="stats">
      <div class="jr-stats">
        <div v-for="(label, key) in labels" :key="key"><strong>{{ stats.data.value[key] }}</strong>{{ label }}</div>
      </div>
    </LoadState>
    <nav class="jr-tabs" aria-label="足迹内容">
      <button v-for="(label, key) in tabs" :key="key" :aria-pressed="tab === key" @click="showTab(key)">{{ label }}</button>
    </nav>
    <LoadState v-if="tab === 'map'" :query="map">
      <FootprintMap :regions="map.data.value" @select="pickRegion" />
    </LoadState>
    <template v-else>
      <div class="jr-actions jr-tools">
        <template v-if="media">
          <LoadState :query="trips">
            <label>旅行
              <select v-model="filters.tripId" @change="filters.visitId = filters.locationId = null">
                <option :value="null">全部旅行</option>
                <option v-for="t in trips.data.value" :key="t.tripId" :value="t.tripId">{{ t.title }} · #{{ t.tripId }}</option>
              </select>
            </label>
          </LoadState>
          <label><input v-model="filters.tripOnly" type="checkbox" />{{ tab === 'photos' ? '只看未分类' : '只看整趟游记' }}</label>
        </template>
        <template v-if="!filters.tripOnly">
          <RegionPicker v-model:province="filters.province" v-model:city="filters.city" />
          <label>到访起日<input v-model="filters.startDate" type="date" min="1000-01-01" max="9999-12-31" /></label>
          <label>到访止日<input v-model="filters.endDate" type="date" min="1000-01-01" max="9999-12-31" /></label>
          <LoadState v-if="media" :query="visits">
            <label>地点
              <select v-model="filters.locationId" @change="filters.visitId = null">
                <option :value="null">所有地点</option>
                <option v-for="v in locations" :key="v.locationId" :value="v.locationId">{{ area(v) }} · {{ v.locationName }}</option>
              </select>
            </label>
            <label>到访
              <select v-model="filters.visitId">
                <option :value="null">全部到访</option>
                <option v-for="v in choices.filter(item => !filters.locationId || filters.locationId === item.locationId)"
                  :key="v.visitId" :value="v.visitId">{{ visitLabel(v) }} · {{ v.tripTitle }}</option>
              </select>
            </label>
          </LoadState>
        </template>
        <button @click="Object.assign(filters, defaults())">重置筛选</button>
      </div>
      <p v-if="invalid && !filters.tripOnly" class="jr-warning" role="alert">到访起日不能晚于止日。</p>
      <LoadState v-else :query="results" empty="没有符合条件的记录。">
        <PhotoGrid v-if="tab === 'photos'" :photos="results.data.value" />
        <article v-else-if="tab === 'visits'" v-for="v in results.data.value" :key="v.visitId" class="jr-item jr-stop">
          <div>
            <small><time :datetime="v.visitedAt">{{ time(v.visitedAt) }}</time>　<span>{{ area(v) }}</span></small>
            <h3>{{ v.locationName }}</h3>
            <router-link :to="'/trip-detail/' + v.tripId">{{ v.tripTitle }} ↗</router-link>
          </div>
          <div class="jr-actions">
            <button @click="openMedia('photos', v)">照片</button>
            <button @click="openMedia('notes', v)">我的游记</button>
          </div>
        </article>
        <article v-else v-for="n in results.data.value" :key="n.noteId" class="jr-item">
          <small>{{ n.tripTitle }} · {{ visitLabel(n.visitId ? n : null) }}　发表于 {{ time(n.createdAt) }}</small>
          <h3>{{ n.title }}</h3>
          <p class="jr-text">{{ n.contentPreview }}</p>
          <button @click="noteId = n.noteId">阅读全文</button>
        </article>
      </LoadState>
    </template>
    <el-dialog :model-value="!!noteId" :title="detail.data.value?.title || '我的游记'" @close="noteId = null">
      <LoadState :query="detail">
        <template v-if="detail.data.value">
          <p class="jr-text">{{ detail.data.value.content }}</p>
          <router-link :to="'/trip-detail/' + detail.data.value.tripId">前往旅行详情 ↗</router-link>
        </template>
      </LoadState>
    </el-dialog>
  </section>
</template>
