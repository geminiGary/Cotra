<script setup>
import { computed, ref, shallowRef } from 'vue'
import { memories } from '@/api/journal'
import { time, useQuery } from './useJournal'
// 阿里云 DataV 省界，Albers 投影后以半个 SVG 单位保存路径。
// https://geo.datav.aliyun.com/areas_v3/bound/100000_full.json
import china from '@/assets/profile/china-provinces.json'

const props = defineProps({ regions: { type: Array, required: true } })
const emit = defineEmits(['select'])
const scale = [
  { max: 0, label: '未到访', color: '#e1e7ed' },
  { max: 1, label: '1 趟', color: '#a6ccff' },
  { max: 2, label: '2 趟', color: '#609ffa' },
  { max: 4, label: '3–4 趟', color: '#2666df' },
  { max: Infinity, label: '≥5 趟', color: '#0036a6' }
]
const shade = count => scale.find(level => count <= level.max).color
const places = computed(() => props.regions.map(r => ({
  ...r, cities: r.cities.filter(c => c.regionId !== r.regionId)
})).sort((a, b) => b.tripCount - a.tripCount || b.visitCount - a.visitCount))
// 省级名称对应地区表的全称，数据库的自增编号与行政区划代码无关。
const provinces = computed(() => china.regions.map(shape => {
  const entry = props.regions.find(r => r.regionName === shape.name)
  return { ...shape, entry, color: shade(entry?.tripCount ?? 0) }
}))
const labels = computed(() => provinces.value.filter(p => !p.anchor))
const insetProvinces = computed(() => provinces.value.filter(p =>
  ['海南', '广东', '广西', '福建', '台湾', '香港', '澳门'].includes(p.label)))
const active = shallowRef(null)
const tapped = ref(false)
const previewStyle = shallowRef({})

// 时间轴已按到访时间倒序排列。一次取回，移动鼠标时不重复请求。
const visits = useQuery(signal => props.regions.length ? memories('visits', {}, signal) : [], [])
const previews = computed(() => {
  const byProvince = new Map()
  for (const visit of visits.data.value) {
    const id = visit.parentRegionId ?? visit.regionId
    if (!byProvince.has(id)) byProvince.set(id, [])
    const recent = byProvince.get(id)
    if (recent.length < 3) recent.push(visit)
  }
  return byProvince
})
const recent = computed(() => previews.value.get(active.value?.entry?.regionId) ?? [])

function hover(province, event) {
  if (event.pointerType === 'touch') return
  tapped.value = false
  active.value = province
  if (!province) return

  // 按实际省界和引线的范围放置预览，给当前地区留出空间。
  const bounds = event.currentTarget.getBoundingClientRect()
  const map = event.currentTarget.ownerSVGElement.getBoundingClientRect()
  const left = bounds.left - map.left
  const right = map.right - bounds.right
  const showRight = right > left
  const gap = showRight ? right : left
  previewStyle.value = {
    [showRight ? 'left' : 'right']: `min(calc(100% - ${gap}px + 10px), 100% - var(--card-width))`,
    top: `clamp(145px, ${bounds.top - map.top + bounds.height / 2}px, 100% - 145px)`
  }
}

function leaveMap(event) {
  if (!event.currentTarget.contains(event.relatedTarget)) active.value = null
}

function selectProvince(province, event) {
  if (event.pointerType === 'touch' || window.matchMedia('(hover: none)').matches) {
    tapped.value = true
    active.value = province
  } else if (province.entry) {
    emit('select', province.entry)
  }
}
</script>

