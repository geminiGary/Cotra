<template>
  <router-view v-slot="{ Component }">
    <component :is="Component" v-if="Component" />
    <div v-else class="page-loading" role="status">正在加载页面，请稍候…</div>
  </router-view>
</template>

<style scoped>
.page-loading { min-height: 100vh; display: grid; place-items: center; color: #606266; background: #f5f7fa; }
</style>
