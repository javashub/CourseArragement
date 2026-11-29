<!--
  功能开关网格：每个开关显示生效值、来源层级与「继承 / 覆盖」标记。
  说明：只有被用户改动过的开关才会在保存时提交，未改动的继续保持继承。
-->
<template>
  <section class="toggle-card">
    <header class="toggle-head">
      <span class="toggle-title">功能开关</span>
      <span class="toggle-hint">改动仅提交本层覆盖</span>
    </header>
    <div class="toggle-grid">
      <div
        v-for="item in toggles"
        :key="item.toggleCode"
        class="toggle-item"
        :class="{ 'toggle-item--dirty': dirtyCodes.includes(item.toggleCode) }"
      >
        <div class="toggle-copy">
          <div class="toggle-name">{{ item.toggleName }}</div>
          <div class="toggle-sub">
            <span class="toggle-chip" :class="chipClass(item)">{{ chipText(item) }}</span>
            <span class="toggle-code" :title="item.toggleCode">{{ item.toggleCode }}</span>
          </div>
        </div>
        <el-switch
          :model-value="isOn(item)"
          size="small"
          @update:model-value="(value) => emitChange(item, value)"
        />
      </div>
    </div>
  </section>
</template>

<script setup>
defineProps({
  /** 合并后的开关列表（含 source / inherited） */
  toggles: {
    type: Array,
    default: () => []
  },
  /** 本次被改动的开关编码 */
  dirtyCodes: {
    type: Array,
    default: () => []
  }
});

const emit = defineEmits(['change']);

/**
 * 判断开关是否处于开启状态。
 * 说明：数据库里存的是字符串 "true" / "false"。
 * @param {Object} item 开关项
 * @returns {boolean} 是否开启
 */
function isOn(item) {
  return String(item.toggleValue) === 'true';
}

/**
 * 来源徽标文本。
 * @param {Object} item 开关项
 * @returns {string} 文本
 */
function chipText(item) {
  if (item.inherited) {
    return `继承自 ${labelOf(item.source)}`;
  }
  if (item.source === 'BUILTIN') {
    return '内置默认';
  }
  return `本层覆盖`;
}

/**
 * 来源徽标样式。
 * @param {Object} item 开关项
 * @returns {string} 样式类名
 */
function chipClass(item) {
  if (item.inherited || item.source === 'BUILTIN') {
    return 'toggle-chip--inherit';
  }
  return 'toggle-chip--override';
}

/**
 * 层级编码转中文。
 * @param {string} source 层级
 * @returns {string} 中文名
 */
function labelOf(source) {
  const map = {
    GLOBAL: '全局',
    CAMPUS: '校区',
    COLLEGE: '学院',
    STAGE: '学段',
    TERM: '学期'
  };
  return map[source] || '全局';
}

/**
 * 抛出开关变更。
 * @param {Object} item 开关项
 * @param {boolean} value 新值
 */
function emitChange(item, value) {
  emit('change', item, value ? 'true' : 'false');
}
</script>

<style scoped>
.toggle-card {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
  box-shadow: 0 10px 26px rgb(17 34 68 / 5%);
}

.toggle-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px 8px;
  border-bottom: 1px solid var(--line);
}

.toggle-title {
  color: var(--ink);
  font-size: 13px;
  font-weight: 600;
}

.toggle-hint {
  color: var(--muted);
  font-size: 10.5px;
}

.toggle-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 6px;
  padding: 8px 12px 10px;
  overflow: auto;
}

.toggle-item {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 8px;
  padding: 6px 9px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface-2);
}

.toggle-item--dirty {
  border-color: #b9d3ff;
  background: #f6faff;
}

.toggle-copy {
  min-width: 0;
}

.toggle-name {
  color: var(--ink);
  font-size: 12px;
  font-weight: 600;
  line-height: 1.35;
}

.toggle-sub {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 3px;
  overflow: hidden;
}

.toggle-code {
  overflow: hidden;
  color: var(--muted-3);
  font-family: var(--mono, monospace);
  font-size: 9px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.toggle-chip {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 999px;
  font-size: 9.5px;
  font-weight: 600;
}

.toggle-chip--inherit {
  background: #ebf3ff;
  color: var(--brand);
}

.toggle-chip--override {
  background: #e6f7f7;
  color: #0b7c7b;
}
</style>
