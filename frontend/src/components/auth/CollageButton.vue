<script setup>
import { RouterLink } from 'vue-router'
import buttonSurface from '@/assets/auth/figma/button-surface.svg'
import travelSurface from '@/assets/trips/figma/create-button.svg'

const props = defineProps({
  loading: Boolean,
  disabled: Boolean,
  variant: { type: String, default: 'auth' },
  type: { type: String, default: 'submit' },
  to: { type: [String, Object], default: null },
  loadingText: { type: String, default: '请稍候…' }
})
function guardClick(event) { if (props.loading || props.disabled) event.preventDefault() }
</script>

<template>
  <component :is="to ? RouterLink : 'button'" :to="to || undefined" class="collage-button" :class="{ 'collage-button--travel': variant === 'travel' }" :type="to ? undefined : type" :disabled="to ? undefined : disabled || loading" :aria-disabled="to && (disabled || loading) ? true : undefined" :aria-busy="loading" @click="guardClick">
    <img class="button-art" :src="variant === 'travel' ? travelSurface : buttonSurface" :width="variant === 'travel' ? 284 : 423" :height="variant === 'travel' ? 52.3688 : 78" alt="" aria-hidden="true" />
    <span class="button-label">{{ loading ? loadingText : '' }}<slot v-if="!loading" /></span>
  </component>
</template>

<style scoped>
.collage-button { position: relative; display: flex; align-items: center; justify-content: center; flex: none; width: 423px; height: 78px; margin: 0 12px 0 21px; padding: 0; border: 0; background: transparent; color: #fff; text-decoration: none; cursor: pointer; }
.button-art { position: absolute; inset: 0; display: block; max-width: none; pointer-events: none; }
.button-label { position: relative; width: 160px; height: 56px; font-family: var(--auth-font); font-size: 38px; font-weight: 700; line-height: 50px; letter-spacing: 2px; text-align: center; white-space: nowrap; }
.collage-button:focus-visible { outline: 2px solid var(--cotra-color-link, #0242fa); outline-offset: 3px; border-radius: 4px; }
.collage-button:not(:disabled):hover { filter: brightness(1.04); }
.collage-button:not(:disabled):active { filter: brightness(.96); }
.collage-button:disabled, .collage-button[aria-disabled='true'] { opacity: .65; cursor: wait; }
.collage-button--travel { width: 284px; height: 52.3688px; margin: 0; }
.collage-button--travel .button-label { width: 260px; height: 36px; font-family: inherit; font-size: 26px; line-height: 36px; letter-spacing: 0; }
@media (max-width: 370px) {
  .collage-button--travel { width: 240px; height: 44.2553px; }
  .collage-button--travel .button-art { transform: scale(.8450704); transform-origin: top left; }
  .collage-button--travel .button-label { width: 220px; height: 32px; font-size: 22px; line-height: 32px; }
}
</style>