<template>
  <div class="footprints" @keydown.esc="active = null">
    <div class="atlas">
      <div class="legend" aria-label="旅行趟数图例">
        <span v-for="level in scale" :key="level.label">
          <i :style="{ background: level.color }" />{{ level.label }}
        </span>
      </div>
      <div class="map" @focusout="leaveMap">
        <svg viewBox="0 0 1060 854" role="group" aria-label="中国省级旅行足迹">
          <g v-for="p in provinces" :key="p.name" :data-region="p.name"
            :class="{ visited: p.entry, selected: active === p }"
            :role="p.entry ? 'button' : 'img'" :tabindex="p.entry ? 0 : null"
            :aria-label="p.name + (p.entry ? '，' + p.entry.tripCount + ' 趟旅行，查看到访记录' : '，尚未到访')"
            @pointerenter="hover(p, $event)" @pointerleave="hover(null, $event)"
            @focus="hover(p, $event)"
            @click="selectProvince(p, $event)"
            @keydown.enter.prevent="emit('select', p.entry)" @keydown.space.prevent="emit('select', p.entry)">
            <path class="land" :d="p.d" transform="scale(.5)" :fill="p.color" />
            <template v-if="p.anchor">
              <line :x1="p.anchor[0]" :y1="p.anchor[1]" :x2="p.x" :y2="p.y" />
              <circle :cx="p.anchor[0]" :cy="p.anchor[1]" r="6" :fill="p.color" />
              <text class="outside" :x="p.x" :y="p.y">{{ p.label }}</text>
            </template>
          </g>
          <path v-if="active" class="outline" :d="active.d" transform="scale(.5)" />
          <path class="boundary" :d="china.maritimeBoundary" transform="scale(.5)" />
          <g class="labels" aria-hidden="true">
            <text v-for="p in labels" :key="p.name" :x="p.x" :y="p.y" :stroke="p.color"
              :class="{ visited: p.entry, selected: active === p, light: p.entry?.tripCount >= 3 }">
              {{ p.label }}
            </text>
          </g>
          <g aria-hidden="true" class="inset">
            <rect x="920" y="652" width="134" height="192" rx="4" />
            <svg x="921" y="653" width="132" height="164" viewBox="550 644 410 510">
              <g transform="scale(.5)">
                <path v-for="p in insetProvinces" :key="p.name" class="land" :d="p.d" :fill="p.color" />
                <path class="islands" :d="china.islands" />
                <path class="boundary" :d="china.maritimeBoundary + china.southernBoundary" />
              </g>
            </svg>
            <text x="987" y="827">南海诸岛</text>
          </g>
        </svg>
        <div v-if="active" class="preview" :class="{ tapped }" :style="previewStyle" role="status">
          <header>
            <strong>{{ active.label }}</strong>
            <span v-if="active.entry">{{ active.entry.tripCount }} 趟旅行 · {{ active.entry.visitCount }} 次到访</span>
            <span v-else>尚未到访</span>
          </header>
          <template v-if="active.entry">
            <small v-if="visits.loading.value">正在加载到访记录…</small>
            <small v-else-if="visits.error.value">到访记录加载失败</small>
            <small v-else-if="!recent.length">暂无到访明细</small>
            <div v-for="v in recent" :key="v.visitId" class="record">
              <b>{{ v.locationName }}</b>
              <time :datetime="v.visitedAt">{{ time(v.visitedAt) }}</time>
              <small>{{ v.parentRegionId ? v.regionName + ' · ' : '' }}{{ v.tripTitle }}</small>
            </div>
            <button v-if="tapped" type="button" @click="emit('select', active.entry)">查看全部到访 ↗</button>
          </template>
        </div>
      </div>
      <div v-if="visits.error.value" class="jr-warning" role="alert">
        到访明细加载失败，仍可查看时间轴。<button type="button" @click="visits.reload">重试</button>
      </div>
      <small v-else-if="regions.length" class="hint">
        <span class="mouse-hint">悬停查看最近到访，点击已到访地区查看完整时间轴</span>
        <span class="touch-hint">轻点地图上的地区，查看最近到访</span>
      </small>
    </div>
    <div class="places">
      <h3>到访地区</h3>
      <p v-if="!regions.length" class="jr-hint">在旅行详情中添加到访，即可点亮足迹。</p>
      <div v-else class="place-list">
        <article v-for="r in places" :key="r.regionId">
          <button type="button" class="province" @click="emit('select', r)">
            <i :style="{ background: shade(r.tripCount) }" />{{ r.regionName }} ↗
            <span>{{ r.tripCount }} 趟旅行</span>
          </button>
          <small>{{ r.locationCount }} 个地点 · {{ r.visitCount }} 次到访 · {{ r.photoCount }} 张照片</small>
          <div v-if="r.cities.length" class="jr-actions">
            <button v-for="city in r.cities" :key="city.regionId"
              :title="city.tripCount + ' 趟旅行 · ' + city.locationCount + ' 个地点 · ' + city.photoCount + ' 张照片'"
              @click="emit('select', r, city)">{{ city.regionName }} · {{ city.visitCount }} 次</button>
          </div>
        </article>
      </div>
    </div>
  </div>
</template>

