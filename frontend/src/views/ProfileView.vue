<!-- src/views/ProfileView.vue -->
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getProfile, updateProfile } from '@/api/user'

const loading = ref(false)
const form = reactive({ nickname: '', username: '' })

onMounted(async () => {
  const u = await getProfile()
  Object.assign(form, { nickname: u.nickname, username: u.username })
})

async function save() {
  loading.value = true
  try {
    await updateProfile({ nickname: form.nickname })
    ElMessage.success('已保存')
    localStorage.setItem('cotra_user', JSON.stringify({ ...JSON.parse(localStorage.getItem('cotra_user') || '{}'), nickname: form.nickname }))
  } finally { loading.value = false }
}
</script>

<template>
  <el-card shadow="never" style="max-width: 480px">
    <el-form :model="form" label-width="80px">
      <el-form-item label="账号"><el-input :model-value="form.username" disabled /></el-form-item>
      <el-form-item label="昵称"><el-input v-model="form.nickname" maxlength="20" show-word-limit /></el-form-item>
      <el-button type="primary" :loading="loading" @click="save">保存</el-button>
    </el-form>
  </el-card>
</template>
