/**
 * 横向滑动指令 v-h-scroll
 * - 触屏设备：完全交给浏览器原生横向惯性滚动（不拦截任何 touch 事件，纵向滑页面不受影响）
 * - 桌面鼠标：按住左键左右拖拽滑动，移动超过阈值后捕获指针（拖到容器外也不会断掉），
 *   松手后带自然惯性滑动；松手或惯性期间拦截 click，避免滑动完误打开游戏详情页
 * - 不依赖 CSS scroll-snap 强制吸附，避免最后几张卡片因空间不足被强制吸附弹回而“卡死”
 */
export const vHScroll = {
  mounted(el) {
    const state = {
      active: false,
      moved: false,
      suppressClick: false,
      startX: 0,
      startLeft: 0,
      lastX: 0,
      lastTime: 0,
      velocity: 0, // px / ms
      rafId: null,
    }

    const stopMomentum = () => {
      if (state.rafId !== null) {
        cancelAnimationFrame(state.rafId)
        state.rafId = null
      }
    }

    const onPointerDown = (e) => {
      if (e.pointerType !== 'mouse' || e.button !== 0) return
      // 惯性运动中再次按下鼠标：立即停止惯性，并拦截这次按下可能触发的 click 跳转
      if (state.rafId !== null) {
        stopMomentum()
        state.suppressClick = true
        setTimeout(() => { state.suppressClick = false }, 250)
      }
      if (el.scrollWidth <= el.clientWidth + 1) return
      state.active = true
      state.moved = false
      state.startX = e.clientX
      state.startLeft = el.scrollLeft
      state.lastX = e.clientX
      state.lastTime = performance.now()
      state.velocity = 0
    }

    const onPointerMove = (e) => {
      if (!state.active || e.pointerType !== 'mouse') return
      const dx = e.clientX - state.startX
      if (!state.moved && Math.abs(dx) > 4) {
        state.moved = true
        el.classList.add('h-dragging')
        // 捕获指针：之后即使鼠标移出容器或移出窗口，move / up 事件依然派发给 el
        try { el.setPointerCapture(e.pointerId) } catch (err) { /* 忽略不支持的环境 */ }
      }
      if (state.moved) {
        const now = performance.now()
        const dt = now - state.lastTime
        if (dt > 0) {
          const stepVelocity = -(e.clientX - state.lastX) / dt
          // 平滑滤波估计滑动速度，避免最后一下微抖导致惯性过大
          state.velocity = state.velocity * 0.6 + stepVelocity * 0.4
        }
        state.lastX = e.clientX
        state.lastTime = now
        el.scrollLeft = state.startLeft - dx
      }
    }

    const startMomentum = () => {
      // 如果松手前停顿超过 80ms，说明用户按住静止了，不做惯性
      if (Math.abs(state.velocity) < 0.05 || performance.now() - state.lastTime > 80) {
        state.suppressClickLater()
        return
      }
      let v = Math.max(-3.5, Math.min(3.5, state.velocity)) // 限制最大初速度 px/ms
      let lastFrame = performance.now()
      let pos = el.scrollLeft // 用浮点累加位置，避免整数 scrollLeft 吞掉小于 1px 的位移
      const step = (now) => {
        const dt = Math.min(32, now - lastFrame)
        lastFrame = now
        pos += v * dt
        el.scrollLeft = pos
        v *= Math.pow(0.94, dt / 16.7) // 指数摩擦衰减
        const atEdge = Math.abs(el.scrollLeft - pos) > 1 // 赋值后 scrollLeft 被限制住说明已到边界
        if (Math.abs(v) > 0.05 && !atEdge) {
          state.rafId = requestAnimationFrame(step)
        } else {
          state.rafId = null
          setTimeout(() => { state.suppressClick = false }, 50)
        }
      }
      state.suppressClick = true
      state.rafId = requestAnimationFrame(step)
    }

    state.suppressClickLater = () => {
      state.suppressClick = true
      setTimeout(() => { state.suppressClick = false }, 50)
    }

    const endDrag = (e) => {
      if (!state.active) return
      if (e && e.pointerType && e.pointerType !== 'mouse') return
      state.active = false
      el.classList.remove('h-dragging')
      if (state.moved) {
        try { if (e && e.pointerId !== undefined) el.releasePointerCapture(e.pointerId) } catch (err) { /* 已释放 */ }
        startMomentum()
      }
      state.moved = false
    }

    const onClickCapture = (e) => {
      // 仅拦截拖拽刚结束或惯性被再次按下打断时产生的误跳转 click；
      // 注意：松手后浏览器会自动派发一次 click，这里绝不能停止惯性动画！
      if (state.suppressClick) {
        e.preventDefault()
        e.stopPropagation()
      }
    }

    const onDragStart = (e) => { e.preventDefault() }
    const onBlur = () => endDrag()

    el.addEventListener('pointerdown', onPointerDown)
    el.addEventListener('pointermove', onPointerMove)
    el.addEventListener('pointerup', endDrag)
    el.addEventListener('pointercancel', endDrag)
    el.addEventListener('lostpointercapture', endDrag)
    el.addEventListener('click', onClickCapture, true)
    el.addEventListener('dragstart', onDragStart)
    window.addEventListener('blur', onBlur)

    el._hScrollCleanup = () => {
      stopMomentum()
      el.removeEventListener('pointerdown', onPointerDown)
      el.removeEventListener('pointermove', onPointerMove)
      el.removeEventListener('pointerup', endDrag)
      el.removeEventListener('pointercancel', endDrag)
      el.removeEventListener('lostpointercapture', endDrag)
      el.removeEventListener('click', onClickCapture, true)
      el.removeEventListener('dragstart', onDragStart)
      window.removeEventListener('blur', onBlur)
    }
  },
  unmounted(el) {
    if (el._hScrollCleanup) el._hScrollCleanup()
  },
}
