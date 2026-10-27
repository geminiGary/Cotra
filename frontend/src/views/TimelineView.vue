<!-- src/views/TimelineView.vue -->
<script setup>
import { onMounted, ref, computed } from 'vue'
import { pageTrips } from '@/api/trip'
import { fmtTime } from '@/utils/format'

const list = ref([])
onMounted(async () => {
  const data = await pageTrips({ page: 1, size: 100 })
  list.value = (data?.records || []).sort((a, b) => new Date(b.visitTime) - new Date(a.visitTime))
})
const groups = computed(() => {
  const m = new Map()
  for (const t of list.value) {
    const key = fmtTime(t.visitTime).slice(0, 7)
    if (!m.has(key)) m.set(key, [])
    m.get(key).push(t)
  }
  return [...m.entries()]
})
</script>

<template>
  <el-card shadow="never">
    <template v-for="[month, items] in groups" :key="month">
      <h4>{{ month }}</h4>
      <div v-for="t in items" :key="t.id" class="row">
        <span class="d">{{ fmtTime(t.visitTime) }}</span>
        <router-link :to="`/trips/${t.id}`">{{ t.title }}</router-link>
        <span class="muted">{{ t.regionName }}</span>
      </div>
    </template>
    <el-empty v-if="!groups.length" description="还没有旅行记录" />
  </el-card>
</template>

<style scoped>
.row { display: flex; gap: 14px; padding: 8px 0; border-bottom: 1px dashed #ebeef5; align-items: center; }
.d { width: 110px; color: #606266; }
</style>
