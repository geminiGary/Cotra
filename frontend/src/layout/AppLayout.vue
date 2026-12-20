<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import LogoutDialog from '@/components/account/LogoutDialog.vue'
import TravelBrand from '@/components/trips/TravelBrand.vue'
import { useUserStore } from '@/store/user'
import paper from '@/assets/profile/figma/paper.png'
import tripPaper from '@/assets/trips/figma/page-paper.png'
import village from '@/assets/trips/figma/village.png'
import sailing from '@/assets/trips/figma/sailing.png'
import collage from '@/assets/profile/figma/travel-collage.png'
import tornEdge from '@/assets/profile/figma/torn-edge.png'
import brand from '@/assets/profile/figma/brand.png'
import avatar from '@/assets/profile/figma/avatar-nav.png'

const router = useRouter()
const route = useRoute()
const isTripPage = computed(() => ['trips', 'trip-detail', 'trip-create', 'trip-edit'].includes(route.name))
const isTripDetailPage = computed(() => route.name === 'trip-detail')
const userStore = useUserStore()
const loggingOut = ref(false)
const logoutDialogVisible = ref(false)
const logoutError = ref('')

function openLogoutDialog() {
  logoutError.value = ''
  logoutDialogVisible.value = true
}

async function onLogout() {
  if (loggingOut.value) return
  loggingOut.value = true
  logoutError.value = ''
  try {
    await userStore.logout()
    logoutDialogVisible.value = false
    await router.replace('/login')
  } catch (error) {
    // Keep the dialog and session open so the user can retry a failed request.
    logoutError.value = error.response?.data?.message || '退出失败，请稍后重试。'
  } finally {
    loggingOut.value = false
  }
}
</script>

<template>
  <div class="account-layout" :class="{ 'account-layout--trips': isTripPage }">
    <img class="account-layout__paper" :src="isTripPage ? tripPaper : paper" :width="isTripPage ? 1600 : 1536" :height="isTripPage ? 1200 : 1024" alt="" aria-hidden="true" />
    <template v-if="isTripDetailPage">
      <img class="account-layout__village" :src="village" width="140" height="256" alt="" aria-hidden="true" />
      <img class="account-layout__sailing" :src="sailing" width="196" height="240" alt="" aria-hidden="true" />
    </template>
    <header class="account-header">
      <div class="account-header__inner">
        <router-link class="account-header__brand" to="/trips" aria-label="Cotra 首页">
          <TravelBrand v-if="isTripPage" class="account-header__travel-brand" />
          <img v-else :src="brand" width="204" height="60" alt="Cotra" />
        </router-link>
        <nav class="account-nav" aria-label="主导航">
          <router-link class="account-nav__trips" :class="{ 'is-active': ['trips', 'trip-detail', 'trip-edit'].includes(route.name) }" to="/trips">我的旅行</router-link>
          <router-link v-if="isTripPage" class="account-nav__create" to="/trip-create" active-class="is-active">新建旅行</router-link>
          <router-link to="/profile" active-class="is-active">我的足迹</router-link>
        </nav>
        <div class="account-header__user">
          <span class="account-header__name" :title="userStore.displayName">{{ userStore.displayName }}</span>
          <button class="account-header__logout" type="button" :disabled="loggingOut" :aria-busy="loggingOut" @click="openLogoutDialog">
            {{ loggingOut ? '正在退出…' : '退出登录' }}
          </button>
          <router-link class="account-header__avatar" active-class="is-active" to="/profile" aria-label="我的账号">
            <img :src="avatar" width="56" height="56" alt="" />
          </router-link>
        </div>
      </div>
      <img class="account-header__edge" :src="tornEdge" width="1536" height="28" alt="" aria-hidden="true" />
    </header>
    <main class="account-main"><router-view :key="String($route.name) + String($route.params.tripId || '')" /></main>
    <LogoutDialog v-model="logoutDialogVisible" :loading="loggingOut" :error="logoutError" @confirm="onLogout" />
    <img class="account-layout__collage" :src="collage" width="1536" height="158" alt="" aria-hidden="true" />
  </div>
</template>

