<script setup>
import { computed, ref } from 'vue'
import { formSprite } from '@/utils/formSprite'

const props = defineProps({
  modelValue: { type: String, default: '' },
  variant: { type: String, default: 'username' },
  label: { type: String, required: true },
  password: Boolean,
  disabled: Boolean,
  autocomplete: { type: String, default: 'off' }
})
const emit = defineEmits(['update:modelValue'])
const showingPassword = ref(false)
const frames = {
  username: [572, 274, 790, 126],
  password: [579, 486, 784, 131],
  confirm: [569, 704, 792, 128]
}
const frameStyle = computed(() => formSprite(...(frames[props.variant] || frames.username)))
const paperStyle = formSprite(955, 299, 245, 77)
</script>

<template>
  <div class="collage-input" :class="{ 'has-password': password, 'is-disabled': disabled }">
    <span class="field-art" :style="frameStyle" aria-hidden="true" />
    <span class="field-paper" :style="paperStyle" aria-hidden="true" />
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
      <svg viewBox="0 0 32 24" fill="none" aria-hidden="true">
        <path d="M2 12S7.8 3.5 16 3.5 30 12 30 12 24.2 20.5 16 20.5 2 12 2 12Z" />
        <circle cx="16" cy="12" r="4.3" />
        <path v-if="showingPassword" d="m5 2 22 20" />
      </svg>
    </button>
  </div>
</template>

<style scoped>
.collage-input { position: relative; width: 100%; height: clamp(60px, 4.4vw, 70px); transition: filter .18s ease; }
.collage-input:focus-within { filter: drop-shadow(0 0 2px rgb(15 68 183 / 25%)); }
.field-art, .field-paper { position: absolute; pointer-events: none; background-repeat: no-repeat; }
.field-art { inset: 0; }
.field-paper { left: 8.4%; right: 8%; top: 17%; bottom: 17%; }
.el-input { position: relative; z-index: 1; height: 100%; }
.collage-input :deep(.el-input__wrapper) { padding: 0 9.5%; background: transparent; border-radius: 0; box-shadow: none !important; }
.collage-input :deep(.el-input__inner) { height: 100%; font-family: inherit; font-size: clamp(18px, 1.48vw, 24px); font-weight: 600; letter-spacing: .06em; color: #293552; }
.collage-input :deep(.el-input__inner::placeholder) { color: #8892a5; opacity: 1; }
.has-password :deep(.el-input__wrapper) { padding-right: 20%; }
.password-toggle { position: absolute; z-index: 2; right: 7.6%; top: 50%; display: grid; place-items: center; width: 42px; height: 42px; padding: 4px; border: 0; background: transparent; color: #303f69; transform: translateY(-50%); cursor: pointer; }
.password-toggle svg { width: 32px; stroke: currentColor; stroke-width: 2.7; stroke-linecap: round; stroke-linejoin: round; }
.password-toggle:focus-visible { outline: 2px solid #064bf2; outline-offset: 2px; border-radius: 5px; }
.password-toggle:disabled { cursor: wait; }
.is-disabled { opacity: .7; }
@media (max-width: 760px) {
  .collage-input { height: 66px; }
  .collage-input :deep(.el-input__inner) { font-size: 18px; }
  .password-toggle { right: 7%; }
  .password-toggle svg { width: 27px; }
}
</style>
