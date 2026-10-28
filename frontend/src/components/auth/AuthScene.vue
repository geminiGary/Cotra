<script setup>
import { computed, onBeforeUnmount, onMounted, reactive } from 'vue'
import backgroundImage from '@/assets/auth/figma/travel-background.png'
import brandMark from '@/assets/auth/figma/brand-mark.svg'

const viewport = reactive({ width: window.innerWidth, height: window.innerHeight })

// Keep the Figma 1536 × 1024 composition proportional. On narrow screens,
// crop surrounding artwork while preserving a readable form.
const sceneStyle = computed(() => {
  const scale = Math.max(viewport.width / 1536, Math.min(.85, (viewport.width - 32) / 456))
  const compact = Math.max(0, Math.min(1, (1305.6 - viewport.width) / 537.6))
  const offsetY = (32 - 149 * scale) * compact
  return {
    '--auth-scale': scale,
    '--auth-offset-x': `${(viewport.width - 1536 * scale) / 2 - 52 * scale * compact}px`,
    '--auth-offset-y': `${offsetY}px`,
    '--auth-scene-height': `${Math.max(viewport.height, 1024 * scale + offsetY)}px`
  }
})
function updateViewport() {
  viewport.width = window.innerWidth
  viewport.height = window.innerHeight
}
onMounted(() => window.addEventListener('resize', updateViewport, { passive: true }))
onBeforeUnmount(() => window.removeEventListener('resize', updateViewport))
</script>

<template>
  <main class="auth-scene" :style="sceneStyle">
    <div class="auth-scene__canvas">
      <img class="auth-scene__artwork" :src="backgroundImage" width="1536" height="1024" alt="" aria-hidden="true" fetchpriority="high" />
      <div class="auth-scene__brand" role="img" aria-label="Cotra">
        <img class="auth-scene__mark" :src="brandMark" width="108" height="116" alt="" aria-hidden="true" />
        <span class="auth-scene__wordmark" aria-hidden="true">Cotra</span>
      </div>
      <div class="auth-scene__form"><slot /></div>
    </div>
  </main>
</template>

<style>
@font-face {
  font-family: 'Noto Sans SC';
  src: url('@/assets/auth/figma/fonts/noto-sans-sc-700.woff2') format('woff2');
  font-style: normal;
  font-weight: 700;
  font-display: swap;
}
@font-face {
  font-family: 'Poppins';
  src: url('@/assets/auth/figma/fonts/poppins-800.woff2') format('woff2');
  font-style: normal;
  font-weight: 800;
  font-display: swap;
}
</style>

<style scoped>
.auth-scene {
  --auth-font: 'Noto Sans SC', 'Microsoft YaHei', 'PingFang SC', sans-serif;
  --cotra-color-paper: #fbf9f4;
  --cotra-color-ink: #0e1a42;
  --cotra-color-link: #0242fa;
  --cotra-color-logo: #050505;
  position: relative;
  isolation: isolate;
  width: 100%;
  height: var(--auth-scene-height);
  min-height: 100svh;
  overflow: hidden;
  color: var(--cotra-color-ink);
  background: var(--cotra-color-paper);
  font-family: var(--auth-font);
}
.auth-scene__canvas {
  position: absolute;
  top: var(--auth-offset-y);
  left: var(--auth-offset-x);
  width: 1536px;
  height: 1024px;
  transform: scale(var(--auth-scale));
  transform-origin: top left;
}
.auth-scene__artwork {
  position: absolute;
  inset: 0;
  display: block;
  max-width: none;
  pointer-events: none;
  user-select: none;
}
.auth-scene__brand {
  position: absolute;
  top: 149px;
  left: 613px;
  display: flex;
  align-items: center;
  gap: 30px;
  width: 414px;
  height: 120px;
}
.auth-scene__mark {
  display: block;
  flex: none;
  max-width: none;
  /* The exported SVG already contains Figma's 64% opacity. */
}
.auth-scene__wordmark {
  flex: none;
  color: var(--cotra-color-logo);
  font-family: 'Poppins', sans-serif;
  font-size: 96px;
  font-weight: 800;
  line-height: 120px;
  letter-spacing: -1.6px;
  white-space: nowrap;
}
.auth-scene__form {
  position: absolute;
  top: 297px;
  left: 592px;
  width: 456px;
}
</style>
