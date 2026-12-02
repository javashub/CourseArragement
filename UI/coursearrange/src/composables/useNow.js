import { onBeforeUnmount, onMounted, ref } from 'vue';

/** 默认刷新间隔：一分钟，足以在跨周/跨天后的合理时间内更新。 */
export const NOW_REFRESH_INTERVAL = 60 * 1000;

/**
 * 提供随时间自动推进的「当前时间」。
 * 说明：
 * 1. 定时器每分钟刷新一次，让周历与「第 N 周」在不刷新页面时也能跨周更新。
 * 2. 标签页从后台切回时立即刷新，避免浏览器节流导致的滞后。
 * 3. 组件卸载时清理定时器与监听，防止泄漏。
 *
 * @param {number} intervalMs 刷新间隔，默认一分钟
 * @returns {{now: import('vue').Ref<Date>, refresh: () => void}} 当前时间与手动刷新方法
 */
export function useNow(intervalMs = NOW_REFRESH_INTERVAL) {
  const now = ref(new Date());
  let timer = null;

  const refresh = () => {
    now.value = new Date();
  };

  const handleVisibilityChange = () => {
    if (typeof document !== 'undefined' && document.visibilityState === 'visible') {
      refresh();
    }
  };

  onMounted(() => {
    timer = setInterval(refresh, intervalMs);
    if (typeof document !== 'undefined') {
      document.addEventListener('visibilitychange', handleVisibilityChange);
    }
  });

  onBeforeUnmount(() => {
    if (timer) {
      clearInterval(timer);
      timer = null;
    }
    if (typeof document !== 'undefined') {
      document.removeEventListener('visibilitychange', handleVisibilityChange);
    }
  });

  return { now, refresh };
}
