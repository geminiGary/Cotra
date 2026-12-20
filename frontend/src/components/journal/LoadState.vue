<script setup>
defineProps({ query: { type: Object, required: true }, empty: String })
</script>

<template>
  <p v-if="query.loading.value" class="jr-hint" role="status">正在加载…</p>
  <div v-else-if="query.error.value" class="jr-warning" role="alert">
    {{ query.error.value }}
    <button type="button" @click="query.reload">重试</button>
  </div>
  <p v-else-if="empty && !query.data.value?.length" class="jr-hint">{{ empty }}</p>
  <slot v-else />
</template>
