<!-- src/views/TripDetailView.vue -->
<script setup>
import { onMounted, ref } from 'vue'
import { getTrip } from '@/api/trip'
const props = defineProps({ id: { type: [String, Number], required: true } })
const trip = ref(null)
onMounted(async () => { trip.value = await getTrip(props.id) })
</script>

<template>
  <el-card shadow="never" v-if="trip">
    <h3>{{ trip.title }}</h3>
    <p class="muted">到访时间：{{ trip.visitTime }}　地区：{{ trip.regionName }}</p>
    <p>{{ trip.remark }}</p>
  </el-card>
</template>
