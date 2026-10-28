<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()
const loggingOut = ref(false)

async function onLogout() {
  if (loggingOut.value) return
  loggingOut.value = true
  try {
    const confirmed = await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
      .then(() => true).catch(() => false)
    if (!confirmed) return
    await userStore.logout()
    await router.replace('/login')
  } catch {
    // 请求失败时由请求层提示，保留当前状态以便重试。
  } finally {
    loggingOut.value = false
  }
}
</script>

<template>
  <el-container class="layout">
    <el-header class="header">
      <span class="brand">CoTra</span>
      <div class="account">
        <span>{{ userStore.displayName }}</span>
        <el-button :loading="loggingOut" @click="onLogout">退出登录</el-button>
      </div>
    </el-header>
    <el-main class="main"><router-view /></el-main>
  </el-container>
</template>

<style scoped>
.layout { min-height: 100vh; }
.header { display: flex; align-items: center; justify-content: space-between; background: #fff; border-bottom: 1px solid #ebeef5; }
.brand { font-size: 20px; font-weight: 600; }
.account { display: flex; align-items: center; gap: 16px; }
.main { background: #f5f7fa; }
.main :deep(.el-card) { margin: 24px auto; }
</style>
