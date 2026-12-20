<script setup>
import { computed } from 'vue'

const props = defineProps({ regions: Array })
const emit = defineEmits(['select'])
// 方格只表达相对方位。地区编号来自服务端，不能依赖建库时的插入顺序。
const rows = [
  '· · · · · · · 黑龙江',
  '· · · · · · · 吉林',
  '新疆 · · 内蒙古 · 北京 天津 辽宁',
  '· 青海 甘肃 宁夏 山西 河北 山东 ·',
  '西藏 · 四川 陕西 河南 安徽 江苏 上海',
  '· · 重庆 湖北 湖南 江西 浙江 ·',
  '· 云南 贵州 广西 广东 福建 · 台湾',
  '· · · 海南 澳门 香港 · ·'
]
const tiles = computed(() => rows.join(' ').split(' ').map(label => ({
  label, entry: props.regions.find(r => r.regionName.startsWith(label))
})))
</script>

<template>
  <div class="footprints">
    <div>
      <div class="tiles" aria-label="省级足迹示意图">
        <template v-for="({ label, entry }, i) in tiles" :key="i">
          <span v-if="label === '·'" />
          <button v-else :disabled="!entry" :title="entry ? entry.regionName + ' · ' + entry.visitCount + ' 次到访' : '尚未到访'"
            @click="emit('select', entry)">{{ label }}</button>
        </template>
      </div>
      <small>省级足迹示意图 · 蓝色表示已到访，点击查看记录</small>
    </div>
    <div class="places">
      <p v-if="!regions.length" class="jr-hint">在旅行详情中添加到访，即可点亮足迹。</p>
      <article v-for="r in regions" :key="r.regionId">
        <button class="province" @click="emit('select', r)">{{ r.regionName }} ↗</button>
        <small>{{ r.tripCount }} 趟旅行 · {{ r.locationCount }} 个地点 · {{ r.visitCount }} 次到访 · {{ r.photoCount }} 张照片</small>
        <div class="jr-actions">
          <button v-for="city in r.cities.filter(c => c.regionId !== r.regionId)" :key="city.regionId"
            :title="city.tripCount + ' 趟旅行 · ' + city.locationCount + ' 个地点 · ' + city.photoCount + ' 张照片'"
            @click="emit('select', r, city)">{{ city.regionName }} · {{ city.visitCount }} 次</button>
        </div>
      </article>
    </div>
  </div>
</template>

<style scoped>
.footprints { display:grid; grid-template-columns:1.25fr 1fr; align-items:center; gap:6%; margin-block:24px; }
.tiles { display:grid; grid-template-columns: repeat(8,minmax(0,1fr)); gap:4px; margin-bottom:16px; }
.tiles button { padding:0; min-height:0; aspect-ratio:1.4; font-size:clamp(11px,1.2vw,16px); background:#0043e0; color:white; border:0; }
.tiles button:disabled { color:#646b7b; background:#ece9df; opacity:1; }
.tiles button:enabled:hover { color:#0e1a42; background:#ffbd0a; }
.tiles button { white-space:nowrap; }
.places { max-height:450px; overflow:auto; }
.places article { display:grid; justify-items:start; gap:10px; padding:16px 0; border-bottom:1px dashed #d4d1c7; }
.places .province { padding:0; border:0; font-size:21px; }
@media(max-width:360px) {
  .tiles { margin-inline:-8px; }
}
@media(max-width:850px) {
  .footprints { grid-template-columns:1fr; gap:12px; }
  .tiles { gap:2px; }
  .tiles button { min-height:32px; font-size:clamp(10px,2.8vw,16px); aspect-ratio:auto; }
}
</style>
