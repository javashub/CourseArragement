/**
 * 作息网格纯函数模块。
 * 设计说明：
 * 1. 配置中心把「时间片表格」换成「星期 × 节次」网格，本模块负责在时间片数组与网格模型之间转换。
 * 2. 所有函数都不依赖 Vue，便于用 node:test 直接回归。
 * 3. 网格只是视图模型，最终仍然落回 cfg_time_slot 的 weekdayNo / periodNo / timeGroup 等字段。
 */

/** 星期标签，索引 0 对应周一。 */
const WEEKDAY_LABELS = ['周一', '周二', '周三', '周四', '周五', '周六', '周日'];

/** 时间分组到中文名的默认映射，数据库分组缺失时兜底展示。 */
const GROUP_FALLBACK_NAMES = {
  MORNING: '上午',
  AFTERNOON: '下午',
  NIGHT: '晚间',
  EVENING: '晚间'
};

/**
 * 判断时间文本是否为 HH:mm 格式。
 * @param {string} text 时间文本
 * @returns {boolean} 是否合法
 */
export function isValidTimeText(text) {
  if (typeof text !== 'string' || text.length !== 5) {
    return false;
  }
  const matched = /^([01]\d|2[0-3]):([0-5]\d)$/.exec(text);
  return Boolean(matched);
}

/**
 * 把 HH:mm 文本转成分钟数，便于比较先后。
 * @param {string} text 时间文本
 * @returns {number} 分钟数，非法时返回 -1
 */
export function toMinutes(text) {
  if (!isValidTimeText(text)) {
    return -1;
  }
  const [hour, minute] = text.split(':').map((item) => Number(item));
  return hour * 60 + minute;
}

/**
 * 根据节次位置推断所属时段分组。
 * 说明：当规则未维护分组表时，用它兜底生成分组编码，保证保存请求始终带 timeGroup。
 * @param {number} periodNo 节次序号
 * @param {number} morningPeriods 上午节数
 * @param {number} afternoonPeriods 下午节数
 * @returns {string} 分组编码
 */
export function resolvePeriodGroup(periodNo, morningPeriods, afternoonPeriods) {
  if (periodNo <= morningPeriods) {
    return 'MORNING';
  }
  if (periodNo <= morningPeriods + afternoonPeriods) {
    return 'AFTERNOON';
  }
  return 'NIGHT';
}

/**
 * 构造一格网格数据。
 * @param {number} weekdayNo 星期
 * @param {number} periodNo 节次
 * @param {Object|undefined} slot 已存时间片
 * @param {Object} rule 规则参数（用于推断分组与默认节次名）
 * @returns {Object} 网格单元格
 */
function buildCell(weekdayNo, periodNo, slot, rule) {
  const morningPeriods = Number(rule.morningPeriods ?? 0);
  const afternoonPeriods = Number(rule.afternoonPeriods ?? 0);
  if (slot) {
    return {
      weekdayNo,
      periodNo,
      slotId: slot.id ?? null,
      periodName: slot.periodName || `第${periodNo}节`,
      timeGroup: slot.timeGroup || resolvePeriodGroup(periodNo, morningPeriods, afternoonPeriods),
      startTimeText: slot.startTimeText || '',
      endTimeText: slot.endTimeText || '',
      isTeaching: slot.isTeaching ?? 1,
      isFixedBreak: slot.isFixedBreak ?? 0,
      remark: slot.remark || '',
      empty: false
    };
  }
  return {
    weekdayNo,
    periodNo,
    slotId: null,
    periodName: `第${periodNo}节`,
    timeGroup: resolvePeriodGroup(periodNo, morningPeriods, afternoonPeriods),
    startTimeText: '',
    endTimeText: '',
    isTeaching: 1,
    isFixedBreak: 0,
    remark: '',
    empty: true
  };
}

/**
 * 由时间片数组构建网格模型。
 * @param {Array} timeSlots 时间片列表
 * @param {Object} rule 规则参数：weekDays / dayPeriods / morningPeriods / afternoonPeriods
 * @returns {{weekDays: number, dayPeriods: number, days: Array, rows: Array}} 网格模型
 */
export function buildRhythmMatrix(timeSlots = [], rule = {}) {
  const weekDays = Number(rule.weekDays ?? 5);
  const dayPeriods = Number(rule.dayPeriods ?? 8);
  const slotMap = new Map();
  timeSlots.forEach((slot) => {
    slotMap.set(`${slot.weekdayNo}-${slot.periodNo}`, slot);
  });

  const days = Array.from({ length: weekDays }, (_, index) => ({
    weekdayNo: index + 1,
    label: WEEKDAY_LABELS[index] || `第${index + 1}天`
  }));

  const rows = Array.from({ length: dayPeriods }, (_, index) => {
    const periodNo = index + 1;
    return {
      periodNo,
      cells: days.map((day) =>
        buildCell(day.weekdayNo, periodNo, slotMap.get(`${day.weekdayNo}-${periodNo}`), rule)
      )
    };
  });

  return { weekDays, dayPeriods, days, rows };
}

/**
 * 修改某一格并返回新的网格模型（不修改入参）。
 * @param {Object} matrix 网格模型
 * @param {{weekdayNo: number, periodNo: number}} key 目标格
 * @param {Object} patch 要覆盖的字段
 * @returns {Object} 新网格模型
 */
