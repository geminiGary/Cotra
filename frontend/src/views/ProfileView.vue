<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import TravelOverview from '@/components/journal/TravelOverview.vue'
import avatar from '@/assets/profile/figma/avatar-profile.png'
import userPaper from '@/assets/profile/figma/paper-user.png'
import editorPaper from '@/assets/profile/figma/paper-editor.png'
import saveTexture from '@/assets/profile/figma/save-texture.png'

const router = useRouter()
const userStore = useUserStore()
const saving = ref(false)
const nickname = ref('')
const nicknameError = ref('')

// Format the API's local date without shifting it into the browser's timezone.
const registeredAt = computed(() => {
  const value = userStore.user?.createdAt
  if (!value) return '—'
  const date = String(value).match(/^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2})/)
  return date ? `${date[1]} ${date[2]}` : String(value)
})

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
  if (saving.value || !validateNickname()) return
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
</script>

<template>
  <section class="profile-page" aria-labelledby="profile-title">
    <div class="profile-heading">
      <h1 id="profile-title">我的足迹</h1>
      <div class="profile-heading__underline" aria-hidden="true"></div>
      <a class="account-link" href="#account-settings">我的账号与昵称设置 ↓</a>
    </div>

    <div class="profile-overview"><TravelOverview /></div>
    <h2 id="account-settings" class="profile-heading" tabindex="-1">我的账号</h2>
    <div class="profile-panels">
      <section class="profile-card user-card" aria-label="用户信息">
        <img class="profile-card__paper" :src="userPaper" width="436" height="554" alt="" aria-hidden="true" />
        <img class="user-card__avatar" :src="avatar" width="192" height="192" alt="旅行者头像" />
        <h2 class="user-card__name">{{ userStore.displayName }}</h2>
        <dl class="user-card__details">
          <div><dt>用户名</dt><dd>{{ userStore.user?.username || '—' }}</dd></div>
          <div><dt>用户编号</dt><dd>{{ userStore.userId ?? '—' }}</dd></div>
          <div><dt>注册时间</dt><dd>{{ registeredAt }}</dd></div>
        </dl>
      </section>

      <section class="profile-card nickname-card" aria-labelledby="nickname-title">
        <img class="profile-card__paper" :src="editorPaper" width="766" height="554" alt="" aria-hidden="true" />
        <h2 id="nickname-title">修改昵称</h2>
        <div class="nickname-card__underline" aria-hidden="true"></div>
        <form class="nickname-form" novalidate @submit.prevent="saveNickname">
          <label for="nickname">新昵称</label>
          <input
            id="nickname"
            v-model="nickname"
            name="nickname"
            type="text"
            autocomplete="nickname"
            aria-describedby="nickname-help nickname-error"
            :aria-invalid="Boolean(nicknameError)"
            :disabled="saving"
            @input="nicknameError = ''"
            @blur="validateNickname"
          />
          <p id="nickname-help" class="sr-only">昵称用于展示，不影响登录用户名，最多50个字符。</p>
          <p id="nickname-error" class="nickname-form__error" aria-live="polite">{{ nicknameError }}</p>
          <button class="nickname-form__save" type="submit" :disabled="saving" :aria-busy="saving">
            <img :src="saveTexture" width="284" height="68" alt="" aria-hidden="true" />
            <span>{{ saving ? '正在保存…' : '保存昵称' }}</span>
          </button>
        </form>
        <div class="nickname-card__divider" aria-hidden="true"></div>
      </section>
    </div>
  </section>
</template>

