import { ref } from 'vue'
import { defineStore } from 'pinia'
import { getUnreadCount } from '@/api/notice'

const FONT_KEY = 'ec_font_large'

export const useAppStore = defineStore('app', () => {
  const fontLarge = ref(localStorage.getItem(FONT_KEY) === '1')
  const elderlyUnread = ref(0)

  /** 同步 html 上的字号 class */
  function applyFontClass(value = fontLarge.value) {
    document.documentElement.classList.toggle('font-large', !!value)
  }

  /** 切换老人端大字号模式并持久化 */
  function toggleFont() {
    fontLarge.value = !fontLarge.value
    localStorage.setItem(FONT_KEY, fontLarge.value ? '1' : '0')
    applyFontClass()
  }

  /** 刷新未读消息数（未登录时归零） */
  async function refreshUnread() {
    if (!localStorage.getItem('ec_token')) {
      elderlyUnread.value = 0
      return 0
    }
    try {
      const count = await getUnreadCount()
      elderlyUnread.value = Number(count) || 0
    } catch (e) {
      elderlyUnread.value = 0
    }
    return elderlyUnread.value
  }

  return {
    fontLarge,
    elderlyUnread,
    applyFontClass,
    toggleFont,
    refreshUnread
  }
})
