<script setup>
import { computed, nextTick, ref } from 'vue'
import { visitLabel } from './useJournal'

const props = defineProps({
  photos: Array, visits: Array, busy: Boolean, mode: { type: String, default: 'personal' }
})
const emit = defineEmits(['reorder'])
const selection = defineModel({ default: () => [] })
const urls = computed(() => props.photos.map(p => p.url))
const byId = computed(() => new Map(props.visits?.map(v => [v.visitId, v])))
const preview = ref(null)
const dragging = ref(null)
const over = ref(null)
const sortable = computed(() => props.mode === 'sort' && !props.busy)

function start(event, index) {
  if (!sortable.value) return event.preventDefault()
  dragging.value = index
  event.dataTransfer.effectAllowed = 'move'
  event.dataTransfer.setData('text/plain', String(index))
}
function hover(event, index) {
  if (dragging.value == null || !sortable.value) return
  event.preventDefault()
  event.dataTransfer.dropEffect = 'move'
  over.value = index
}
function clearDrag() {
  dragging.value = over.value = null
}
function drop(index) {
  if (dragging.value != null && sortable.value) emit('reorder', dragging.value, index)
  clearDrag()
}
async function step(event, index, offset) {
  const button = event.currentTarget
  const controls = button.parentElement
  emit('reorder', index, index + offset)
  await nextTick()
  // 移动后继续聚焦同一张照片，便于用键盘连续调整。
  const focus = button.disabled ? controls.querySelector('button:enabled') : button
  focus?.focus()
}
</script>

<template>
  <div class="jr-wall" :class="'jr-wall-' + mode">
    <article v-for="(photo, index) in photos" :key="photo.photoId" class="jr-photo"
      :class="{ chosen: selection.includes(photo.photoId), dragging: dragging === index, 'drop-target': over === index }"
      :draggable="sortable" @dragstart="start($event, index)" @dragover="hover($event, index)"
      @dragleave.self="over = null" @drop.prevent="drop(index)" @dragend="clearDrag">
      <el-image :src="photo.url" :alt="'旅行照片 ' + (index + 1)" fit="cover" loading="lazy" :draggable="false">
        <template #error>照片无法加载</template>
      </el-image>
      <label v-if="mode === 'manage'" class="jr-photo-pick">
        <input v-model="selection" type="checkbox" :value="photo.photoId" :aria-label="'选择第 ' + (index + 1) + ' 张照片'"
          :disabled="busy || (selection.length >= 50 && !selection.includes(photo.photoId))" />
        <span>{{ visitLabel(byId.get(photo.visitId)) }}</span>
      </label>
      <template v-else-if="mode === 'sort'">
        <span class="jr-photo-number">{{ index + 1 }}</span>
        <div class="jr-photo-steps">
          <button :disabled="busy || index === 0" :aria-label="'第 ' + (index + 1) + ' 张向前移动'"
            title="向前移动" @click="step($event, index, -1)">←</button>
          <button :disabled="busy || index === photos.length - 1" :aria-label="'第 ' + (index + 1) + ' 张向后移动'"
            title="向后移动" @click="step($event, index, 1)">→</button>
        </div>
      </template>
      <template v-else>
        <button class="jr-photo-open" :aria-label="'预览第 ' + (index + 1) + ' 张照片'" @click="preview = index"></button>
        <router-link v-if="mode === 'personal'" :to="'/trip-detail/' + photo.tripId">{{ photo.tripTitle }} ↗</router-link>
      </template>
    </article>
  </div>
  <el-image-viewer v-if="preview != null" :url-list="urls" :initial-index="preview" teleported @close="preview = null" />
</template>
