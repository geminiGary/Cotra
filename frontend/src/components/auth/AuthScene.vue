<script setup>
import brandImage from '@/assets/auth/brand.png'
import travelersImage from '@/assets/auth/travelers.png'
import coastImage from '@/assets/auth/coast.png'

const sceneImages = {
  '--auth-brand-image': `url("${brandImage}")`,
  '--auth-travelers-image': `url("${travelersImage}")`,
  '--auth-coast-image': `url("${coastImage}")`
}
</script>

<template>
  <main class="auth-scene" :style="sceneImages">
    <div class="auth-scene__paper" aria-hidden="true" />
    <div class="auth-scene__scrap" aria-hidden="true" />
    <div class="auth-scene__sun" aria-hidden="true" />
    <div class="auth-scene__travelers" aria-hidden="true" />
    <div class="auth-scene__coast" aria-hidden="true" />
    <div class="auth-scene__content">
      <div class="auth-scene__brand" role="img" aria-label="Cotra" />
      <div class="auth-scene__form"><slot /></div>
    </div>
  </main>
</template>

<style scoped>
.auth-scene {
  position: relative;
  isolation: isolate;
  min-height: 100vh;
  min-height: 100svh;
  overflow: hidden;
  color: #101a3d;
  background: #fffdf7;
}

.auth-scene__paper,
.auth-scene__scrap,
.auth-scene__sun,
.auth-scene__travelers,
.auth-scene__coast,
.auth-scene__brand {
  position: absolute;
  pointer-events: none;
  background-repeat: no-repeat;
  mix-blend-mode: multiply;
}

/* Only the empty left portion of the original PNG is used for paper texture. */
.auth-scene__paper {
  inset: 0;
  z-index: -1;
  background-image: var(--auth-coast-image);
  background-size: 300% 100%;
  background-position: 15% center;
}

/* Crop the supplied logo without changing the PNG or keeping its white margins. */
.auth-scene__brand {
  position: relative;
  flex: none;
  width: clamp(260px, 23vw, 330px);
  aspect-ratio: 935 / 252;
  background-image: var(--auth-brand-image);
  background-size: 164.278% 609.524%;
  background-position: 52.413% 49.844%;
}

.auth-scene__scrap {
  top: 8.3vh;
  left: -3vw;
  width: 17.5vw;
  height: 7.3vw;
  background-image: var(--auth-travelers-image);
  background-size: 1280% 1616.842%;
  background-position: 9.181% 14.573%;
  clip-path: polygon(0 0, 22% 8%, 38% 29%, 54% 13%, 75% 35%, 94% 55%, 100% 71%, 67% 82%, 46% 98%, 0 91%);
}

.auth-scene__sun {
  z-index: 0;
  top: 15.35vh;
  left: 14.25vw;
  width: 12.5vw;
  aspect-ratio: 125 / 123;
  background-image: var(--auth-coast-image);
  background-size: 1228.8% 1248.78%;
  background-position: 87.668% 8.351%;
}

.auth-scene__travelers {
  z-index: 0;
  left: -9vw;
  bottom: -3.6vw;
  width: 51vw;
  height: 58.5vw;
  background-image: var(--auth-travelers-image);
  background-size: 100% 100%;
  clip-path: inset(6% 4.5% 5.5% 4.7%);
}

.auth-scene__coast {
  z-index: 0;
  top: 0;
  right: 0;
  width: 64vw;
  height: 100%;
  background-image: var(--auth-coast-image);
  background-size: 100% 106%;
  background-position: right top;
}

.auth-scene__content {
  position: relative;
  /* 让 Logo 与页面纸纹直接混合，避免父层隔离后出现白色底块。 */
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: clamp(30px, 4svh, 44px);
  width: min(420px, calc(100% - 48px));
  min-height: 100svh;
  margin-inline: auto;
  padding-block: clamp(48px, 7svh, 80px);
}

.auth-scene__form {
  width: 100%;
  min-height: 500px;
}

@media (max-width: 1100px) {
  .auth-scene__travelers {
    left: -22vw;
    width: 66vw;
    height: 72vw;
  }

}

@media (max-width: 760px) {
  .auth-scene__scrap { display: none; }
  .auth-scene__brand { width: 220px; }

  .auth-scene__content {
    width: min(420px, calc(100% - 40px));
    gap: 32px;
    padding-block: 48px 80px;
  }

  .auth-scene__form { min-height: 0; }

  .auth-scene__travelers {
    left: -58vw;
    bottom: -4vw;
    width: 115vw;
    height: 115vw;
    opacity: 0.2;
  }

  .auth-scene__coast {
    right: -52vw;
    width: 130vw;
    opacity: 0.22;
  }

  .auth-scene__sun {
    top: 72px;
    left: auto;
    right: 28px;
    width: 76px;
    opacity: 0.7;
  }
}

@media (max-width: 380px) {
  .auth-scene__brand { width: 200px; }

  .auth-scene__content {
    width: calc(100% - 32px);
  }
}
@media (max-height: 700px) {
  .auth-scene__content {
    justify-content: flex-start;
    gap: 24px;
    padding-block: 28px 72px;
  }

  .auth-scene__brand { width: 220px; }
  .auth-scene__form { min-height: 0; }
}
</style>
