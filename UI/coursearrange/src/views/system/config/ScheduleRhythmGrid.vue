<!--
  作息网格：以「星期 × 节次」呈现时间片，替代原先 40 行表格。
  设计约定：
  1. 格子直接编辑，改动先落到网格模型，统一由父组件保存；
  2. 上午 / 下午 / 晚间 / 休息 / 未配置 用不同底色区分；
  3. 每行提供「整行同时间」，用于把一个时段批量刷到同一节次的所有星期。
-->
<template>
  <section class="rhythm-card">
    <div class="rhythm-head">
      <div>
        <span class="rhythm-title">作息网格</span>
        <span class="rhythm-hint">点格子改时间或设为休息；行首按钮可把该节次刷给整周</span>
      </div>
      <div class="rhythm-legend">
        <span><i class="dot dot--morning"></i>上午</span>
        <span><i class="dot dot--afternoon"></i>下午</span>
        <span><i class="dot dot--night"></i>晚间</span>
        <span><i class="dot dot--break"></i>休息</span>
        <span><i class="dot dot--empty"></i>未配置</span>
      </div>
    </div>

    <div class="rhythm-grid" :style="gridStyle">
      <div class="grid-corner"></div>
      <div v-for="day in matrix.days" :key="day.weekdayNo" class="grid-day">
        {{ day.label }}
        <small>第 {{ day.weekdayNo }} 天</small>
      </div>

      <template v-for="row in matrix.rows" :key="row.periodNo">
        <div class="grid-period">
          <b>{{ row.periodNo }}</b>
          <button class="row-bulk" type="button" title="把该节次第一个已填时间刷给整周" @click="applyRowToWeek(row)">
            整行
          </button>
        </div>
        <el-popover
          v-for="cell in row.cells"
          :key="`${cell.weekdayNo}-${cell.periodNo}`"
          placement="bottom"
          :width="248"
          trigger="click"
          :show-arrow="false"
          @show="activeKey = `${cell.weekdayNo}-${cell.periodNo}`"
        >
          <template #reference>
            <button type="button" class="grid-cell" :class="cellClass(cell)">
              <template v-if="cell.startTimeText || cell.endTimeText">
                <b>{{ cell.startTimeText || '--:--' }}–{{ cell.endTimeText || '--:--' }}</b>
                <span>{{ cell.isFixedBreak === 1 ? '休息' : cell.periodName }}</span>
              </template>
              <template v-else>
                <b>{{ cell.periodName }}</b>
                <span>未配置</span>
              </template>
            </button>
          </template>

          <div v-if="activeKey === `${cell.weekdayNo}-${cell.periodNo}`" class="cell-editor">
            <div class="cell-editor__title">
              {{ dayLabel(cell.weekdayNo) }} · 第 {{ cell.periodNo }} 节
            </div>
            <div class="cell-editor__row">
              <el-input
                :model-value="cell.startTimeText"
                placeholder="08:00"
                maxlength="5"
                size="small"
                @update:model-value="(value) => emitEdit(cell, { startTimeText: value })"
              />
              <span class="dash">–</span>
              <el-input
                :model-value="cell.endTimeText"
                placeholder="08:45"
                maxlength="5"
                size="small"
                @update:model-value="(value) => emitEdit(cell, { endTimeText: value })"
              />
            </div>
            <div class="cell-editor__row">
              <el-select
                :model-value="cell.timeGroup"
                size="small"
                @update:model-value="(value) => emitEdit(cell, { timeGroup: value })"
              >
                <el-option
                  v-for="group in groupOptions"
                  :key="group.groupCode"
                  :label="group.groupName"
                  :value="group.groupCode"
                />
              </el-select>
            </div>
            <div class="cell-editor__switches">
              <label>
                <el-switch
                  :model-value="cell.isTeaching === 1"
                  size="small"
                  @update:model-value="(value) => emitEdit(cell, { isTeaching: value ? 1 : 0 })"
                />
                可上课
              </label>
              <label>
                <el-switch
                  :model-value="cell.isFixedBreak === 1"
                  size="small"
                  @update:model-value="(value) => emitEdit(cell, { isFixedBreak: value ? 1 : 0 })"
                />
                固定休息
              </label>
            </div>
          </div>
        </el-popover>
      </template>
    </div>
  </section>
</template>

<script setup>
import { computed, ref } from 'vue';

const props = defineProps({
  /** 网格模型，由 buildRhythmMatrix 生成 */
  matrix: {
    type: Object,
    required: true
  },
  /** 时段分组，用于编辑下拉 */
  groups: {
    type: Array,
    default: () => []
  }
});

const emit = defineEmits(['edit-cell', 'bulk-apply']);

// 记录当前打开的格子，只有它需要渲染编辑表单
const activeKey = ref('');

const groupOptions = computed(() => {
  if (props.groups.length > 0) {
    return props.groups;
  }
  // 规则尚未维护分组时给出内置三项，保证新增档案也能选到分组。
  return [
    { groupCode: 'MORNING', groupName: '上午' },
    { groupCode: 'AFTERNOON', groupName: '下午' },
    { groupCode: 'NIGHT', groupName: '晚间' }
  ];
});

const gridStyle = computed(() => ({
  gridTemplateColumns: `52px repeat(${props.matrix.days.length}, minmax(0, 1fr))`
}));

const dayLabelMap = computed(() => {
  const map = {};
  props.matrix.days.forEach((day) => {
    map[day.weekdayNo] = day.label;
  });
  return map;
});

/**
 * 根据格子状态给出样式：休息、未配置、上午、下午、晚间。
 * @param {Object} cell 网格单元格
 * @returns {string[]} 样式类名
 */
