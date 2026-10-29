<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const saving = ref(false)
const nickname = ref('')
const nicknameError = ref('')
const nicknameLength = computed(() => Array.from(nickname.value.trim()).length)

watch(
  () => userStore.user,
  (user) => {
    nickname.value = user?.nickname ?? user?.username ?? ''
    nicknameError.value = ''
  },
  { immediate: true }
)

function validateNickname() {
  const value = nickname.value.trim()
  if (!value) {
    nicknameError.value = '昵称不能为空'
  } else if (Array.from(value).length > 50) {
    nicknameError.value = '昵称不能超过50个字符'
  } else {
    nicknameError.value = ''
  }
  return !nicknameError.value
}

async function saveNickname() {
  if (saving.value || loading.value || !validateNickname()) return

  saving.value = true
  try {
    await userStore.updateNickname(nickname.value.trim())
    ElMessage.success('昵称已更新')
  } catch (error) {
    if (error.response?.status === 401) {
      await router.replace({ path: '/login', query: { redirect: '/profile' } })
    } else if (error.response?.status === 400) {
      nicknameError.value = error.response.data?.message || '昵称不符合要求'
    }
    // 请求层统一显示错误，失败时保留输入，不提示保存成功。
  } finally {
    saving.value = false
  }
}

async function refreshSession() {
  if (loading.value || saving.value) return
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

    <el-form label-position="top" @submit.prevent="saveNickname">
      <el-form-item label="修改昵称" :error="nicknameError">
        <el-input
          v-model="nickname"
          aria-label="新昵称"
          aria-describedby="nickname-help"
          :aria-invalid="Boolean(nicknameError)"
          :disabled="saving || loading"
          placeholder="请输入昵称"
          @input="nicknameError = ''"
          @blur="validateNickname"
        >
          <template #suffix>{{ nicknameLength }}/50</template>
        </el-input>
      </el-form-item>
      <p id="nickname-help" class="nickname-help">昵称用于展示，不影响登录用户名。</p>
      <div class="profile-actions">
        <el-button type="primary" native-type="submit" :loading="saving" :disabled="loading">
          保存昵称
        </el-button>
        <el-button :loading="loading" :disabled="saving" @click="refreshSession">
          刷新登录状态
        </el-button>
      </div>
    </el-form>
  </el-card>
</template>

<style scoped>
.nickname-help {
  margin: 0 0 16px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.profile-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.profile-actions .el-button + .el-button {
  margin-left: 0;
}
</style>
