<script setup>
import { nextTick, ref } from 'vue'
import brand from '@/assets/profile/figma/brand.png'
import paper from '@/assets/profile/figma/paper-editor.png'
import buttonTexture from '@/assets/profile/figma/save-texture.png'

const props = defineProps({
  modelValue: Boolean,
  loading: Boolean,
  error: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue', 'confirm'])
const cancelButton = ref(null)

function close() {
  if (!props.loading) emit('update:modelValue', false)
}
function beforeClose(done) {
  if (!props.loading) done()
}
function focusCancel() {
  nextTick(() => cancelButton.value?.focus())
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    class="logout-dialog"
    modal-class="logout-dialog-overlay"
    title="退出登录"
    aria-describedby="logout-description"
    align-center
    append-to-body
    destroy-on-close
    :show-close="false"
    :close-on-click-modal="!loading"
    :close-on-press-escape="!loading"
    :before-close="beforeClose"
    @update:model-value="close"
    @opened="focusCancel"
  >
    <template #header="{ titleId }">
      <img class="logout-dialog__paper" :src="paper" width="766" height="554" alt="" aria-hidden="true" />
      <img class="logout-dialog__brand" :src="brand" width="136" height="40" alt="Cotra" />
      <h2 :id="titleId" class="logout-dialog__title">退出登录</h2>
      <div class="logout-dialog__underline" aria-hidden="true"></div>
    </template>

    <p class="logout-dialog__question">确定要退出当前账号吗？</p>
    <p id="logout-description" class="logout-dialog__description">退出后，需要重新登录才能查看和管理账号。</p>
    <p v-if="error" class="logout-dialog__error" role="alert">{{ error }}</p>

    <template #footer>
      <div class="logout-dialog__actions">
        <button ref="cancelButton" class="logout-dialog__cancel" type="button" :disabled="loading" @click="close">暂不退出</button>
        <button class="logout-dialog__confirm" type="button" :disabled="loading" :aria-busy="loading" @click="emit('confirm')">
          <img :src="buttonTexture" width="284" height="68" alt="" aria-hidden="true" />
          <span>{{ loading ? '正在退出…' : '确认退出' }}</span>
        </button>
      </div>
    </template>
  </el-dialog>
</template>

<style>
/* Dialogs are teleported to body, so these rules are scoped by the dialog class. */
.logout-dialog.el-dialog {
  --logout-ink: #0e1a42;
  --logout-blue: #0043e0;
  position: relative;
  isolation: isolate;
  width: 560px;
  max-width: calc(100vw - 40px);
  max-height: calc(100svh - 48px);
  margin: 0;
  padding: 36px 40px 32px;
  overflow: auto;
  border: 1px solid #d4d1c780;
  border-radius: 12px;
  background: #fbf9f4;
  box-shadow: 0 20px 80px #0e1a4238;
  color: var(--logout-ink);
  font-family: 'Noto Sans SC', 'Microsoft YaHei', 'PingFang SC', sans-serif;
  font-weight: 700;
  text-align: left;
}
.logout-dialog-overlay.el-overlay { background: #0e1a425c; backdrop-filter: blur(3px); }
.logout-dialog-overlay .el-overlay-dialog { align-items: center; justify-content: center; padding: 24px 0; }
.logout-dialog .el-dialog__header,
.logout-dialog .el-dialog__body,
.logout-dialog .el-dialog__footer { margin: 0; padding: 0; color: inherit; }
.logout-dialog__paper { position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; pointer-events: none; }
.logout-dialog__brand { display: block; width: 136px; height: 40px; }
.logout-dialog__title { margin: 24px 0 0; font-size: 32px; line-height: 44px; font-weight: 700; }
.logout-dialog__underline { width: 66px; height: 5px; margin-top: 8px; background: #ffbd0a; }
.logout-dialog__question { margin: 24px 0 0; font-size: 20px; line-height: 30px; }
.logout-dialog__description { margin: 8px 0 0; color: #0e1a42bd; font-size: 16px; line-height: 26px; }
.logout-dialog__error { margin: 16px 0 0; color: #b42318; font-size: 15px; line-height: 24px; }
.logout-dialog__actions { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 32px; }
.logout-dialog__actions button { position: relative; min-width: 0; height: 56px; padding: 0 12px; border-radius: 6px; font: inherit; font-size: 20px; line-height: 28px; cursor: pointer; }
.logout-dialog__cancel { border: 1.5px solid var(--logout-ink); background: #f7f0e0; color: var(--logout-ink); }
.logout-dialog__cancel:hover { background: #f0e6d0; }
.logout-dialog__confirm { overflow: hidden; border: 0; background: var(--logout-blue); color: #fff; }
.logout-dialog__confirm img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; pointer-events: none; }
.logout-dialog__confirm span { position: relative; }
.logout-dialog__confirm:hover { filter: brightness(1.08); }
.logout-dialog__actions button:focus-visible { outline: 3px solid var(--logout-blue); outline-offset: 4px; }
.logout-dialog__actions button:disabled { opacity: .65; cursor: wait; }
@media (max-width: 650px) {
  .logout-dialog.el-dialog { padding: 28px 24px 24px; }
  .logout-dialog__brand { width: 119px; height: 35px; }
  .logout-dialog__title { margin-top: 20px; font-size: 28px; line-height: 38px; }
  .logout-dialog__question { font-size: 18px; line-height: 28px; }
  .logout-dialog__description { font-size: 15px; line-height: 25px; }
  .logout-dialog__actions { gap: 12px; margin-top: 28px; }
  .logout-dialog__actions button { height: 52px; padding-inline: 8px; font-size: 18px; line-height: 26px; }
}
</style>