function cellClass(cell) {
  if (cell.isFixedBreak === 1) {
    return ['grid-cell--break'];
  }
  if (!cell.startTimeText && !cell.endTimeText) {
    return ['grid-cell--empty'];
  }
  const map = {
    MORNING: 'grid-cell--morning',
    AFTERNOON: 'grid-cell--afternoon',
    NIGHT: 'grid-cell--night',
    EVENING: 'grid-cell--night'
  };
  return [map[cell.timeGroup] || 'grid-cell--morning'];
}

function dayLabel(weekdayNo) {
  return dayLabelMap.value[weekdayNo] || `第${weekdayNo}天`;
}

/**
 * 把格子改动抛给父组件，由父组件更新网格模型。
 * @param {Object} cell 网格单元格
 * @param {Object} patch 变更字段
 */
function emitEdit(cell, patch) {
  emit('edit-cell', { weekdayNo: cell.weekdayNo, periodNo: cell.periodNo }, patch);
}

/**
 * 整行刷时段：取该行第一个已填时间，铺到该节次的所有星期。
 * @param {Object} row 节次行
 */
function applyRowToWeek(row) {
  const source = row.cells.find((cell) => cell.startTimeText && cell.endTimeText);
  if (!source) {
    return;
  }
  emit('bulk-apply', {
    periodNo: row.periodNo,
    patch: {
      startTimeText: source.startTimeText,
      endTimeText: source.endTimeText,
      timeGroup: source.timeGroup,
      isTeaching: source.isTeaching,
      isFixedBreak: source.isFixedBreak
    }
  });
}
</script>

<style scoped>
/* 网格容器：外层滚动兜底，正常情况下 1440×900 与 1280×800 都能整屏放下 */
.rhythm-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
  box-shadow: 0 10px 26px rgb(17 34 68 / 5%);
}

.rhythm-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 16px 9px;
  border-bottom: 1px solid var(--line);
}

.rhythm-title {
  color: var(--ink);
  font-size: 13.5px;
  font-weight: 600;
}

.rhythm-hint {
  margin-left: 8px;
  color: var(--muted);
  font-size: 11.5px;
}

.rhythm-legend {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-left: auto;
  color: var(--muted);
  font-size: 10.5px;
}

.rhythm-legend span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 2px;
}

.dot--morning { background: #cfe0ff; }
.dot--afternoon { background: #c6ecec; }
.dot--night { background: #ded3f7; }
.dot--break { background: #e6ebf2; }
.dot--empty { background: #f7fafd; box-shadow: inset 0 0 0 1px var(--line); }

.rhythm-grid {
  display: grid;
  gap: 5px;
  padding: 11px 16px 12px;
  overflow: auto;
}

.grid-corner { }

.grid-day {
  padding: 2px 0 4px;
  color: var(--ink-2);
  font-size: 11.5px;
  font-weight: 600;
  text-align: center;
}

.grid-day small {
  display: block;
  color: var(--muted-3);
  font-size: 9.5px;
  font-weight: 400;
}

.grid-period {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  color: var(--muted);
  font-size: 10px;
}

.grid-period b {
  color: var(--ink-2);
  font-size: 11.5px;
  font-weight: 600;
}

.row-bulk {
  padding: 0 3px;
  border: 1px solid var(--line);
  border-radius: 4px;
  background: var(--surface);
  color: var(--muted-3);
  font-size: 8.5px;
  line-height: 12px;
  cursor: pointer;
}

.row-bulk:hover {
  border-color: #c9ddff;
  color: var(--brand);
}

.grid-cell {
  display: flex;
  flex-direction: column;
  justify-content: center;
  height: 40px;
  padding: 0 7px;
  border: 1px solid transparent;
  border-radius: 7px;
  background: var(--surface);
  color: var(--ink-2);
  font-family: inherit;
  font-size: 10px;
  line-height: 1.35;
  text-align: left;
  cursor: pointer;
  transition: box-shadow 0.15s ease;
}

.grid-cell:hover {
  box-shadow: 0 0 0 1px #b9d3ff inset;
}

.grid-cell b {
  font-size: 10.5px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.grid-cell--morning { border-color: #cfe0ff; background: #eef4ff; color: #2a4f93; }
.grid-cell--afternoon { border-color: #c6ecec; background: #ecf9f9; color: #146666; }
.grid-cell--night { border-color: #ded3f7; background: #f4f0ff; color: #4a3b8c; }
.grid-cell--break { border-color: var(--line); border-style: dashed; background: #f4f7fb; color: var(--muted-3); }
.grid-cell--empty { border-color: var(--line); background: repeating-linear-gradient(135deg, #f9fbfe, #f9fbfe 5px, #f1f5fa 5px, #f1f5fa 10px); color: var(--muted-3); }

.cell-editor {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.cell-editor__title {
  color: var(--ink);
  font-size: 12px;
  font-weight: 600;
}

.cell-editor__row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.cell-editor__row .el-select {
  width: 100%;
}

.cell-editor .dash {
  color: var(--muted-3);
}

.cell-editor__switches {
  display: flex;
  align-items: center;
  gap: 14px;
  padding-top: 2px;
  border-top: 1px dashed var(--line);
  color: var(--ink-2);
  font-size: 11.5px;
}

.cell-editor__switches label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

/* 1280×800 等较矮视口：压缩格高与间距，把高度让给右侧参数 / 开关 */
@media (max-height: 840px) {
  .rhythm-head {
    padding: 8px 14px 7px;
  }

  .rhythm-grid {
    gap: 4px;
    padding: 9px 14px 10px;
  }

  .grid-cell {
    height: 33px;
    padding: 0 6px;
  }
}
</style>
