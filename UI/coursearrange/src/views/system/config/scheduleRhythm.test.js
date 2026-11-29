import test from 'node:test';
import assert from 'node:assert/strict';

import {
  applyCellEdit,
  buildRhythmMatrix,
  diffAgainstBaseline,
  groupDisplayName,
  isValidTimeText,
  resolvePeriodGroup,
  toMinutes,
  toTimeSlotPayload,
  validateRhythmMatrix
} from './scheduleRhythm.js';

const RULE = {
  weekDays: 3,
  dayPeriods: 4,
  morningPeriods: 2,
  afternoonPeriods: 2,
  nightPeriods: 0,
  allowWeekend: 0
};

function buildSlots() {
  return [
    { id: 1, weekdayNo: 1, periodNo: 1, periodName: '第1节', timeGroup: 'MORNING', startTimeText: '08:00', endTimeText: '08:45', isTeaching: 1, isFixedBreak: 0 },
    { id: 2, weekdayNo: 1, periodNo: 2, periodName: '第2节', timeGroup: 'MORNING', startTimeText: '08:55', endTimeText: '09:40', isTeaching: 1, isFixedBreak: 0 },
    { id: 3, weekdayNo: 2, periodNo: 3, periodName: '第3节', timeGroup: 'AFTERNOON', startTimeText: '14:00', endTimeText: '14:45', isTeaching: 0, isFixedBreak: 1 }
  ];
}

test('buildRhythmMatrix：已存时间片落入对应格子，空格保持 empty', () => {
  const matrix = buildRhythmMatrix(buildSlots(), RULE);
  assert.equal(matrix.days.length, 3);
  assert.equal(matrix.rows.length, 4);

  const first = matrix.rows[0].cells[0];
  assert.equal(first.startTimeText, '08:00');
  assert.equal(first.empty, false);

  const missing = matrix.rows[3].cells[2];
  assert.equal(missing.empty, true);
  assert.equal(missing.startTimeText, '');
  // 空格也要带出分组与节次名，便于直接点选后保存
  assert.equal(missing.timeGroup, 'AFTERNOON');
  assert.equal(missing.periodName, '第4节');
});

test('applyCellEdit：只改目标格，不影响同节次其他星期', () => {
  const matrix = buildRhythmMatrix(buildSlots(), RULE);
  const edited = applyCellEdit(matrix, { weekdayNo: 2, periodNo: 1 }, {
    startTimeText: '08:10',
    endTimeText: '08:55'
  });

  assert.equal(edited.rows[0].cells[1].startTimeText, '08:10');
  assert.equal(edited.rows[0].cells[0].startTimeText, '08:00');
  // 原网格不被修改
  assert.equal(matrix.rows[0].cells[1].startTimeText, '');
});

test('applyCellEdit：标记休息时自动取消可上课', () => {
  const matrix = buildRhythmMatrix(buildSlots(), RULE);
  const edited = applyCellEdit(matrix, { weekdayNo: 1, periodNo: 1 }, { isFixedBreak: 1, isTeaching: 1 });
  const cell = edited.rows[0].cells[0];

  assert.equal(cell.isFixedBreak, 1);
  assert.equal(cell.isTeaching, 0);
});

test('validateRhythmMatrix：结束时间早于开始时间会报错', () => {
  const matrix = buildRhythmMatrix(buildSlots(), RULE);
  const edited = applyCellEdit(matrix, { weekdayNo: 1, periodNo: 1 }, {
    startTimeText: '09:00',
    endTimeText: '08:30'
  });

  const result = validateRhythmMatrix(edited, RULE);

  assert.equal(result.ok, false);
  assert.ok(result.messages.some((message) => message.includes('结束时间必须晚于开始时间')));
});

test('validateRhythmMatrix：时间格式非法会报错', () => {
  const matrix = buildRhythmMatrix(buildSlots(), RULE);
  const edited = applyCellEdit(matrix, { weekdayNo: 3, periodNo: 4 }, {
    startTimeText: '8:00',
    endTimeText: '08:45'
  });

  const result = validateRhythmMatrix(edited, RULE);

  assert.equal(result.ok, false);
  assert.ok(result.messages.some((message) => message.includes('HH:mm')));
});

test('toTimeSlotPayload：未填时间的空格不提交，已填格带上分组与节次', () => {
  const matrix = buildRhythmMatrix(buildSlots(), RULE);
  const payload = toTimeSlotPayload(matrix);

  assert.equal(payload.length, 3);
  const first = payload.find((item) => item.weekdayNo === 1 && item.periodNo === 1);
  assert.equal(first.id, 1);
  assert.equal(first.timeGroup, 'MORNING');
  assert.equal(first.sortNo, 1);
});

test('diffAgainstBaseline：识别新增、改时间与休息标记变化', () => {
  const matrix = buildRhythmMatrix(buildSlots(), RULE);
  const edited = applyCellEdit(
    applyCellEdit(matrix, { weekdayNo: 1, periodNo: 1 }, { startTimeText: '07:50' }),
    { weekdayNo: 3, periodNo: 4 },
    { startTimeText: '15:00', endTimeText: '15:45' }
  );

  const changes = diffAgainstBaseline(edited, buildSlots());

  assert.equal(changes.length, 2);
  assert.ok(changes.some((item) => item.change === 'time'));
  assert.ok(changes.some((item) => item.change === 'add'));
});

test('时间工具与分组兜底：格式校验、分钟换算、未知分组回显编码', () => {
  assert.equal(isValidTimeText('08:00'), true);
  assert.equal(isValidTimeText('24:00'), false);
  assert.equal(toMinutes('08:30'), 510);
  assert.equal(resolvePeriodGroup(1, 2, 2), 'MORNING');
  assert.equal(resolvePeriodGroup(3, 2, 2), 'AFTERNOON');
  assert.equal(resolvePeriodGroup(5, 2, 2), 'NIGHT');
  assert.equal(groupDisplayName('MORNING'), '上午');
  assert.equal(groupDisplayName('CUSTOM'), 'CUSTOM');
});
