import test from 'node:test';
import assert from 'node:assert/strict';

import {
  buildSemesterText,
  buildWeekStrip,
  calculateTermProgress,
  suggestSemesterText,
  termStateLabel,
  validateTermDates
} from './academicCalendar.js';

test('buildSemesterText：学年名 + 学期顺序生成稳定文本', () => {
  assert.equal(buildSemesterText('2025-2026学年', '2025-2026学年第一学期'), '2025-2026-1');
  assert.equal(buildSemesterText('2025-2026学年', '2025-2026学年第二学期'), '2025-2026-2');
  assert.equal(buildSemesterText('2025-2026学年', '2025-2026学年暑期学期'), '2025-2026-S');
  assert.equal(buildSemesterText('', '2025-2026学年第一学期'), '');
});

test('suggestSemesterText：按学年已有学期递增，避免与第一/第二学期撞车', () => {
  const existing = [{ semesterText: '2025-2026-1' }, { semesterText: '2025-2026-2' }];
  assert.equal(suggestSemesterText('2025-2026学年', existing), '2025-2026-3');
  assert.equal(suggestSemesterText('2025-2026学年', []), '2025-2026-1');
  assert.equal(suggestSemesterText('', existing), '');
});

test('calculateTermProgress：未开始、进行中、已结束三种状态', () => {
  const term = { startDate: '2025-09-01', endDate: '2026-01-17', weekCount: 20 };

  const upcoming = calculateTermProgress(term, '2025-08-20');
  assert.equal(upcoming.state, 'upcoming');
  assert.equal(upcoming.currentWeek, null);

  const ongoing = calculateTermProgress(term, '2025-11-17');
  assert.equal(ongoing.state, 'ongoing');
  assert.equal(ongoing.currentWeek, 12);
  assert.ok(ongoing.percent > 50 && ongoing.percent < 70);

  const finished = calculateTermProgress(term, '2026-03-01');
  assert.equal(finished.state, 'finished');
  assert.equal(finished.currentWeek, 20);
  assert.equal(finished.percent, 100);
});

test('calculateTermProgress：缺少周数时返回待完善', () => {
  const progress = calculateTermProgress({ startDate: '2025-09-01', endDate: '2026-01-17' }, '2025-11-17');
  assert.equal(progress.state, 'unknown');
  assert.equal(progress.totalWeeks, 0);
  assert.equal(termStateLabel(progress.state), '待完善');
});

test('validateTermDates：结束早于开始与周数非法都会报错', () => {
  const reversed = validateTermDates({ startDate: '2025-09-01', endDate: '2025-08-01', weekCount: 20 });
  assert.equal(reversed.ok, false);
  assert.ok(reversed.messages.some((message) => message.includes('结束日期必须晚于开始日期')));

  const badWeeks = validateTermDates({ startDate: '2025-09-01', endDate: '2026-01-17', weekCount: 0 });
  assert.equal(badWeeks.ok, false);
  assert.ok(badWeeks.messages.some((message) => message.includes('总周数')));

  const ok = validateTermDates({ startDate: '2025-09-01', endDate: '2026-01-17', weekCount: 20 });
  assert.equal(ok.ok, true);
});

test('buildWeekStrip：标记已过、当前与未来周次', () => {
  const strip = buildWeekStrip(4, 2);
  assert.deepEqual(strip.map((item) => item.state), ['past', 'current', 'future', 'future']);
  assert.equal(strip[1].week, 2);
  assert.deepEqual(buildWeekStrip(0, 0), []);
});
