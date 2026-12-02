import test from 'node:test';
import assert from 'node:assert/strict';

import {
  buildTermOptions,
  buildYearOptions,
  pickCurrentTerm,
  pickDefaultTerm,
  resolveSelection,
  serializePeriod
} from './academicPeriodModel.js';

const TERMS = [
  { id: 10, schoolYearId: 5, schoolYearName: '2025-2026学年', semesterText: '2025-2026-1', isCurrent: 1, startDate: '2025-09-01' },
  { id: 11, schoolYearId: 5, schoolYearName: '2025-2026学年', semesterText: '2025-2026-2', isCurrent: 0, startDate: '2026-02-23' },
  { id: 8, schoolYearId: 4, schoolYearName: '2024-2025学年', semesterText: '2024-2025-1', isCurrent: 0, startDate: '2024-09-01' }
];

test('buildYearOptions：按学年聚合并按开始日期倒序', () => {
  const years = buildYearOptions(TERMS);
  assert.equal(years.length, 2);
  assert.deepEqual(years.map((item) => item.id), [5, 4]);
  assert.equal(years[0].termCount, 2);
  assert.equal(years[0].name, '2025-2026学年');
});

test('buildTermOptions：只取指定学年，当前学期优先', () => {
  const options = buildTermOptions(TERMS, 5);
  assert.deepEqual(options.map((item) => item.id), [10, 11]);
  assert.equal(buildTermOptions(TERMS, null).length, 3);
});

test('pickDefaultTerm：优先当前学期', () => {
  assert.equal(pickDefaultTerm(TERMS).id, 10);
  assert.equal(pickDefaultTerm([]), null);
  const noCurrent = TERMS.map((term) => ({ ...term, isCurrent: 0 }));
  assert.equal(pickDefaultTerm(noCurrent).id, 11);
});

test('resolveSelection：恢复有效选择，失效时回落默认学期', () => {
  const restored = resolveSelection(TERMS, { termId: 11, yearId: 99 });
  assert.deepEqual(restored, { yearId: 5, termId: 11 });

  const fallback = resolveSelection(TERMS, { termId: 999, yearId: 5 });
  assert.deepEqual(fallback, { yearId: 5, termId: 10 });

  assert.deepEqual(resolveSelection([], { termId: 1 }), { yearId: null, termId: null });
});

test('serializePeriod：只保留 id', () => {
  assert.deepEqual(serializePeriod({ yearId: 5, termId: 10, extra: 'x' }), { yearId: 5, termId: 10 });
  assert.deepEqual(serializePeriod({}), { yearId: null, termId: null });
});

test('pickCurrentTerm：返回学期档案中的当前学期', () => {
  assert.equal(pickCurrentTerm(TERMS).id, 10);
  assert.equal(pickCurrentTerm(TERMS.map((term) => ({ ...term, isCurrent: 0 }))), null);
  assert.equal(pickCurrentTerm([]), null);
});
