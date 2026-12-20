<script setup>
import { computed } from 'vue'
import { time, visitLabel } from './useJournal'
const props = defineProps({ photos: Array, visits: Array, selectable: Boolean, busy: Boolean })
const urls = computed(() => props.photos.map(p => p.url))
const byId = computed(() => new Map(props.visits?.map(v => [v.visitId, v])))
const selection = defineModel({ default: () => [] })
</script>

<template>
  <div class="jr-grid">
    <article v-for="(photo, index) in photos" :key="photo.photoId" class="jr-photo" :class="{ chosen: selection.includes(photo.photoId) }">
      <el-image :src="photo.url" :alt="photo.caption || '旅行照片'" fit="cover" loading="lazy"
        :preview-src-list="urls" :initial-index="index" preview-teleported>
        <template #error>照片无法加载</template>
      </el-image>
      <label v-if="selectable">
        <input v-model="selection" type="checkbox" :value="photo.photoId"
          :disabled="busy || (selection.length >= 50 && !selection.includes(photo.photoId))" />
        {{ visitLabel(byId.get(photo.visitId)) }}
      </label>
      <template v-else>
        <router-link :to="'/trip-detail/' + photo.tripId">{{ photo.tripTitle }}</router-link>
        <small>{{ visitLabel(photo.visitId ? photo : null) }}</small>
        <span v-if="photo.caption">{{ photo.caption }}</span>
      </template>
      <small>{{ photo.shotTime ? '拍摄' : '上传' }} · {{ time(photo.shotTime || photo.uploadedAt) }}</small>
    </article>
  </div>
</template>
