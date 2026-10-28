<script setup>
import { formSprite } from '@/utils/formSprite'

defineProps({ loading: Boolean, disabled: Boolean })
const buttonStyle = formSprite(605, 869, 733, 134)
const bluePaperStyle = formSprite(658, 896, 180, 80)
</script>

<template>
  <button class="collage-button" type="submit" :disabled="disabled || loading" :aria-busy="loading">
    <span class="button-art" :style="buttonStyle" aria-hidden="true" />
    <span class="button-paper" :style="bluePaperStyle" aria-hidden="true" />
    <span class="button-corner" aria-hidden="true" />
    <span class="button-label">{{ loading ? '请稍候…' : '' }}<slot v-if="!loading" /></span>
  </button>
</template>

<style scoped>
.collage-button { position: relative; display: block; width: calc(100% - 34px); height: clamp(62px, 4.5vw, 72px); margin: 0 17px; padding: 0; border: 0; background: transparent; color: #fff; cursor: pointer; transition: transform .18s ease, filter .18s ease; }
.button-art, .button-paper, .button-corner { position: absolute; pointer-events: none; background-repeat: no-repeat; }
.button-art { inset: 0; }
.button-paper { top: 15%; bottom: 16%; left: 31%; right: 31%; mask-image: linear-gradient(to right, transparent, #000 14%, #000 86%, transparent); }
.button-corner { right: 0; bottom: 4%; width: 12%; height: 78%; background: #ffc920; clip-path: polygon(100% 0, 96% 100%, 0 100%); opacity: .96; }
.button-label { position: relative; z-index: 1; font-family: inherit; font-size: clamp(28px, 2.2vw, 34px); font-weight: 700; letter-spacing: .16em; padding-left: .16em; }
.collage-button:not(:disabled):hover { transform: translateY(-2px); filter: brightness(1.08); }
.collage-button:not(:disabled):active { transform: translateY(0); }
.collage-button:focus-visible { outline: 3px solid #183fc5; outline-offset: 5px; border-radius: 10px; }
.collage-button:disabled { opacity: .65; cursor: wait; }
@media (prefers-reduced-motion: reduce) { .collage-button { transition: none; } }
</style>
