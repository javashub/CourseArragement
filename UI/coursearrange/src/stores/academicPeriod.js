import { defineStore } from 'pinia';
import { fetchTermList } from '@/api/modules/system';
import { getStorage, setStorage } from '@/utils/storage';
import {
  buildTermOptions,
  buildYearOptions,
  pickCurrentTerm,
  pickDefaultTerm,
  resolveSelection,
  serializePeriod
} from './academicPeriodModel';

/** 学年学期选择在本地的存储键。 */
export const ACADEMIC_PERIOD_KEY = 'course-arrange-academic-period';

/**
 * 全局学年学期 store。
 * 说明：
 * 1. 各页面默认使用这里的学期，页内切换会写回，保证任务、课表、看板口径一致。
 * 2. 学期列表来自学期档案，停用学期不进入选项。
 */
export const useAcademicPeriodStore = defineStore('academicPeriod', {
  state: () => ({
    yearId: null,
    termId: null,
    terms: [],
    loaded: false
  }),
  getters: {
    /** 学年选项。 */
    yearOptions: (state) => buildYearOptions(state.terms),
    /** 当前学年下的学期选项。 */
    termOptions: (state) => buildTermOptions(state.terms, state.yearId),
    /** 当前选中的学期。 */
    currentTerm: (state) => state.terms.find((term) => term.id === state.termId) || null,
    /** 学期档案是否设置了当前学期。 */
    hasCurrentTerm: (state) => state.terms.some((term) => term.isCurrent === 1),
    /** 当前学期文本，供页面标题使用。 */
    currentSemesterText() {
      return this.currentTerm?.semesterText || '';
    }
  },
  actions: {
    /**
     * 拉取学期档案并恢复上次选择。
     * @param {boolean} force 是否强制重新拉取
     */
    async loadOptions(force = false) {
      if (this.loaded && !force) {
        return;
      }
      const response = await fetchTermList({ status: 1 });
      this.terms = response.data || [];
      this.loaded = true;
      const selection = resolveSelection(this.terms, getStorage(ACADEMIC_PERIOD_KEY, {}));
      this.yearId = selection.yearId;
      this.termId = selection.termId;
      this.persist();
    },
    /**
     * 切换学期，学年随之同步。
     * @param {number|null} termId 学期 id
     */
    setTerm(termId) {
      const term = this.terms.find((item) => item.id === termId) || null;
      this.termId = term ? term.id : null;
      this.yearId = term ? term.schoolYearId : this.yearId;
      this.persist();
    },
    /**
     * 对齐到学期档案里的当前学期。
     * 说明：用户主动「设为当前学期」后调用，让顶栏与世界状态一致；没有当前学期时保持原选择。
     * @returns {boolean} 是否成功对齐
     */
    selectCurrentTerm() {
      const current = pickCurrentTerm(this.terms);
      if (!current) {
        return false;
      }
      this.setTerm(current.id);
      return true;
    },
    /**
     * 切换学年：优先保留该学年下的当前学期。
     * @param {number|null} yearId 学年 id
     */
    setYear(yearId) {
      this.yearId = yearId;
      const options = buildTermOptions(this.terms, yearId);
      if (!options.some((term) => term.id === this.termId)) {
        const fallback = pickDefaultTerm(options);
        this.termId = fallback ? fallback.id : null;
      }
      this.persist();
    },
    /** 写入本地存储。 */
    persist() {
      setStorage(ACADEMIC_PERIOD_KEY, serializePeriod({ yearId: this.yearId, termId: this.termId }));
    }
  }
});
