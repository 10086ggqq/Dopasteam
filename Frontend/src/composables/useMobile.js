import { ref, onBeforeUnmount } from 'vue'

// 与 steam.css 中移动端断点保持一致：<= 900px 视为手机 / 小平板
const QUERY = '(max-width: 900px)'

/**
 * 是否处于移动端布局（由 CSS 断点决定，窗口变化时自动更新）
 * 仅用于需要在 JS 中区分渲染逻辑的场景；纯样式差异请直接写媒体查询
 */
export function useIsMobile() {
  const mql = window.matchMedia(QUERY)
  const isMobile = ref(mql.matches)
  const onChange = (e) => { isMobile.value = e.matches }
  mql.addEventListener('change', onChange)
  onBeforeUnmount(() => mql.removeEventListener('change', onChange))
  return isMobile
}

// 是否支持鼠标悬停（手机 / 平板为 false）
export const canHover = () => window.matchMedia('(hover: hover)').matches
