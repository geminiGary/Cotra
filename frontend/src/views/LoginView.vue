<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { getLoginRedirect } from '@/utils/authRedirect'
import { register } from '@/api/user'
import AuthScene from '@/components/auth/AuthScene.vue'
import CollageInput from '@/components/auth/CollageInput.vue'
import CollageButton from '@/components/auth/CollageButton.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const isRegister = computed(() => route.name === 'register')
const loading = ref(false)
const checkingSession = ref(false)
const sessionError = ref('')
const loginRef = ref()
const regRef = ref()
const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', password: '', confirm: '' })

onMounted(async () => {
  if (userStore.sessionChecked) return
  checkingSession.value = true
  try {
    await userStore.fetchCurrentUser()
    if (userStore.isLogin) await router.replace(getLoginRedirect(route.query.redirect))
  } catch {
    userStore.clearSession()
    sessionError.value = '暂时无法连接服务器'
  } finally {
    checkingSession.value = false
  }
})

const usernameRules = [{
  validator: (rule, value, callback) => {
    const username = value.trim()
    if (!username) return callback(new Error('请输入用户名'))
    if (Array.from(username).length > 50) return callback(new Error('账号最多50个字符'))
    callback()
  },
  trigger: 'blur'
}]
const passwordRules = [{
  validator: (rule, value, callback) => {
    const bytes = new TextEncoder().encode(value).length
    if (bytes < 4 || bytes > 72) return callback(new Error('密码长度不符合要求'))
    callback()
  },
  trigger: 'blur'
}]
const loginRules = { username: usernameRules, password: passwordRules }
const regRules = {
  ...loginRules,
  confirm: [{
    validator: (rule, value, callback) => value === regForm.password
      ? callback() : callback(new Error('两次密码不一致')),
    trigger: 'blur'
  }]
}

async function onLogin() {
  if (loading.value || checkingSession.value) return
  loading.value = true
  try {
    const valid = await loginRef.value.validate().catch(() => false)
    if (!valid) return
    sessionError.value = ''
    await userStore.login(loginForm)
    loginForm.password = ''
    ElMessage.success('欢迎回来')
    // Only return to known local screens after login.
    const redirect = getLoginRedirect(route.query.redirect)
    await router.replace(redirect)
  } catch {
    // 后端错误由请求层显示，保留表单供用户重试。
  } finally {
    loading.value = false
  }
}

async function onRegister() {
  if (loading.value || checkingSession.value) return
  loading.value = true
  try {
    const valid = await regRef.value.validate().catch(() => false)
    if (!valid) return
    sessionError.value = ''
    await register({ username: regForm.username, password: regForm.password })
    ElMessage.success('注册成功，请登录')
    loginForm.username = regForm.username
    loginForm.password = ''
    regForm.password = ''
    regForm.confirm = ''
    await router.replace('/login')
  } catch {
    // 重复账号等错误由请求层显示，不切换到登录页。
  } finally {
    loading.value = false
  }
}
function switchMode() {
  if (loading.value || checkingSession.value) return
  router.replace(isRegister.value ? '/login' : '/register')
}
</script>

<template>
  <AuthScene>
    <section class="auth-form-panel" :aria-label="isRegister ? '创建 Cotra 账号' : '登录 Cotra'">
      <h1 class="visually-hidden">{{ isRegister ? '创建 Cotra 账号' : '登录 Cotra' }}</h1>
      <p v-if="checkingSession" class="session-note" role="status">正在确认登录…</p>

      <el-form v-if="isRegister" key="register" ref="regRef" :model="regForm" :rules="regRules" label-position="top" @submit.prevent="onRegister">
        <el-form-item label="用户名" prop="username">
          <CollageInput v-model="regForm.username" label="用户名" autocomplete="username" :disabled="loading" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <CollageInput v-model="regForm.password" label="密码" password autocomplete="new-password" :disabled="loading" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirm">
          <CollageInput v-model="regForm.confirm" label="确认密码" password autocomplete="new-password" :disabled="loading" />
        </el-form-item>
        <CollageButton :loading="loading" :disabled="checkingSession">注册</CollageButton>
      </el-form>

      <el-form v-else key="login" ref="loginRef" :model="loginForm" :rules="loginRules" label-position="top" @submit.prevent="onLogin">
        <el-form-item label="用户名" prop="username">
          <CollageInput v-model="loginForm.username" label="用户名" autocomplete="username" :disabled="loading" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <CollageInput v-model="loginForm.password" label="密码" password autocomplete="current-password" :disabled="loading" />
        </el-form-item>
        <CollageButton :loading="loading" :disabled="checkingSession">登录</CollageButton>
      </el-form>

      <button class="mode-link" type="button" :disabled="loading || checkingSession" @click="switchMode">{{ isRegister ? '去登录' : '去注册' }}</button>
      <p v-if="sessionError" class="session-note session-error" role="alert">{{ sessionError }}</p>
    </section>
  </AuthScene>
</template>

<style scoped>
.auth-form-panel { position: relative; width: 456px; color: var(--cotra-color-ink); font-family: var(--auth-font); }
.visually-hidden { position: absolute; width: 1px; height: 1px; margin: -1px; padding: 0; overflow: hidden; clip-path: inset(50%); white-space: nowrap; }
.auth-form-panel :deep(.el-form) { width: 456px; }
.auth-form-panel :deep(.el-form-item) { display: flex; flex-direction: column; width: 456px; height: 107px; margin: 0 0 22px; }
.auth-form-panel :deep(.el-form-item:last-of-type) { margin-bottom: 23px; }
.auth-form-panel :deep(.el-form-item__label) { display: block; flex: none; width: 456px; height: 32px; margin: 0; padding: 0 0 0 22px; color: var(--cotra-color-ink); font-family: var(--auth-font); font-size: 22px; font-weight: 700; line-height: 20px; letter-spacing: .6px; }
.auth-form-panel :deep(.el-form-item__content) { display: block; flex: none; width: 456px; height: 75px; min-width: 0; line-height: normal; }
.auth-form-panel :deep(.el-form-item__error) { left: 24px; padding-top: 3px; color: #ad3931; font-size: 12px; }
.mode-link { display: flex; align-items: flex-start; justify-content: center; width: 423px; height: 34px; margin: 23px 12px 0 21px; padding: 0; border: 0; background: none; color: var(--cotra-color-link); font-family: var(--auth-font); font-size: 24px; font-weight: 700; line-height: 24px; letter-spacing: .6px; text-align: center; cursor: pointer; }
.mode-link:hover { color: #092ba1; }
.mode-link:focus-visible { outline: 2px solid var(--cotra-color-link); outline-offset: 3px; border-radius: 4px; }
.mode-link:disabled { cursor: wait; opacity: .5; }
.session-note { position: absolute; top: -24px; left: 18px; right: 18px; margin: 0; color: #6e7892; font-size: 13px; line-height: 18px; text-align: center; }
.session-error { top: auto; bottom: -51px; padding: 6px 8px; color: #8b4b25; background: rgb(255 251 239 / 90%); border-radius: 4px; }
</style>
