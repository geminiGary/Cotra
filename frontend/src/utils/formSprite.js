import formSheet from '@/assets/auth/form-sheet.png'

export function formSprite(x, y, width, height) {
  return {
    backgroundImage: `url(${formSheet})`,
    backgroundSize: `${1920 / width * 100}% ${1280 / height * 100}%`,
    backgroundPosition: `${x / (1920 - width) * 100}% ${y / (1280 - height) * 100}%`
  }
}
