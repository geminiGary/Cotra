<script setup>
import buttonSurface from '@/assets/auth/figma/button-surface.svg'

defineProps({ loading: Boolean, disabled: Boolean })
</script>

<template>
  <button class="collage-button" type="submit" :disabled="disabled || loading" :aria-busy="loading">
    <img class="button-art" :src="buttonSurface" width="423" height="78" alt="" aria-hidden="true" />
    <span class="button-label">{{ loading ? '请稍候…' : '' }}<slot v-if="!loading" /></span>
  </button>
</template>

<style scoped>
.collage-button { position: relative; display: flex; align-items: center; justify-content: center; width: 423px; height: 78px; margin: 0 12px 0 21px; padding: 0; border: 0; background: transparent; color: #fff; cursor: pointer; }
.button-art { position: absolute; inset: 0; display: block; max-width: none; pointer-events: none; }
.button-label { position: relative; width: 160px; height: 56px; font-family: var(--auth-font); font-size: 38px; font-weight: 700; line-height: 50px; letter-spacing: 2px; text-align: center; white-space: nowrap; }
.collage-button:focus-visible { outline: 3px solid var(--cotra-color-link); outline-offset: 5px; border-radius: 4px; }
.collage-button:not(:disabled):hover { filter: brightness(1.04); }
.collage-button:not(:disabled):active { filter: brightness(.96); }
.collage-button:disabled { opacity: .65; cursor: wait; }
</style>
