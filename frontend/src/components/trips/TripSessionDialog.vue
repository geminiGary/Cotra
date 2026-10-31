<script setup>
import { nextTick, ref } from 'vue'
import TravelBrand from './TravelBrand.vue'
import CollageButton from '@/components/auth/CollageButton.vue'
import paper from '@/assets/trips/figma/create-paper.png'

defineProps({ modelValue: Boolean })
const emit = defineEmits(['update:modelValue', 'login'])
const cancel = ref(null)
function close() { emit('update:modelValue', false) }
function focusCancel() { nextTick(() => cancel.value?.focus()) }
</script>

<template>
  <el-dialog :model-value="modelValue" class="trip-session-dialog" modal-class="logout-dialog-overlay" title="登录已过期" align-center append-to-body destroy-on-close :show-close="false" @update:model-value="close" @opened="focusCancel">
    <template #header="{ titleId }">
      <img class="trip-session-dialog__paper" :src="paper" width="824" height="735" alt="" aria-hidden="true" />
      <TravelBrand :scale=".625" />
      <h2 :id="titleId">登录已过期</h2>
      <div class="trip-session-dialog__line" aria-hidden="true"></div>
    </template>
    <p>请重新登录，填写内容已保留。</p>
    <template #footer>
      <div class="trip-session-dialog__actions">
        <button ref="cancel" class="trip-session-dialog__cancel" type="button" @click="close">暂不登录</button>
        <CollageButton variant="travel" type="button" @click="emit('login')">去登录</CollageButton>
      </div>
    </template>
  </el-dialog>
</template>

<style>
.trip-session-dialog.el-dialog { position: relative; isolation: isolate; width: 560px; max-width: calc(100vw - 40px); max-height: calc(100svh - 48px); margin: 0; padding: 36px 40px 32px; overflow: auto; border-radius: 12px; background: #fbf9f4; color: #0e1a42; font-family: 'Cotra Travel', 'Noto Sans SC', 'Microsoft YaHei', sans-serif; box-shadow: 0 20px 80px #0e1a4238; }
.trip-session-dialog .el-dialog__header, .trip-session-dialog .el-dialog__body, .trip-session-dialog .el-dialog__footer { padding: 0; margin: 0; color: inherit; }
.trip-session-dialog__paper { position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; object-fit: cover; pointer-events: none; }
.trip-session-dialog h2 { margin: 24px 0 0; font-size: 32px; font-weight: 700; line-height: 44px; }
.trip-session-dialog__line { width: 66px; height: 5px; margin-top: 12px; background: #fcb90e; }
.trip-session-dialog p { margin: 24px 0 0; font-size: 20px; line-height: 32px; }
.trip-session-dialog__actions { display: grid; grid-template-columns: minmax(0, 1fr) 284px; align-items: center; gap: 16px; margin-top: 28px; }
.trip-session-dialog__cancel { height: 53px; padding: 0 8px; border: 1.5px solid #0e1a42; border-radius: 6px; background: #f7eedc; color: inherit; font: inherit; font-size: 20px; font-weight: 700; cursor: pointer; }
.trip-session-dialog__cancel:focus-visible { outline: 3px solid #0043e0; outline-offset: 4px; }
@media (max-width: 650px) {
  .trip-session-dialog.el-dialog { padding: 28px 24px 24px; }
  .trip-session-dialog h2 { font-size: 28px; line-height: 38px; }
  .trip-session-dialog p { font-size: 17px; line-height: 28px; }
  .trip-session-dialog__actions { grid-template-columns: 1fr; gap: 16px; justify-items: center; }
  .trip-session-dialog__cancel { width: 100%; height: 48px; font-size: 18px; }
}
</style>
