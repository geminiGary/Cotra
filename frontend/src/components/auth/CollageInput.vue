<script setup>
import { ref } from 'vue'
import leftAccent from '@/assets/auth/figma/input-left.svg'
import rightAccent from '@/assets/auth/figma/input-right.svg'
import yellowAccent from '@/assets/auth/figma/input-yellow.svg'
import paperFill from '@/assets/auth/figma/input-fill.svg'
import paperTexture from '@/assets/auth/figma/input-paper.png'
import fibers from '@/assets/auth/figma/input-fibers.svg'
import border from '@/assets/auth/figma/input-border.svg'
import fineBorder from '@/assets/auth/figma/input-border-fine.svg'
import pencil from '@/assets/auth/figma/input-pencil.svg'
import eye from '@/assets/auth/figma/eye.svg'

defineProps({
  modelValue: { type: String, default: '' },
  label: { type: String, required: true },
  password: Boolean,
  disabled: Boolean,
  autocomplete: { type: String, default: 'off' }
})
const emit = defineEmits(['update:modelValue'])
const showingPassword = ref(false)
</script>

<template>
  <div class="collage-input" :class="{ 'is-disabled': disabled }">
    <div class="field-art" aria-hidden="true">
      <img class="field-art__left" :src="leftAccent" alt="" />
      <img class="field-art__right" :src="rightAccent" alt="" />
      <img class="field-art__yellow" :src="yellowAccent" alt="" />
      <img class="field-art__fill" :src="paperFill" alt="" />
      <img class="field-art__paper" :src="paperTexture" width="416" height="71" alt="" />
      <img class="field-art__fibers" :src="fibers" alt="" />
      <img class="field-art__border" :src="border" alt="" />
      <img class="field-art__fine-border" :src="fineBorder" alt="" />
      <img class="field-art__pencil" :src="pencil" alt="" />
    </div>
    <el-input
      :model-value="modelValue"
      :type="password && !showingPassword ? 'password' : 'text'"
      placeholder=""
      :aria-label="label"
      :autocomplete="autocomplete"
      :disabled="disabled"
      :spellcheck="false"
      @update:model-value="emit('update:modelValue', $event)"
    />
    <button
      v-if="password"
      class="password-toggle"
      type="button"
      :disabled="disabled"
      :aria-label="`${showingPassword ? '隐藏' : '显示'}${label}`"
      :aria-pressed="showingPassword"
      @click="showingPassword = !showingPassword"
    >
      <img :src="eye" width="36" height="24" alt="" aria-hidden="true" />
    </button>
  </div>
</template>

<style scoped>
.collage-input { position: relative; width: 456px; height: 75px; }
.field-art { position: absolute; inset: 0; isolation: isolate; overflow: hidden; pointer-events: none; }
.field-art img { position: absolute; display: block; max-width: none; }
.field-art__left { left: 0; top: 0; }
.field-art__right { left: 422px; top: 5px; }
.field-art__yellow { left: 425px; top: 20px; }
.field-art__fill, .field-art__paper { left: 16px; top: 1px; }
.field-art__paper { mix-blend-mode: multiply; }
.field-art__fibers, .field-art__pencil { left: 0; top: 0; }
.field-art__border { left: 16.1px; top: 1.1px; }
.field-art__fine-border { left: 25px; top: -.35px; }
.el-input { position: absolute; top: 19.5px; left: 43px; width: 300px; height: 36px; }
.collage-input :deep(.el-input__wrapper) { padding: 0; background: transparent; border-radius: 0; box-shadow: none !important; }
.collage-input :deep(.el-input__inner) { height: 36px; font-family: var(--auth-font); font-size: 23px; font-weight: 700; line-height: 36px; letter-spacing: .4px; color: var(--cotra-color-ink); }
.password-toggle { position: absolute; top: 15.5px; left: 371px; display: grid; place-items: center; width: 44px; height: 44px; padding: 0; border: 0; background: transparent; cursor: pointer; }
.password-toggle img { display: block; max-width: none; }
.password-toggle:focus-visible { outline: 2px solid var(--cotra-color-link); outline-offset: 2px; border-radius: 4px; }
.password-toggle:disabled { cursor: wait; }
.collage-input:focus-within { filter: drop-shadow(0 0 2px rgb(15 68 183 / 25%)); }
.is-disabled { opacity: .7; }
</style>