<style scoped>
.profile-page { padding-top: 53px; }
.profile-overview { width: min(1240px, calc(100% - 40px)); margin: 0 auto; }
.profile-page .profile-panels { margin-top: 28px; }
.profile-heading { text-align: center; }
.account-link { display: inline-block; margin-top: 18px; color: var(--cotra-color-blue); text-underline-offset: 4px; }
.profile-heading h1 { margin: 0; font-size: 60px; line-height: 72px; font-weight: 700; }
.profile-heading__underline { width: 250px; height: 6px; margin: 9px auto 0; transform: translateX(1px); background: var(--cotra-color-yellow); }
.profile-panels { display: grid; grid-template-columns: 436fr 766fr; gap: 38px; width: calc(100% - 96px); max-width: 1240px; margin: 86px auto 0; }
.profile-card { position: relative; isolation: isolate; min-width: 0; min-height: 554px; overflow: hidden; border-radius: 10px; background: var(--cotra-color-paper); box-shadow: 0 3px 14px #33291412; }
.profile-card__paper { position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; pointer-events: none; }
.user-card { padding: 32px 42px 75px; }
.user-card__avatar { display: block; margin: 0 auto; transform: translateX(2px); }
.user-card__name { min-height: 36px; margin: 16px -2px 0; overflow-wrap: anywhere; font-size: 30px; line-height: 36px; text-align: center; font-weight: 700; }
.user-card__details { display: grid; gap: 26px; margin: 25px 0 0; padding: 24px 0 26px; border-top: 2px solid var(--cotra-color-divider); border-bottom: 2px solid var(--cotra-color-divider); font-size: 20px; line-height: 24px; }
.user-card__details div { display: grid; grid-template-columns: 100px minmax(0, 1fr); gap: 10px; }
.user-card__details dt { white-space: nowrap; }
.user-card__details dd { margin: 0; text-align: right; overflow-wrap: anywhere; }
.nickname-card { padding: 34px 48px 93px 52px; }
.nickname-card h2 { margin: 0; font-size: 40px; line-height: 48px; font-weight: 700; }
.nickname-card__underline { width: 66px; height: 5px; margin: 8px 0 0 2px; background: var(--cotra-color-yellow); }
.nickname-form { position: relative; margin-top: 82px; }
.nickname-form label { display: block; font-size: 22px; line-height: 26px; }
.nickname-form input { display: block; width: 100%; height: 62px; margin-top: 15px; padding: 0 20.5px; border: 1.5px solid var(--cotra-color-ink); border-radius: 7px; background: #f7f0e0; color: inherit; font: inherit; font-size: 26px; line-height: 31px; }
.nickname-form input:focus-visible { outline: 3px solid #0043e033; outline-offset: 3px; }
.nickname-form input[aria-invalid='true'] { border-color: #b42318; }
.nickname-form input:disabled { opacity: .7; }
.nickname-form__error { position: absolute; top: 107px; left: 0; margin: 8px 0 0; color: #b42318; font-size: 16px; line-height: 24px; }
.nickname-form__save { position: relative; display: grid; place-items: center; width: 284px; height: 68px; margin-top: 72px; padding: 0; border: 0; border-radius: 6px; background: var(--cotra-color-blue); color: #fff; font: inherit; font-size: 26px; line-height: 31px; cursor: pointer; }
.nickname-form__save img { position: absolute; inset: 0; width: 100%; height: 100%; pointer-events: none; }
.nickname-form__save span { position: relative; }
.nickname-form__save:hover { filter: brightness(1.08); }
.nickname-form__save:focus-visible { outline: 3px solid var(--cotra-color-blue); outline-offset: 5px; }
.nickname-form__save:disabled { opacity: .65; cursor: wait; }
.nickname-card__divider { height: 2px; margin-top: 39px; background: var(--cotra-color-divider); }
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip-path: inset(50%); white-space: nowrap; border: 0; }
@media (max-width: 1250px) {
  .profile-panels { width: calc(100% - 64px); grid-template-columns: minmax(320px, .8fr) minmax(0, 1.4fr); gap: 28px; }
  .user-card { padding-inline: 28px; }
  .nickname-card { padding-inline: 36px; }
  .user-card__details { font-size: 17px; }
  .user-card__details div { grid-template-columns: 80px minmax(0, 1fr); gap: 8px; }
}
@media (max-width: 900px) {
  .profile-page { padding-top: 48px; }
  .profile-heading h1 { font-size: 44px; line-height: 56px; }
  .profile-heading__underline { width: 190px; height: 5px; }
  .profile-panels { grid-template-columns: 1fr; max-width: 600px; margin-top: 52px; }
  .profile-card { min-height: 0; }
  .user-card { padding: 32px 42px 40px; }
  .user-card__details { padding-bottom: 32px; font-size: 20px; }
  .user-card__details div { grid-template-columns: 100px minmax(0, 1fr); }
  .nickname-card { padding: 34px 42px 44px; }
  .nickname-form { margin-top: 48px; }
  .nickname-form__save { margin-top: 56px; }
}
@media (max-width: 650px) {
  .profile-page { padding-top: 42px; }
  .profile-heading h1 { font-size: 36px; line-height: 48px; }
  .profile-heading__underline { width: 156px; height: 4px; margin-top: 7px; }
  .profile-panels { width: calc(100% - 40px); margin-top: 36px; gap: 24px; }
  .user-card { padding: 28px 24px 32px; }
  .user-card__avatar { width: 152px; height: 152px; }
  .user-card__name { font-size: 26px; line-height: 34px; }
  .user-card__details { gap: 20px; padding-bottom: 28px; font-size: 16px; }
  .user-card__details div { grid-template-columns: 74px minmax(0, 1fr); gap: 8px; }
  .nickname-card { padding: 28px 24px 32px; }
  .nickname-card h2 { font-size: 30px; line-height: 40px; }
  .nickname-form { margin-top: 40px; }
  .nickname-form label { font-size: 18px; }
  .nickname-form input { height: 56px; padding-inline: 16px; font-size: 22px; }
  .nickname-form__error { top: 101px; font-size: 14px; }
  .nickname-form__save { width: 100%; max-width: 284px; height: 60px; margin-top: 48px; font-size: 22px; }
  .nickname-card__divider { margin-top: 32px; }
}
</style>
