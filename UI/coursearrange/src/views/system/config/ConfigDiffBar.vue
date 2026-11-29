<!--
  差异条：显示当前档案相对基线（上次保存 / 全局默认）的改动摘要。
  说明：只做展示，不承载保存动作；窄屏下（高度不足）由页面隐藏。
-->
<template>
  <div class="diff-bar">
    <span class="diff-title">与基线的差异</span>
    <span class="diff-count" :class="{ 'diff-count--empty': changes.length === 0 }">
      {{ changes.length === 0 ? '无改动' : `${changes.length} 项` }}
    </span>
    <template v-if="changes.length > 0">
      <span class="diff-divider"></span>
      <span v-for="item in visibleChanges" :key="`${item.weekdayNo}-${item.periodNo}-${item.change}`" class="diff-item">
        <i class="diff-dot" :class="`diff-dot--${item.change}`"></i>
        {{ item.detail }}
      </span>
      <span v-if="changes.length > visibleChanges.length" class="diff-more">
        等 {{ changes.length }} 处
      </span>
    </template>
    <span class="diff-scope">{{ scopeText }}</span>
  </div>
</template>

<script setup>
import { computed } from 'vue';

const props = defineProps({
  /** 差异列表，来自 diffAgainstBaseline */
  changes: {
    type: Array,
    default: () => []
  },
  /** 保存范围说明 */
  scopeText: {
    type: String,
    default: '保存范围：当前档案'
  }
});

// 一行最多展示三条，避免差异条撑高挤占网格。
const visibleChanges = computed(() => props.changes.slice(0, 3));
</script>

<style scoped>
.diff-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 38px;
  padding: 8px 14px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
  box-shadow: 0 8px 20px rgb(17 34 68 / 4%);
  white-space: nowrap;
}

.diff-title {
  color: var(--ink);
  font-size: 12px;
  font-weight: 600;
}

.diff-count {
  padding: 1px 7px;
  border-radius: 999px;
  background: #ebf3ff;
  color: var(--brand);
  font-size: 10px;
  font-weight: 600;
}

.diff-count--empty {
  background: #f4f7fb;
  color: var(--muted-3);
}

.diff-divider {
  width: 1px;
  height: 14px;
  background: var(--line);
}

.diff-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  overflow: hidden;
  color: var(--ink-2);
  font-size: 11px;
  text-overflow: ellipsis;
}

.diff-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--brand);
}

.diff-dot--add { background: #0b7c7b; }
.diff-dot--break { background: #b45309; }

.diff-more {
  color: var(--muted);
  font-size: 10.5px;
}

.diff-scope {
  margin-left: auto;
  color: var(--muted-3);
  font-size: 10.5px;
}
</style>
