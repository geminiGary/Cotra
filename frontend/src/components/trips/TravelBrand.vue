<script setup>
import mark from '@/assets/trips/figma/travel-brand-mark.svg'
defineProps({ scale: { type: Number, default: null } })
</script>

<template>
  <span class="travel-brand" :style="scale ? { '--brand-scale': scale } : undefined" role="img" aria-label="Cotra">
    <span class="travel-brand__base" aria-hidden="true">
      <img :src="mark" width="57.6" height="61.8667" alt="" />
      <span>Cotra</span>
    </span>
  </span>
</template>

<style scoped>
.travel-brand { --brand-scale: 1; display: block; flex: none; width: calc(220.8px * var(--brand-scale)); height: calc(64px * var(--brand-scale)); }
.travel-brand__base { display: flex; align-items: center; gap: 16px; width: 220.8px; height: 64px; transform: scale(var(--brand-scale)); transform-origin: top left; }
.travel-brand__base img { display: block; flex: none; max-width: none; }
.travel-brand__base span { color: #050505; font-family: 'Poppins', sans-serif; font-size: 51.2px; font-weight: 800; line-height: 64px; letter-spacing: -1.6px; }
</style>
