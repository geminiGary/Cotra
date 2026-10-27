<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const active = computed(() => {
  if (route.path.startsWith('/trips')) return '/trips'
  return route.path
})

async function onCommand(cmd) {
  if (cmd === 'profile') return router.push('/profile')
  if (cmd === 'logout') {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    userStore.logout()
    router.replace('/login')
  }
}
</script>

<template>
  <el-container class="layout">
    <el-aside width="210px" class="aside">
      <div class="logo">✈ CoTra</div>
      <el-menu :default-active="active" router class="menu">
        <el-menu-item index="/trips"><el-icon><Suitcase /></el-icon>我的旅行</el-menu-item>
        <el-menu-item index="/timeline"><el-icon><Clock /></el-icon>时间轴回顾</el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <span class="title">{{ route.meta.title || '' }}</span>
        <el-dropdown @command="onCommand">
          <span class="user">
            <el-avatar :size="28">{{ userStore.nickname.slice(0, 1) }}</el-avatar>
            <span class="name">{{ userStore.nickname }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人资料</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main class="main"><router-view /></el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout { height: 100vh; }
.aside { background: #1f2d3d; }
.logo { color: #fff; font-size: 18px; font-weight: 600; padding: 20px; letter-spacing: 1px; }
.menu { border-right: none; background: transparent; --el-menu-text-color: #c0c8d4; --el-menu-active-color: #fff; }
.menu :deep(.el-menu-item.is-active) { background: #2b3d52; }
.header { display: flex; align-items: center; justify-content: space-between; background: #fff; border-bottom: 1px solid #ebeef5; }
.title { font-weight: 600; }
.user { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.name { font-size: 14px; }
.main { background: #f5f7fa; }
</style>
