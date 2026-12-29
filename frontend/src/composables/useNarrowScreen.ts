import { onBeforeUnmount, ref } from 'vue'

export function useNarrowScreen() {
  const media = window.matchMedia('(max-width: 900px)')
  const narrow = ref(media.matches)
  function sync() {
    narrow.value = media.matches
  }
  media.addEventListener('change', sync)
  onBeforeUnmount(() => media.removeEventListener('change', sync))
  return narrow
}
