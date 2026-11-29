<!--
  规则档案卡：一眼看到「有哪些学段 / 模式各自一套作息」。
  说明：作用域名称由父组件根据校区 / 学院 / 学段选项拼装，卡片只负责展示与选中。
-->
<template>
  <div class="profiles-row">
    <article
      v-for="profile in profiles"
      :key="profile.id"
      class="profile-card"
      :class="{ 'profile-card--active': profile.id === activeId }"
      @click="$emit('select', profile)"
    >
      <header class="profile-card__head">
        <span class="profile-card__name">{{ profile.ruleName }}</span>
        <span v-if="profile.isDefault === 1" class="profile-card__badge">默认</span>
        <span v-else-if="profile.id === activeId" class="profile-card__badge profile-card__badge--current">当前</span>
        <span v-else-if="profile.status !== 1" class="profile-card__badge profile-card__badge--off">停用</span>
      </header>
      <div class="profile-card__code">{{ profile.ruleCode }}</div>
      <div class="profile-card__tags">
        <span v-for="tag in buildTags(profile)" :key="tag" class="profile-card__tag">{{ tag }}</span>
      </div>
      <div class="profile-card__figs">
        <span>天数<b>{{ profile.weekDays }}</b></span>
        <span>节次<b>{{ profile.dayPeriods }}</b></span>
        <span>时间片<b>{{ profile.slotCount || 0 }}</b></span>
      </div>
      <footer class="profile-card__foot" @click.stop>
        <button type="button" class="link-btn" @click="$emit('copy', profile)">复制</button>
        <button type="button" class="link-btn" @click="$emit('set-default', profile)">设为默认</button>
        <button
          type="button"
          class="link-btn link-btn--danger"
          :disabled="profile.isDefault === 1"
          @click="$emit('remove', profile)"
        >
          删除
        </button>
      </footer>
    </article>

    <button type="button" class="profile-add" @click="$emit('create')">
      <span class="profile-add__plus">+</span>
      <span>新建档案</span>
      <small>按学段或模式各建一套</small>
    </button>
  </div>
</template>

<script setup>
const props = defineProps({
  /** 规则档案列表 */
  profiles: {
    type: Array,
    default: () => []
  },
  /** 当前选中档案 id */
  activeId: {
    type: [Number, String],
    default: null
  },
  /** 作用域展示名解析：profile → 文本 */
  scopeLabelResolver: {
    type: Function,
    default: null
  }
});

defineEmits(['select', 'create', 'copy', 'set-default', 'remove']);

/**
 * 组装档案卡标签：作用域、周末、模式提示。
 * @param {Object} profile 档案
 * @returns {string[]} 标签文本
 */
function buildTags(profile) {
  const tags = [];
  // 作用域名由父组件按校区 / 学院 / 学段解析，卡片本身不感知组织数据。
  const scopeText = props.scopeLabelResolver ? props.scopeLabelResolver(profile) : '全校区';
  tags.push(scopeText || '全校区');
  tags.push(profile.allowWeekend === 1 ? '含周末' : '五天制');
  if (profile.nightPeriods > 0) {
    tags.push('含晚间');
  }
  return tags;
}
</script>

<style scoped>
.profiles-row {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 236px));
  justify-content: start;
  gap: 10px;
}

.profile-card {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 11px 13px 9px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
  box-shadow: 0 8px 20px rgb(17 34 68 / 4%);
  cursor: pointer;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.profile-card:hover {
  border-color: #c9ddff;
}

.profile-card--active {
  border-color: #b9d3ff;
  background: linear-gradient(180deg, #f6faff 0%, #fff 62%);
  box-shadow: 0 10px 26px rgb(22 93 255 / 12%);
}

.profile-card--active::after {
  position: absolute;
  inset: 0 auto 0 0;
  width: 3px;
  border-radius: 3px 0 0 3px;
  background: var(--grad);
  content: '';
}

.profile-card__head {
  display: flex;
  align-items: center;
  gap: 7px;
}

.profile-card__name {
  overflow: hidden;
  color: var(--ink);
  font-size: 13px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-card__badge {
  margin-left: auto;
  padding: 1px 7px;
  border-radius: 999px;
  background: #ebf3ff;
  color: var(--brand);
  font-size: 10px;
  font-weight: 600;
  white-space: nowrap;
}

.profile-card__badge--current { background: #e6f7f7; color: #0b7c7b; }
.profile-card__badge--off { background: #f4f7fb; color: var(--muted-3); }

.profile-card__code {
  overflow: hidden;
  color: var(--muted-3);
  font-family: var(--mono, monospace);
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-card__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 4px;
}

.profile-card__tag {
  padding: 1px 6px;
  border: 1px solid var(--line-2);
  border-radius: 999px;
  color: var(--muted-2);
  font-size: 10px;
}

.profile-card__figs {
  display: flex;
  gap: 12px;
  margin-top: 6px;
  padding-top: 6px;
  border-top: 1px dashed var(--line);
  color: var(--muted);
  font-size: 10.5px;
}

.profile-card__figs b {
  margin-left: 2px;
  color: var(--ink-2);
  font-size: 12.5px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.profile-card__foot {
  display: flex;
  gap: 10px;
  margin-top: 5px;
}

.link-btn {
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--brand);
  font-family: inherit;
  font-size: 10.5px;
  font-weight: 600;
  cursor: pointer;
}

.link-btn:disabled {
  color: var(--muted-3);
  cursor: not-allowed;
}

.link-btn--danger { color: #c2410c; }

.profile-add {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  justify-content: center;
  gap: 2px;
  min-height: 96px;
  padding: 11px 13px;
  border: 1px dashed var(--line-2);
  border-radius: var(--radius);
  background: rgb(255 255 255 / 60%);
  color: var(--muted);
  font-family: inherit;
  font-size: 12px;
  text-align: left;
  cursor: pointer;
}

.profile-add:hover {
  border-color: #b9d3ff;
  color: var(--brand);
}

.profile-add__plus {
  font-size: 18px;
  line-height: 1;
}

.profile-add small {
  color: var(--muted-3);
  font-size: 10px;
}
</style>
