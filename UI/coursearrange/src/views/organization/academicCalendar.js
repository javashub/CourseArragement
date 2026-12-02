/**
 * 学年学期纯函数模块。
 * 设计说明：
 * 1. 学期文本标识、周进度、周历都只依赖日期与周数，不依赖 Vue，便于 node:test 回归。
 * 2. 学期文本是任务、配置与课表匹配学期的唯一口径，必须可重复计算。
 */

/** 学期序号到后缀的映射：第一学期=1，第二学期=2，暑期=S。 */
const TERM_SUFFIX_RULES = [
  { keyword: '第一学期', suffix: '1' },
  { keyword: '第二学期', suffix: '2' },
  { keyword: '暑期', suffix: 'S' }
];

/**
 * 把日期文本解析为本地 Date，非法时返回 null。
 * @param {string|Date} value 日期
 * @returns {Date|null} 日期对象
 */
function parseDate(value) {
  if (value instanceof Date) {
    return Number.isNaN(value.getTime()) ? null : value;
  }
  if (typeof value !== 'string' || !value.trim()) {
    return null;
  }
  const normalized = value.length > 10 ? value.slice(0, 10) : value;
  const date = new Date(`${normalized}T00:00:00`);
  return Number.isNaN(date.getTime()) ? null : date;
}

/**
 * 生成学期文本标识，例如「2025-2026学年」+「第一学期」→ 2025-2026-1。
 * @param {string} yearName 学年名称
 * @param {string} termName 学期名称
 * @returns {string} 学期文本标识，无法推导时返回空串
 */
export function buildSemesterText(yearName, termName) {
  if (typeof yearName !== 'string' || typeof termName !== 'string') {
    return '';
  }
  const prefix = yearName.replace('学年', '').trim();
  if (!prefix) {
    return '';
  }
  const matched = TERM_SUFFIX_RULES.find((rule) => termName.includes(rule.keyword));
  return matched ? `${prefix}-${matched.suffix}` : '';
}

/**
 * 在学年下推荐下一个学期文本标识：取已有数字后缀的最大值 + 1。
 * 说明：学期文本必须唯一，靠「第一/第二学期」关键字推导会撞车，这里按顺序递增。
 * @param {string} yearName 学年名称
 * @param {Array<{semesterText: string}>} existingTerms 该学年已有学期
 * @returns {string} 推荐的学期文本，无法推导时返回空串
 */
export function suggestSemesterText(yearName, existingTerms = []) {
  if (typeof yearName !== 'string' || !yearName.trim()) {
    return '';
  }
  const prefix = yearName.replace('学年', '').trim();
  const used = (Array.isArray(existingTerms) ? existingTerms : [])
    .map((item) => String(item?.semesterText || ''))
    .filter((text) => text.startsWith(`${prefix}-`))
    .map((text) => Number(text.slice(prefix.length + 1)))
    .filter((number) => Number.isInteger(number) && number > 0);
  const next = used.length ? Math.max(...used) + 1 : 1;
  return `${prefix}-${next}`;
}

/**
 * 计算学期进度：是否未开始 / 进行中 / 已结束，当前第几周。
 * @param {{startDate: string, endDate: string, weekCount: number}} term 学期
 * @param {Date|string} today 参照日期，默认今天
 * @returns {{state: string, currentWeek: number|null, completedWeeks: number, totalWeeks: number, percent: number}} 进度
 *          currentWeek 仅在学期进行中非空；completedWeeks 表示已过周数（已结束等于总周数）
 */
export function calculateTermProgress(term = {}, today = new Date()) {
  const start = parseDate(term.startDate);
  const end = parseDate(term.endDate);
  const totalWeeks = Number(term.weekCount ?? 0) || 0;
  const now = parseDate(today) || new Date();
  if (!start || !end || totalWeeks <= 0) {
    return { state: 'unknown', currentWeek: null, completedWeeks: 0, totalWeeks, percent: 0 };
  }
  if (now < start) {
    // 未开学没有「当前周」，避免把第 1 周误标成当前周
    return { state: 'upcoming', currentWeek: null, completedWeeks: 0, totalWeeks, percent: 0 };
  }
  if (now > end) {
    // 已结束同样没有「当前周」，completedWeeks 仅用于展示「共 N 周」
    return { state: 'finished', currentWeek: null, completedWeeks: totalWeeks, totalWeeks, percent: 100 };
  }
  const days = Math.floor((now - start) / (24 * 60 * 60 * 1000));
  const currentWeek = Math.min(Math.floor(days / 7) + 1, totalWeeks);
  return {
    state: 'ongoing',
    currentWeek,
    completedWeeks: Math.max(0, currentWeek - 1),
    totalWeeks,
    percent: Math.round((currentWeek / totalWeeks) * 100)
  };
}

