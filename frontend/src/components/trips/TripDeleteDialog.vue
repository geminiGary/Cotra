<script setup>
import { nextTick, ref } from 'vue'
import TravelBrand from './TravelBrand.vue'
import CollageButton from '@/components/auth/CollageButton.vue'
import paper from '@/assets/trips/figma/create-paper.png'

const props = defineProps({ modelValue: Boolean, title: { type: String, default: '' }, heading: { type: String, default: '删除这趟旅行？' }, message: { type: String, default: '' }, confirmLabel: { type: String, default: '删除旅行' }, loadingLabel: { type: String, default: '正在删除…' }, loading: Boolean, error: { type: String, default: '' } })
const emit = defineEmits(['update:modelValue', 'confirm'])
const cancel = ref(null)
function close() { if (!props.loading) emit('update:modelValue', false) }
function focusCancel() { nextTick(() => cancel.value?.focus()) }
</script>

<template>
  <el-dialog :model-value="modelValue" class="trip-delete-dialog" modal-class="logout-dialog-overlay" :title="heading" align-center append-to-body destroy-on-close :show-close="false" :close-on-click-modal="!loading" :close-on-press-escape="!loading" @update:model-value="close" @opened="focusCancel">
    <template #header="{ titleId }">
      <img class="trip-delete-dialog__paper" :src="paper" width="824" height="735" alt="" aria-hidden="true" />
      <TravelBrand :scale=".625" />
      <h2 :id="titleId">{{ heading }}</h2>
      <div class="trip-delete-dialog__line" aria-hidden="true"></div>
    </template>
    <p class="trip-delete-dialog__message">{{ message || `“${title}”将被永久删除。` }}</p>
    <p v-if="error" class="trip-delete-dialog__error" role="alert">{{ error }}</p>
    <template #footer>
      <div class="trip-delete-dialog__actions">
        <button ref="cancel" class="trip-delete-dialog__cancel" type="button" :disabled="loading" @click="close">取消</button>
        <CollageButton variant="travel" type="button" :loading="loading" :loading-text="loadingLabel" @click="emit('confirm')">{{ confirmLabel }}</CollageButton>
      </div>
    </template>
  </el-dialog>
</template>

<style>
.trip-delete-dialog.el-dialog { position: relative; isolation: isolate; width: 560px; max-width: calc(100vw - 40px); max-height: calc(100svh - 48px); margin: 0; padding: 36px 40px 32px; overflow: auto; border-radius: 12px; background: #fbf9f4; color: #0e1a42; font-family: 'Cotra Travel', 'Noto Sans SC', 'Microsoft YaHei', sans-serif; box-shadow: 0 20px 80px #0e1a4238; }
.trip-delete-dialog .el-dialog__header, .trip-delete-dialog .el-dialog__body, .trip-delete-dialog .el-dialog__footer { padding: 0; margin: 0; color: inherit; }
.trip-delete-dialog__paper { position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; object-fit: cover; pointer-events: none; }
.trip-delete-dialog h2 { margin: 24px 0 0; font-size: 32px; font-weight: 700; line-height: 44px; }
.trip-delete-dialog__line { width: 66px; height: 5px; margin-top: 12px; background: #fcb90e; }
.trip-delete-dialog__message { margin: 24px 0 0; overflow-wrap: anywhere; font-size: 20px; line-height: 32px; }
.trip-delete-dialog__error { margin: 16px 0 0; color: #b42318; font-size: 17px; line-height: 28px; }
.trip-delete-dialog__actions { display: grid; grid-template-columns: minmax(0, 1fr) 284px; align-items: center; gap: 16px; margin-top: 28px; }
.trip-delete-dialog__cancel { height: 53px; padding: 0 8px; border: 1.5px solid #0e1a42; border-radius: 6px; background: #f7eedc; color: inherit; font: inherit; font-size: 20px; font-weight: 700; cursor: pointer; }
.trip-delete-dialog__cancel:focus-visible { outline: 3px solid #0043e0; outline-offset: 4px; }
.trip-delete-dialog__cancel:disabled { opacity: .5; cursor: wait; }
@media (max-width: 650px) {
  .trip-delete-dialog.el-dialog { padding: 28px 24px 24px; }
  .trip-delete-dialog h2 { font-size: 28px; line-height: 38px; }
  .trip-delete-dialog__message { font-size: 17px; line-height: 28px; }
  .trip-delete-dialog__actions { grid-template-columns: 1fr; gap: 16px; justify-items: center; }
  .trip-delete-dialog__cancel { width: 100%; height: 48px; font-size: 18px; }
}
</style>
