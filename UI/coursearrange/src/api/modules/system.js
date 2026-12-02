import request from '@/api/request';

export function fetchCampusPage(params = {}) {
  return request.get('/campus/page', { params });
}

export function fetchCampusList() {
  return request.get('/campus/list');
}

export function fetchCampusDetail(id) {
  return request.get(`/campus/${id}`);
}

export function saveCampus(data) {
  return request.post('/campus', data);
}

export function deleteCampus(id) {
  return request.delete(`/campus/${id}`);
}

export function fetchCollegePage(params = {}) {
  return request.get('/college/page', { params });
}

export function fetchCollegeList(params = {}) {
  return request.get('/college/list', { params });
}

export function fetchCollegeDetail(id) {
  return request.get(`/college/${id}`);
}

export function saveCollege(data) {
  return request.post('/college', data);
}

export function deleteCollege(id) {
  return request.delete(`/college/${id}`);
}

export function fetchStageList(params = {}) {
  return request.get('/stage/list', { params });
}

export function fetchStageDetail(id) {
  return request.get(`/stage/${id}`);
}

export function saveStage(data) {
  return request.post('/stage', data);
}

export function deleteStage(id) {
  return request.delete(`/stage/${id}`);
}

/**
 * 分页查询行政区划字典。
 * @param {Object} params 查询参数：pageNum / pageSize / keyword（名称或代码模糊）/ regionLevel（1 省 2 市 3 区县）/ parentCode（父级代码）
 */
export function fetchRegionPage(params = {}) {
  return request.get('/organization/regions/page', { params });
}

/**
 * 查询某个行政区划的直属下级列表，供级联选择复用。
 * @param {string} parentCode 父级区划代码，省级传 '0'
 */
/**
 * 学年列表，附带学期数与任务数。
 * @returns {Promise} 学年列表
 */
export function fetchSchoolYearList() {
  return request.get('/organization/school-years');
}

/**
 * 保存学年（新增或更新）。
 * @param {Object} data 学年请求体
 * @returns {Promise} 保存后的学年
 */
export function saveSchoolYear(data) {
  if (data?.id) {
    return request.put(`/organization/school-years/${data.id}`, data);
  }
  return request.post('/organization/school-years', data);
}

/**
 * 学年汇总：按该学年全部学期聚合任务、课时与排课完成度。
 * @param {number|string} id 学年 id
 * @returns {Promise} 学年汇总
 */
export function fetchSchoolYearSummary(id) {
  return request.get(`/organization/school-years/${id}/summary`);
}

/**
 * 删除学年，仍挂有学期时后端会拒绝。
 * @param {number|string} id 学年 id
 * @returns {Promise} 删除结果
 */
export function deleteSchoolYear(id) {
  return request.delete(`/organization/school-years/${id}`);
}

/**
 * 学期列表。
 * @param {Object} params 过滤条件：schoolYearId / status
 * @returns {Promise} 学期列表
 */
export function fetchTermList(params = {}) {
  return request.get('/organization/terms', { params });
}

/**
 * 当前学期。
 * @returns {Promise} 当前学期，未设置时 data 为 null
 */
export function fetchCurrentTerm() {
  return request.get('/organization/terms/current');
}

/**
 * 保存学期（新增或更新）。
 * @param {Object} data 学期请求体
 * @returns {Promise} 保存后的学期
 */
export function saveTerm(data) {
  if (data?.id) {
    return request.put(`/organization/terms/${data.id}`, data);
  }
  return request.post('/organization/terms', data);
}

/**
 * 删除学期，当前学期或仍有任务时后端会拒绝。
 * @param {number|string} id 学期 id
 * @returns {Promise} 删除结果
 */
export function deleteTerm(id) {
  return request.delete(`/organization/terms/${id}`);
}

/**
 * 设为当前学期。
 * @param {number|string} id 学期 id
 * @returns {Promise} 设置后的学期
 */
export function setCurrentTerm(id) {
  return request.post(`/organization/terms/${id}/current`);
}

export function fetchRegionChildren(parentCode) {
  return request.get('/organization/regions/children', { params: { parentCode } });
}

/**
 * 管理员手动触发行政区划更新：从配置数据源拉取省市区三级数据并按代码增量写入。
 * @returns {Promise<{data: {inserted: number, updated: number, disabled: number, total: number, sourceUrl: string, syncedAt: string, durationMs: number}}>}
 */
export function syncRegionDivisions() {
  return request.post('/organization/regions/sync');
}

export function fetchFeatureToggles(params = {}) {
  return request.get('/config/feature-toggles', { params });
}

export function fetchScheduleConfig(params = {}) {
  return request.get('/config/schedule-rules/active', { params });
}

export function saveScheduleConfig(data) {
  if (data?.id) {
    return request.put(`/config/schedule-rules/${data.id}`, data);
  }
  return request.post('/config/schedule-rules', data);
}

export function saveFeatureToggles(data) {
  return request.put('/config/feature-toggles', data);
}

export function saveTimeSlots(data) {
  return request.put(`/config/schedule-rules/${data.scheduleRuleId}/time-slots`, data);
}

/**
 * 查询规则档案列表，供配置中心渲染档案卡。
 * @param {Object} params 作用域过滤：campusId / collegeId / stageId / termId
 * @returns {Promise} 档案列表
 */
export function fetchScheduleRuleList(params = {}) {
  return request.get('/config/schedule-rules', { params });
}

/**
 * 查询合并后的生效配置（含每项来源层级）。
 * @param {Object} params 作用域查询条件
 * @returns {Promise} 生效规则、时间片与开关
 */
export function fetchEffectiveScheduleConfig(params = {}) {
  return request.get('/config/effective', { params });
}

/**
 * 查询指定规则的时间片。
 * @param {number|string} scheduleRuleId 规则 id
 * @returns {Promise} 时间片列表
 */
export function fetchRuleTimeSlots(scheduleRuleId) {
  return request.get('/config/time-slots', { params: { scheduleRuleId } });
}

/**
 * 删除规则档案，后端会校验默认与任务引用。
 * @param {number|string} id 规则 id
 * @returns {Promise} 删除结果
 */
export function deleteScheduleRule(id) {
  return request.delete(`/config/schedule-rules/${id}`);
}

/**
 * 查询规则的时段分组。
 * @param {number|string} scheduleRuleId 规则 id
 * @returns {Promise} 分组列表
 */
export function fetchTimeSlotGroups(scheduleRuleId) {
  return request.get(`/config/schedule-rules/${scheduleRuleId}/time-slot-groups`);
}

/**
 * 保存规则的时段分组。
 * @param {number|string} scheduleRuleId 规则 id
 * @param {Object} data 分组请求体
 * @returns {Promise} 保存后的分组
 */
export function saveTimeSlotGroups(scheduleRuleId, data) {
  return request.put(`/config/schedule-rules/${scheduleRuleId}/time-slot-groups`, data);
}

export function fetchDictTypes() {
  return request.get('/dict/types');
}