<style scoped>
.account-layout {
  --cotra-color-paper: #fbf9f4;
  --cotra-color-ink: #0e1a42;
  --cotra-color-blue: #0043e0;
  --cotra-color-yellow: #ffbd0a;
  --cotra-color-divider: #d4d1c7;
  position: relative;
  isolation: isolate;
  display: flex;
  flex-direction: column;
  min-height: max(1024px, 100svh);
  overflow: clip;
  background: var(--cotra-color-paper);
  color: var(--cotra-color-ink);
  font-family: 'Noto Sans SC', 'Microsoft YaHei', 'PingFang SC', sans-serif;
  font-weight: 700;
}
.account-layout__paper {
  position: absolute;
  inset: 0;
  z-index: -1;
  width: 100%;
  height: 100%;
  pointer-events: none;
}
.account-header { position: relative; height: 84px; flex: none; }
.account-header__inner {
  display: flex;
  height: 84px;
  margin-left: 7.03125%;
  margin-right: 5.859375%;
}
.account-header__brand { display: block; flex: none; height: 60px; margin-top: 16px; }
.account-header__brand img, .account-header__avatar img { display: block; }
.account-nav { display: flex; flex: none; gap: 46px; margin-left: 58px; }
.account-nav a, .account-nav button {
  position: relative;
  display: block;
  height: 52px;
  margin-top: 32px;
  padding: 0;
  border: 0;
  background: none;
  color: inherit;
  font: inherit;
  font-size: 22px;
  line-height: 26px;
  text-align: left;
  text-decoration: none;
  white-space: nowrap;
  cursor: pointer;
}
.account-nav button { align-self: start; height: 26px; width: 100px; }
.account-nav__trips { width: 100px; }
.account-nav__profile { width: 110px; }
.account-nav .is-active::after {
  content: '';
  position: absolute;
  top: 45px;
  left: 0;
  width: 85px;
  height: 6px;
  border-radius: 3px;
  background: var(--cotra-color-blue);
}
.account-header__user { display: flex; align-items: start; gap: 30px; min-width: 0; margin-left: auto; }
.account-header__name {
  width: 100px;
  margin-top: 32px;
  overflow: hidden;
  font-size: 22px;
  line-height: 26px;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.account-header__logout {
  flex: none;
  width: 108px;
  height: 44px;
  margin-top: 25px;
  padding: 0;
  border: 1.5px solid var(--cotra-color-blue);
  border-radius: 8px;
  color: inherit;
  background: transparent;
  font: inherit;
  font-size: 18px;
  line-height: 22px;
  cursor: pointer;
}
.account-header__logout:hover { background: #0043e00a; }
.account-header__logout:disabled { cursor: wait; opacity: .65; }
.account-header__avatar { flex: none; margin-top: 20px; margin-left: 2px; border-radius: 50%; }
.account-header__edge { position: absolute; top: 84px; left: 0; width: 100%; height: 28px; pointer-events: none; }
.account-main { position: relative; flex: 1; }
.account-layout__collage { display: block; flex: none; width: 100%; height: auto; margin-top: 2px; pointer-events: none; }
.account-header a:focus-visible, .account-header button:focus-visible { outline: 3px solid var(--cotra-color-blue); outline-offset: 5px; }
.account-layout--trips { min-height: 100svh; padding-bottom: 56px; }
.account-layout--trips .account-layout__paper { object-fit: cover; }
.account-layout--trips .account-header { background: #fbf9f4 url('@/assets/trips/figma/page-paper.png') top center / cover; }
.account-layout--trips .account-layout__collage,
.account-layout--trips .account-header__edge { display: none; }
.account-layout__village, .account-layout__sailing { position: absolute; top: 0; z-index: -1; pointer-events: none; }
.account-layout__village { left: 0; }
.account-layout__sailing { right: 0; }
@media (max-width: 650px) {
  .account-layout__village { width: 70px; height: 128px; }
  .account-layout__sailing { width: 98px; height: 120px; }
}
@media (min-width: 1537px) {
  .account-header__inner { max-width: 1338px; margin-inline: auto; }
}
@media (max-width: 1250px) {
  .account-header__inner { margin-inline: 32px; }
  .account-nav { margin-left: 32px; gap: 24px; }
  .account-header__user { gap: 18px; }
}
@media (max-width: 1000px) {
  .account-header__brand img { width: 153px; height: 45px; }
  .account-header__brand { margin-top: 22px; }
  .account-header__name { display: none; }
  .account-nav { margin-left: 24px; }
}
@media (max-width: 650px) {
  .account-layout { min-height: 100svh; }
  .account-header { height: 132px; }
  .account-header__inner { flex-wrap: wrap; height: 132px; margin-inline: 20px; }
  .account-header__brand { height: 40px; margin-top: 16px; }
  .account-header__brand img { width: 136px; height: 40px; }
  .account-header__user { gap: 16px; }
  .account-header__logout { width: 88px; height: 36px; margin-top: 18px; font-size: 15px; }
  .account-header__avatar { margin-top: 16px; margin-left: 0; }
  .account-header__avatar img { width: 40px; height: 40px; }
  .account-nav { order: 3; width: 100%; height: 56px; margin: 8px 0 0; gap: 32px; }
  .account-nav a, .account-nav button { height: 46px; margin-top: 8px; font-size: 18px; line-height: 26px; }
  .account-nav button { height: 26px; }
  .account-nav .is-active::after { top: 37px; width: 72px; height: 4px; }
  .account-header__edge { top: 132px; height: 20px; }
  .account-layout__collage { width: 100%; min-height: 90px; margin-top: 32px; object-fit: cover; }
}
.account-layout--trips { --cotra-color-yellow: #fcb90e; font-family: 'Cotra Travel', 'Noto Sans SC', 'Microsoft YaHei', sans-serif; font-weight: 400; padding-bottom: 48px; }
.account-layout--trips .account-header { height: 112px; }
.account-layout--trips .account-header__inner { width: calc(100% - 96px); max-width: 1280px; height: 112px; margin: 0 auto; }
.account-layout--trips .account-header__brand { height: 64px; margin-top: 20px; text-decoration: none; }
.account-layout--trips .account-nav { gap: 32px; margin-left: 42px; }
.account-layout--trips .account-nav a { width: 112px; height: 74px; margin-top: 38px; color: #33416a; font-size: 24px; font-weight: 700; line-height: 32px; }
.account-layout--trips .account-nav a.is-active { color: #0043e0; }
.account-layout--trips .account-nav .is-active::after { top: 44px; width: 100px; }
.account-layout--trips .account-header__user { gap: 24px; }
.account-layout--trips .account-header__name { display: block; width: 88px; margin-top: 32px; color: #33416a; font-size: 22px; line-height: 32px; font-weight: 700; }
.account-layout--trips .account-header__logout { width: 128px; height: 48px; margin-top: 32px; color: #0242fa; font-size: 18px; font-weight: 700; line-height: 26px; }
.account-layout--trips .account-layout__village { width: min(140px, 8vw); height: auto; }
@media (max-width: 1100px) {
  .account-layout--trips .account-header__name { display: none; }
  .account-layout--trips .account-nav { margin-left: 32px; gap: 20px; }
  .account-layout--trips .account-nav a { width: 96px; font-size: 22px; }
  .account-layout--trips .account-nav .is-active::after { width: 88px; }
}
@media (max-width: 800px) {
  .account-layout--trips .account-header__inner { width: calc(100% - 48px); }
  .account-layout--trips .account-header__travel-brand { --brand-scale: .85; }
  .account-layout--trips .account-header__brand { height: 54.4px; }
  .account-layout--trips .account-nav { margin-left: 24px; gap: 16px; }
  .account-layout--trips .account-nav a { width: 88px; font-size: 20px; }
  .account-layout--trips .account-header__logout { width: 104px; }
}
@media (max-width: 650px) {
  .account-layout--trips { padding-bottom: 24px; }
  .account-layout--trips .account-header { height: 132px; }
  .account-layout--trips .account-header__inner { height: 132px; align-content: start; }
  .account-layout--trips .account-header__brand { height: 46px; margin-top: 20px; }
  .account-layout--trips .account-header__travel-brand { --brand-scale: .71875; }
  .account-layout--trips .account-header__logout { width: 96px; height: 38px; margin-top: 24px; font-size: 15px; line-height: 24px; }
  .account-layout--trips .account-nav { display: grid; grid-template-columns: repeat(3, max-content); gap: 18px; height: 42px; margin: 14px 0 0; }
  .account-layout--trips .account-nav a { width: auto; height: 42px; margin: 0; font-size: 18px; line-height: 28px; }
  .account-layout--trips .account-nav .is-active::after { top: 36px; width: 76px; height: 4px; }
}

.account-layout--trips .account-header__avatar { margin-top: 32px; margin-left: 0; }
.account-header__avatar.is-active { outline: 3px solid #ffbd0a; outline-offset: 4px; }
@media (max-width: 650px) {
  .account-layout--trips .account-header__user { gap: 12px; }
  .account-layout--trips .account-header__avatar { margin-top: 23px; }
  .account-layout--trips .account-header__avatar img { width: 40px; height: 40px; }
  .account-layout--trips .account-nav { gap: min(6vw, 32px); }
}
@media (min-width: 651px) and (max-width: 980px) {
  .account-layout--trips .account-nav { margin-left: 16px; gap: 14px; }
  .account-layout--trips .account-nav a { width: auto; font-size: 18px; }
  .account-layout--trips .account-nav .is-active::after { width: 72px; }
  .account-layout--trips .account-header__user { gap: 12px; }
  .account-layout--trips .account-header__logout { width: 88px; font-size: 16px; }
  .account-layout--trips .account-header__travel-brand { --brand-scale: .75; }
  .account-nav { gap: 12px; margin-left: 16px; }
  .account-header__user { gap: 10px; }
}
@media (max-width: 370px) {
  .account-layout--trips .account-header__travel-brand { --brand-scale: .625; }
  .account-layout--trips .account-header__user { gap: 8px; }
  .account-layout--trips .account-header__logout { width: 80px; }
  .account-layout--trips .account-header__avatar img { width: 36px; height: 36px; }
  .account-layout--trips .account-header__avatar { margin-top: 25px; }
}
</style>

<style>
@font-face { font-family: 'Cotra Travel'; src: local('Noto Sans SC'); font-style: normal; font-weight: 100 900; font-display: swap; }
</style>
