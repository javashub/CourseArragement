/**
 * 学年学期选择的纯函数模型。
 * 说明：store 负责请求与持久化，这里的函数只做数据整理，便于 node:test 直接覆盖。
 */

/**
 * 把学期列表整理成学年选项。
 * @param {Array<{schoolYearId: number, schoolYearName: string, startDate: string}>} terms 学期列表
 * @returns {Array<{id: number, name: string, termCount: number}>} 学年选项，按开始日期倒序
 */
export function buildYearOptions(terms = []) {
  const map = new Map();
  for (const term of terms) {
    if (!term || term.schoolYearId == null) {
      continue;
    }
    const existing = map.get(term.schoolYearId);
    if (existing) {
      existing.termCount += 1;
      if (term.startDate && (!existing.startDate || term.startDate < existing.startDate)) {
        existing.startDate = term.startDate;
      }
    } else {
      map.set(term.schoolYearId, {
        id: term.schoolYearId,
        name: term.schoolYearName || '',
        termCount: 1,
        startDate: term.startDate || ''
      });
    }
  }
  return [...map.values()].sort((left, right) => right.startDate.localeCompare(left.startDate));
}

/**
 * 取某学年下的学期选项。
 * @param {Array} terms 学期列表
 * @param {number|null} yearId 学年 id，为空时返回全部
 * @returns {Array} 学期选项，当前学期优先，再按开始日期
 */
export function buildTermOptions(terms = [], yearId = null) {
  const filtered = yearId == null ? [...terms] : terms.filter((term) => term.schoolYearId === yearId);
  return filtered.sort((left, right) => {
    if ((right.isCurrent || 0) !== (left.isCurrent || 0)) {
      return (right.isCurrent || 0) - (left.isCurrent || 0);
    }
    return String(left.startDate || '').localeCompare(String(right.startDate || ''));
  });
}

/**
 * 选出默认学期：优先当前学期，其次最近开始的学期。
 * @param {Array} terms 学期列表
 * @returns {Object|null} 学期
 */
export function pickDefaultTerm(terms = []) {
  if (!Array.isArray(terms) || terms.length === 0) {
    return null;
  }
  const current = terms.find((term) => term.isCurrent === 1);
  if (current) {
    return current;
  }
  return [...terms].sort((left, right) =>
    String(right.startDate || '').localeCompare(String(left.startDate || ''))
  )[0];
}

/**
 * 取学期档案里标记为当前的学期。
 * @param {Array} terms 学期列表
 * @returns {Object|null} 当前学期，没有则为 null
 */
export function pickCurrentTerm(terms = []) {
  if (!Array.isArray(terms)) {
    return null;
  }
  return terms.find((term) => term?.isCurrent === 1) || null;
}

/**
 * 校验恢复的选择是否仍然有效，失效时回落到默认学期。
 * @param {Array} terms 学期列表
 * @param {{yearId: number|null, termId: number|null}} persisted 已持久化的选择
 * @returns {{yearId: number|null, termId: number|null}} 有效选择
 */
export function resolveSelection(terms = [], persisted = {}) {
  const termId = persisted?.termId ?? null;
  const matched = termId == null ? null : terms.find((term) => term.id === termId);
  if (matched) {
    return { yearId: matched.schoolYearId ?? null, termId: matched.id };
  }
  const fallback = pickDefaultTerm(terms);
  return fallback
    ? { yearId: fallback.schoolYearId ?? null, termId: fallback.id }
    : { yearId: null, termId: null };
}

/**
 * 生成持久化内容，只保留必要字段。
 * @param {{yearId: number|null, termId: number|null}} period 选择
 * @returns {{yearId: number|null, termId: number|null}} 持久化对象
 */
export function serializePeriod(period = {}) {
  return {
    yearId: period.yearId ?? null,
    termId: period.termId ?? null
  };
}
