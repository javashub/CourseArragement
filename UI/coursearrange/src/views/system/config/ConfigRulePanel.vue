<!--
  规则参数面板：天数、节次、时段划分、连堂与默认设置。
  说明：改动通过 update 事件回传父组件，由父组件决定何时保存。
-->
<template>
  <section class="panel-card">
    <header class="panel-head">
      <span class="panel-title">档案参数</span>
      <span class="panel-badge">{{ scopeText }}</span>
    </header>
    <div class="panel-body">
      <div class="panel-grid">
        <div class="field">
          <label>每周上课天数</label>
          <el-input-number :model-value="rule.weekDays" :min="1" :max="7" size="small" controls-position="right" @update:model-value="update('weekDays', $event)" />
        </div>
        <div class="field">
          <label>每天节次</label>
          <el-input-number :model-value="rule.dayPeriods" :min="1" :max="20" size="small" controls-position="right" @update:model-value="update('dayPeriods', $event)" />
        </div>
        <div class="field">
          <label>上午节数</label>
          <el-input-number :model-value="rule.morningPeriods" :min="0" :max="20" size="small" controls-position="right" @update:model-value="update('morningPeriods', $event)" />
        </div>
        <div class="field">
          <label>下午节数</label>
          <el-input-number :model-value="rule.afternoonPeriods" :min="0" :max="20" size="small" controls-position="right" @update:model-value="update('afternoonPeriods', $event)" />
        </div>
        <div class="field">
          <label>晚间节数</label>
          <el-input-number :model-value="rule.nightPeriods" :min="0" :max="20" size="small" controls-position="right" @update:model-value="update('nightPeriods', $event)" />
        </div>
        <div class="field">
          <label>默认连堂上限</label>
          <el-input-number :model-value="rule.defaultContinuousLimit" :min="1" :max="6" size="small" controls-position="right" @update:model-value="update('defaultContinuousLimit', $event)" />
        </div>
      </div>

      <div class="panel-switches">
        <label>
          <el-switch :model-value="rule.allowWeekend === 1" size="small" @update:model-value="update('allowWeekend', $event ? 1 : 0)" />
          允许周末排课
        </label>
        <label>
          <el-switch :model-value="rule.isDefault === 1" size="small" @update:model-value="update('isDefault', $event ? 1 : 0)" />
          设为该作用域默认
        </label>
      </div>

      <div class="panel-meta">
        <span>规则编码：{{ rule.ruleCode || '保存后生成' }}</span>
        <span v-if="rule.updatedAt">最近更新：{{ rule.updatedAt }}</span>
      </div>
    </div>
  </section>
</template>

<script setup>
defineProps({
  /** 规则表单数据（浅拷贝） */
  rule: {
    type: Object,
    required: true
  },
  /** 作用域展示文本 */
  scopeText: {
    type: String,
    default: '全局默认'
  }
});

const emit = defineEmits(['update']);

/**
 * 抛出单个字段变更。
 * @param {string} field 字段名
 * @param {*} value 新值
 */
function update(field, value) {
  emit('update', { field, value });
}
</script>

<style scoped>
.panel-card {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
  box-shadow: 0 10px 26px rgb(17 34 68 / 5%);
}

.panel-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px 8px;
  border-bottom: 1px solid var(--line);
}

.panel-title {
  color: var(--ink);
  font-size: 13px;
  font-weight: 600;
}

.panel-badge {
  margin-left: auto;
  padding: 1px 8px;
  border-radius: 999px;
  background: #e6f7f7;
  color: #0b7c7b;
  font-size: 10px;
  font-weight: 600;
}

.panel-body {
  display: flex;
  flex-direction: column;
  gap: 9px;
  padding: 10px 14px 12px;
}

.panel-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 10px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.field > label {
  color: var(--ink-2);
  font-size: 11.5px;
  font-weight: 600;
}

.field :deep(.el-input-number) {
  width: 100%;
}

.panel-switches {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  padding-top: 8px;
  border-top: 1px dashed var(--line);
  color: var(--ink-2);
  font-size: 11.5px;
}

.panel-switches label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.panel-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  color: var(--muted-3);
  font-size: 10.5px;
}
</style>
