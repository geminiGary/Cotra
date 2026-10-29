<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)

async function refreshSession() {
  if (loading.value) return
  loading.value = true
  try {
    const user = await userStore.fetchCurrentUser()
    if (user) {
      ElMessage.success('登录状态已更新')
    } else {
      ElMessage.warning('登录已过期，请重新登录')
      await router.replace('/login')
    }
  } catch {
    // 请求层统一显示错误，失败时不提示刷新成功。
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <el-card shadow="never" style="max-width: 560px">
    <template #header>我的账号</template>
    <el-alert title="已成功登录" type="success" :closable="false" show-icon />
    <el-descriptions :column="1" border style="margin: 20px 0">
      <el-descriptions-item label="用户 ID">{{ userStore.userId }}</el-descriptions-item>
      <el-descriptions-item label="昵称">{{ userStore.displayName }}</el-descriptions-item>
      <el-descriptions-item label="注册时间">{{ userStore.user?.createdAt }}</el-descriptions-item>
      <el-descriptions-item label="状态">已登录</el-descriptions-item>
    </el-descriptions>
    <el-button :loading="loading" @click="refreshSession">刷新登录状态</el-button>
  </el-card>
</template>