/**
 * 校验学期日期与周数。
 * @param {{startDate: string, endDate: string, weekCount: number}} term 学期
 * @returns {{ok: boolean, messages: string[]}} 校验结果
 */
export function validateTermDates(term = {}) {
  const messages = [];
  const start = parseDate(term.startDate);
  const end = parseDate(term.endDate);
  const weekCount = Number(term.weekCount);
  if (!start || !end) {
    messages.push('学期起止日期不能为空');
    return { ok: false, messages };
  }
  if (end <= start) {
    messages.push('结束日期必须晚于开始日期');
  }
  if (!Number.isInteger(weekCount) || weekCount <= 0) {
    messages.push('总周数必须是大于 0 的整数');
  }
  if (messages.length === 0) {
    // 周数与日期跨度做一次软校验：偏差超过 2 周给出提示，避免明显填错
    const days = Math.round((end - start) / (24 * 60 * 60 * 1000));
    const weeksByDate = Math.ceil(days / 7);
    if (Math.abs(weeksByDate - weekCount) > 2) {
      messages.push(`日期跨度约 ${weeksByDate} 周，与填写的 ${weekCount} 周不一致，请确认`);
    }
  }
  return { ok: messages.length === 0, messages };
}

/**
 * 生成周历条：只有学期进行中才标记当前周与已过周次。
 * @param {number} weekCount 总周数
 * @param {number|null} currentWeek 当前周，未开学或已结束为 null
 * @param {string} termState 学期状态：ongoing / finished / upcoming / unknown
 * @returns {Array<{week: number, state: string}>} 周次列表
 */
export function buildWeekStrip(weekCount, currentWeek, termState = 'ongoing') {
  const total = Number(weekCount) || 0;
  if (total <= 0) {
    return [];
  }
  const current = Number(currentWeek) || 0;
  const highlightCurrent = termState === 'ongoing' && current > 0;
  const allPast = termState === 'finished';
  return Array.from({ length: total }, (_, index) => {
    const week = index + 1;
    let state = allPast ? 'past' : 'future';
    if (highlightCurrent) {
      if (week < current) {
        state = 'past';
      } else if (week === current) {
        state = 'current';
      }
    }
    return { week, state };
  });
}

/**
 * 格式化百分比：空值显示 --，其余取整后加百分号。
 * @param {number|null|undefined} value 百分比
 * @returns {string} 展示文本
 */
export function formatRate(value) {
  if (value === null || value === undefined || value === '' || Number.isNaN(Number(value))) {
    return '--';
  }
  return `${Math.round(Number(value))}%`;
}

/**
 * 整理学年汇总，供页面直接渲染 KPI。
 * 说明：排课率以任务数为分母，剩余待排数为两者差值，负值归零。
 * @param {Object} summary 后端汇总
 * @returns {Object} 页面使用的汇总
 */
export function summarizeYear(summary = {}) {
  const taskCount = Number(summary.taskCount ?? 0);
  const scheduledTaskCount = Number(summary.scheduledTaskCount ?? 0);
  return {
    termCount: Number(summary.termCount ?? 0),
    inactiveTermCount: Number(summary.inactiveTermCount ?? 0),
    taskCount,
    totalHours: Number(summary.totalHours ?? 0),
    scheduledTaskCount,
    runCount: Number(summary.runCount ?? 0),
    adjustCount: Number(summary.adjustCount ?? 0),
    scheduleRate: formatRate(summary.scheduleRate ?? 0),
    remainingTaskCount: Math.max(0, taskCount - scheduledTaskCount),
    empty: taskCount === 0
  };
}

/**
 * 状态文案，供列表与详情复用。
 * @param {string} state 状态
 * @returns {string} 文案
 */
export function termStateLabel(state) {
  const map = {
    upcoming: '未开始',
    ongoing: '进行中',
    finished: '已结束',
    unknown: '待完善'
  };
  return map[state] || '待完善';
}