<style scoped>
.footprints { display:grid; grid-template-columns:minmax(0,1.8fr) minmax(290px,1fr); gap:3%; margin-block:24px; }
.legend { display:flex; flex-wrap:wrap; align-items:center; gap:6px 20px; color:#475676; font-size:14px; }
.legend span { display:flex; align-items:center; gap:6px; }
.legend i, .province i { width:16px; height:12px; border-radius:3px; flex:none; }
.map { position:relative; }
.map > svg { display:block; width:100%; overflow:hidden; user-select:none; -webkit-tap-highlight-color:transparent; }
.land { stroke:#fffdf7; stroke-width:3; stroke-linejoin:round; fill-rule:evenodd; }
.boundary { fill:#637691; stroke:#637691; stroke-width:1.2; }
.outline { fill:none; stroke:#ffb400; stroke-width:6; stroke-linejoin:round; pointer-events:none; }
.map text { text-anchor:middle; dominant-baseline:central; font:600 21px "Microsoft YaHei",sans-serif; fill:#526580; paint-order:stroke; }
.map .visited { cursor:pointer; }
.labels { pointer-events:none; stroke-width:4; }
.labels .visited { fill:var(--ink); }
.labels .selected, .map .visited .outside { fill:var(--blue); }
.labels .light { fill:white; }
.map g:focus { outline:none; }
.map g:focus-visible .land { stroke:var(--ink); stroke-width:6; stroke-dasharray:12 6; }
.map g:focus-visible circle { stroke:var(--ink); stroke-width:4; }
.map line, .map circle { stroke:#637691; stroke-width:1.6; }
.map .visited circle { stroke:var(--blue); }
.map .selected circle { stroke:#ffb400; stroke-width:4; }
.map .outside { stroke:#fffdf7; stroke-width:7; }
.inset { pointer-events:none; }
.inset rect { stroke:#9cacbf; stroke-width:1.5; fill:#fffdf7; }
.inset .land { stroke-width:4; }
.inset .boundary { stroke-width:5; }
.inset .islands { fill:#637691; stroke:#637691; stroke-linejoin:round; stroke-width:5; }
.hint { text-align:center; margin-top:12px; }
.preview {
  --card-width:min(268px, 46%);
  position:absolute; transform:translateY(-50%); width:var(--card-width); padding:14px 16px;
  background:#fffefb; border:1px solid #d7ddef; border-radius:10px;
  box-shadow:0 6px 24px #12274c26; pointer-events:none;
}
.preview header { display:flex; justify-content:space-between; align-items:center; color:var(--blue); font-size:14px; }
.preview strong { font-size:19px; color:var(--ink); }
.record {
  display:grid; grid-template-columns:minmax(0,1fr) auto; gap:1px 6px; align-items:center;
  border-top:1px dashed #d9d9d5; margin-top:8px; padding-top:8px; font-size:15px;
}
.record time { font-size:12px; color:#526580; }
.record small { grid-column:1/-1; font-size:13px; }
.record b, .record small { overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }
.touch-hint { display:none; }
.preview.tapped { position:static; transform:none; width:100%; margin-top:12px; pointer-events:auto; }
.preview button { display:block; margin:8px auto 0; padding:0; border:none; }
.places { padding-left:8%; border-left:1px dashed #c4bcac; }
.places h3 { margin:0 0 12px; font-size:22px; }
.place-list { overflow:auto; max-height:clamp(400px,44vw,585px); padding-right:10px; scrollbar-width:thin; }
.places article { padding:14px 0 18px; border-top:1px dashed #d4d1c7; }
.places .province {
  display:flex; align-items:center; gap:9px; width:100%; min-height:36px; padding:0;
  font-size:19px; border:0; background:transparent; text-align:left;
}
.province span { margin-left:auto; font-weight:500; font-size:15px; color:var(--ink); white-space:nowrap; }
.places .jr-actions { margin-top:10px; gap:8px; }
.places .jr-actions button { font-size:14px; min-height:34px; padding:5px 10px; }
@media (max-width: 950px) {
  .footprints { grid-template-columns:1fr; gap:26px; }
  .places { padding:0; border:none; }
}
@media (hover:none) {
  .mouse-hint { display:none; }
  .touch-hint { display:inline; }
  .places .jr-actions button { min-height:42px; }
}
@media (max-width: 700px) {
  .preview { position:static; transform:none; width:100%; margin-top:12px; }
}
@media (max-width: 600px) {
  .legend { font-size:12px; gap:4px; justify-content:space-between; }
  .legend span { gap:3px; }
  .legend i { width:10px; height:10px; }
  .map { margin-top:10px; }
  .map text { font-size:30px; }
  .labels text:not(.visited,.selected), .map [data-region]:not(.visited,.selected) :is(.outside,line,circle) { display:none; }
  .map .inset text { font-size:23px; }
  .places .province { font-size:17px; }
}
</style>