export function applyCellEdit(matrix, key, patch = {}) {
  const rows = matrix.rows.map((row) => {
    if (row.periodNo !== key.periodNo) {
      return row;
    }
    return {
      ...row,
      cells: row.cells.map((cell) => {
        if (cell.weekdayNo !== key.weekdayNo) {
          return cell;
        }
        const next = { ...cell, ...patch, empty: false };
        // 标记为固定休息时自动取消可上课，反之亦然，避免出现互斥的非法组合。
        // 同一次 patch 同时带两个标记时，以「固定休息」为准。
        if (patch.isFixedBreak === 1) {
          next.isTeaching = 0;
        } else if (patch.isTeaching === 1) {
          next.isFixedBreak = 0;
        }
        return next;
      })
    };
  });
  return { ...matrix, rows };
}

/**
 * 把网格模型转成保存请求的时间片数组。
 * 说明：完全没有填时间的空格不提交，避免把未配置的时段误存成 00:00。
 * @param {Object} matrix 网格模型
 * @returns {Array} 时间片数组
 */
export function toTimeSlotPayload(matrix) {
  const items = [];
  matrix.rows.forEach((row) => {
    row.cells.forEach((cell) => {
      if (!cell.startTimeText && !cell.endTimeText) {
        return;
      }
      items.push({
        id: cell.slotId ?? undefined,
        weekdayNo: cell.weekdayNo,
        periodNo: cell.periodNo,
        periodName: cell.periodName,
        timeGroup: cell.timeGroup,
        startTimeText: cell.startTimeText,
        endTimeText: cell.endTimeText,
        isTeaching: cell.isTeaching,
        isFixedBreak: cell.isFixedBreak,
        sortNo: cell.periodNo,
        remark: cell.remark || ''
      });
    });
  });
  return items;
}

/**
 * 计算网格相对基线时间片的变化，用于底部差异条展示。
 * @param {Object} matrix 当前网格
 * @param {Array} baselineSlots 基线时间片
 * @returns {Array<{weekdayNo: number, periodNo: number, change: string, detail: string}>} 差异项
 */
export function diffAgainstBaseline(matrix, baselineSlots = []) {
  const baselineMap = new Map();
  baselineSlots.forEach((slot) => {
    baselineMap.set(`${slot.weekdayNo}-${slot.periodNo}`, slot);
  });
  const changes = [];
  matrix.rows.forEach((row) => {
    row.cells.forEach((cell) => {
      const baseline = baselineMap.get(`${cell.weekdayNo}-${cell.periodNo}`);
      const label = `第${cell.periodNo}节 · ${WEEKDAY_LABELS[cell.weekdayNo - 1] || cell.weekdayNo}`;
      if (!baseline) {
        if (cell.startTimeText && cell.endTimeText) {
          changes.push({ weekdayNo: cell.weekdayNo, periodNo: cell.periodNo, change: 'add', detail: `${label} 新增` });
        }
        return;
      }
      if (baseline.startTimeText !== cell.startTimeText || baseline.endTimeText !== cell.endTimeText) {
        changes.push({
          weekdayNo: cell.weekdayNo,
          periodNo: cell.periodNo,
          change: 'time',
          detail: `${label} ${baseline.startTimeText}-${baseline.endTimeText} → ${cell.startTimeText}-${cell.endTimeText}`
        });
        return;
      }
      if ((baseline.isFixedBreak ?? 0) !== cell.isFixedBreak) {
        changes.push({
          weekdayNo: cell.weekdayNo,
          periodNo: cell.periodNo,
          change: 'break',
          detail: `${label} ${cell.isFixedBreak === 1 ? '设为休息' : '恢复可上课'}`
        });
      }
    });
  });
  return changes;
}

/**
 * 校验网格是否可以保存。
 * @param {Object} matrix 网格模型
 * @param {Object} rule 规则参数
 * @returns {{ok: boolean, messages: string[]}} 校验结果
 */
export function validateRhythmMatrix(matrix, rule = {}) {
  const messages = [];
  let teachingCount = 0;
  matrix.rows.forEach((row) => {
    row.cells.forEach((cell) => {
      if (!cell.startTimeText && !cell.endTimeText) {
        return;
      }
      const label = `${WEEKDAY_LABELS[cell.weekdayNo - 1] || cell.weekdayNo} 第${cell.periodNo}节`;
      if (!isValidTimeText(cell.startTimeText) || !isValidTimeText(cell.endTimeText)) {
        messages.push(`${label} 时间格式应为 HH:mm`);
        return;
      }
      if (toMinutes(cell.endTimeText) <= toMinutes(cell.startTimeText)) {
        messages.push(`${label} 结束时间必须晚于开始时间`);
      }
      if (cell.isTeaching === 1 && cell.isFixedBreak === 1) {
        messages.push(`${label} 不能同时标记为可上课与休息`);
      }
      if (cell.isTeaching === 1 && cell.isFixedBreak !== 1) {
        teachingCount += 1;
      }
    });
  });
  const weekDays = Number(rule.weekDays ?? 0);
  const allowedTeaching = Number(rule.morningPeriods ?? 0) + Number(rule.afternoonPeriods ?? 0) + Number(rule.nightPeriods ?? 0);
  if (weekDays > 0 && allowedTeaching > 0) {
    const expected = weekDays * allowedTeaching;
    if (teachingCount > 0 && teachingCount > expected) {
      messages.push(`可上课时间片 ${teachingCount} 个，超过规则允许的 ${expected} 个`);
    }
  }
  return { ok: messages.length === 0, messages };
}

/**
 * 返回分组编码对应的展示名。
 * @param {string} groupCode 分组编码
 * @returns {string} 展示名
 */
export function groupDisplayName(groupCode) {
  return GROUP_FALLBACK_NAMES[groupCode] || groupCode || '未分组';
}
