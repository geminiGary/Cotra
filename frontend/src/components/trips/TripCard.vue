<script setup>
import { computed } from 'vue'

const props = defineProps({ trip: { type: Object, required: true } })
const dateOnly = value => value ? String(value).slice(0, 10) : ''
const start = computed(() => dateOnly(props.trip.startTime))
const end = computed(() => dateOnly(props.trip.endTime))
</script>

<template>
  <article class="journey-card">
    <header class="journey-card__meta"><span>#{{ trip.tripId }}</span><span class="journey-card__role">{{ trip.myRole === 'owner' ? '创建者' : '同行者' }}</span></header>
    <h2>{{ trip.title }}</h2>
    <p class="journey-card__dates"><time :datetime="start">{{ start }}</time><template v-if="end && end !== start"> — <time :datetime="end">{{ end }}</time></template></p>
    <p v-if="trip.description?.trim()" class="journey-card__description">{{ trip.description }}</p>
    <footer>
      <p><span v-if="trip.creatorNickname?.trim()">{{ trip.creatorNickname }} · </span>{{ trip.memberCount }}人同行</p>
      <router-link :to="{ name: 'trip-detail', params: { tripId: String(trip.tripId) } }" :aria-label="`查看详情：${trip.title}`">查看详情</router-link>
    </footer>
  </article>
</template>

<style scoped>
.journey-card { display: flex; flex-direction: column; min-width: 0; padding: 28px 28px 24px; border: 2px solid #f7eedc; border-radius: 12px; background: #fbf9f4; }
.journey-card__meta { display: flex; align-items: center; justify-content: space-between; gap: 16px; color: #33416a; font-size: 16px; line-height: 24px; }
.journey-card__role { flex: none; padding: 4px 12px; border-radius: 6px; background: #f7eedc; color: #0043e0; font-weight: 700; }
.journey-card h2 { margin: 16px 0 0; overflow-wrap: anywhere; font-size: 32px; font-weight: 700; line-height: 48px; }
.journey-card__dates { margin: 16px 0 0; color: #33416a; font-size: 20px; line-height: 30px; }
.journey-card__description { display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2; overflow: hidden; overflow-wrap: anywhere; margin: 16px 0 0; color: #33416a; font-size: 18px; line-height: 28px; }
.journey-card footer { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px 20px; margin-top: auto; padding-top: 16px; }
.journey-card footer::before { content: ''; flex-basis: 100%; height: 1px; margin-bottom: 4px; background: #f7eedc; }
.journey-card footer p { min-width: 0; margin: 0; overflow-wrap: anywhere; color: #33416a; font-size: 17px; line-height: 26px; }
.journey-card footer a { flex: none; color: #0043e0; font-size: 20px; font-weight: 700; line-height: 30px; text-decoration: none; }
.journey-card footer a:hover { text-decoration: underline; }
.journey-card footer a:focus-visible { outline: 3px solid #0043e0; outline-offset: 4px; }
@media (max-width: 650px) {
  .journey-card { padding: 24px; }
  .journey-card h2 { font-size: 28px; line-height: 40px; }
  .journey-card__dates { font-size: 16px; line-height: 26px; }
  .journey-card__description { font-size: 18px; }
  .journey-card footer p { font-size: 14px; line-height: 24px; }
  .journey-card footer a { font-size: 16px; line-height: 26px; }
}
</style>
