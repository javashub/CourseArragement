<template>
  <section v-loading="loading" class="config-shell">
    <PageHeader
      title="系统配置"
      description="按「规则档案」维护不同学段与教学模式的作息。未覆盖的配置自动继承全局，改动只落在当前档案。"
    >
      <template #actions>
        <el-button class="ghost-action" @click="reloadAll">重新加载</el-button>
        <el-button class="soft-action" type="primary" plain @click="generateTemplate">按规则重建模板</el-button>
        <el-button class="primary-action" type="primary" :loading="saving" @click="saveAll">保存当前档案</el-button>
      </template>
    </PageHeader>

    <!-- 作用域：决定档案列表与开关生效来源，切空即回到全局 -->
    <div class="scope-bar">
      <span class="scope-bar__label">配置作用域</span>
      <el-select
        v-model="scope.campusId"
        clearable
        placeholder="全部校区"
        class="scope-bar__select"
        @change="handleScopeChange"
      >
        <el-option v-for="item in campuses" :key="item.id" :label="item.campusName" :value="item.id" />
      </el-select>
      <el-select
        v-model="scope.collegeId"
        clearable
        placeholder="全部学院"
        class="scope-bar__select"
        @change="handleScopeChange"
      >
        <el-option v-for="item in colleges" :key="item.id" :label="item.collegeName" :value="item.id" />
      </el-select>
      <el-select
        v-model="scope.stageId"
        clearable
        placeholder="全部学段"
        class="scope-bar__select"
        @change="handleScopeChange"
      >
        <el-option v-for="item in stages" :key="item.id" :label="item.stageName" :value="item.id" />
      </el-select>
      <el-select
        v-model="scope.termId"
        clearable
        placeholder="全部学期"
        class="scope-bar__select"
        @change="handleScopeChange"
      >
        <el-option
          v-for="item in terms"
          :key="item.id"
          :label="item.semesterText"
          :value="item.id"
        />
      </el-select>
      <span class="scope-bar__inherit">
        <i class="scope-bar__dot"></i>
        生效来源：<b>{{ resolvedScopeText }}</b>
      </span>
    </div>

    <ConfigRuleProfiles
      :profiles="profiles"
      :active-id="activeRuleId"
      :scope-label-resolver="resolveScopeLabel"
      @select="selectProfile"
      @create="openCreateDialog"
      @copy="openCopyDialog"
      @set-default="handleSetDefault"
      @remove="handleRemoveProfile"
    />

    <div v-if="!profiles.length" class="config-empty">
      <el-empty description="还没有规则档案，先新建一套再调整作息" />
    </div>

    <div v-else class="config-body">
      <ScheduleRhythmGrid :matrix="matrix" :groups="groups" @edit-cell="handleCellEdit" @bulk-apply="handleBulkApply" />

      <!-- 侧栏用页签切换「参数 / 开关」：两类配置项都较多，平分高度会互相挤压 -->
      <aside class="config-side">
        <div class="side-switch">
          <button type="button" :class="{ 'side-switch--on': sideTab === 'rule' }" @click="sideTab = 'rule'">
            档案参数
          </button>
          <button type="button" :class="{ 'side-switch--on': sideTab === 'toggle' }" @click="sideTab = 'toggle'">
            功能开关
            <b>{{ toggles.length }}</b>
            <i v-if="dirtyToggleCodes.length" class="side-switch__dot"></i>
          </button>
        </div>
        <ConfigRulePanel v-if="sideTab === 'rule'" :rule="ruleForm" :scope-text="activeScopeLabel" @update="handleRuleUpdate" />
        <ConfigToggleGrid
          v-else
          :toggles="toggles"
          :dirty-codes="dirtyToggleCodes"
          @change="handleToggleChange"
        />
      </aside>
    </div>

    <ConfigDiffBar :changes="changes" :scope-text="diffScopeText" />

    <!-- 新建 / 复制档案：只收集名称与编码，作用域沿用顶部选择 -->
    <el-dialog v-model="dialogVisible" :title="dialogMode === 'copy' ? '复制规则档案' : '新建规则档案'" width="520px" append-to-body class="compact-form">
      <el-form label-position="top">
        <div class="form-grid compact-form-grid--two">
          <el-form-item label="规则名称">
            <el-input v-model="dialogForm.ruleName" placeholder="例如 高中部 · 六天制" />
          </el-form-item>
          <el-form-item label="规则编码">
            <el-input v-model="dialogForm.ruleCode" placeholder="例如 RULE_STAGE_SENIOR" />
          </el-form-item>
        </div>
        <el-form-item label="作用域">
          <el-input :model-value="dialogScopeText" disabled />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="dialogSubmitting" @click="submitDialog">创建</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import PageHeader from '@/components/PageHeader.vue';
import { useAcademicPeriodStore } from '@/stores/academicPeriod';
import {
  deleteScheduleRule,
  fetchCampusList,
  fetchCollegeList,
  fetchEffectiveScheduleConfig,
  fetchRuleTimeSlots,
  fetchScheduleRuleList,
  fetchStageList,
  fetchTermList,
  fetchTimeSlotGroups,
  saveFeatureToggles,
  saveScheduleConfig,
  saveTimeSlots
} from '@/api/modules/system';
import ConfigDiffBar from './config/ConfigDiffBar.vue';
import ConfigRulePanel from './config/ConfigRulePanel.vue';
import ConfigRuleProfiles from './config/ConfigRuleProfiles.vue';
import ConfigToggleGrid from './config/ConfigToggleGrid.vue';
import ScheduleRhythmGrid from './config/ScheduleRhythmGrid.vue';
import {
  applyCellEdit,
  buildRhythmMatrix,
  diffAgainstBaseline,
  toTimeSlotPayload,
  validateRhythmMatrix
} from './config/scheduleRhythm.js';
import { buildTimeSlotTemplate, createDefaultRuleFormData } from './systemConfigHelpers.js';

const loading = ref(false);
const saving = ref(false);
const dialogVisible = ref(false);
const dialogMode = ref('create');
const dialogSubmitting = ref(false);

const campuses = ref([]);
const colleges = ref([]);
const stages = ref([]);
const terms = ref([]);
// 顶栏学年学期切换器：配置页作用域默认跟随其学期
const periodStore = useAcademicPeriodStore();
const profiles = ref([]);
const groups = ref([]);
const activeRuleId = ref(null);

const scope = reactive({
  campusId: null,
  collegeId: null,
  stageId: null,
  termId: null
});

const ruleForm = reactive(createDefaultRuleFormData());
const baselineSlots = ref([]);
const matrix = ref(buildRhythmMatrix([], ruleForm));
const toggles = ref([]);
const dirtyToggleCodes = ref([]);
// 侧栏页签：参数与开关项都较多，分开显示比上下堆叠更易读
const sideTab = ref('rule');
const resolvedScope = ref('GLOBAL');

const dialogForm = reactive({ ruleCode: '', ruleName: '' });
// 复制档案时记录来源，避免用名称反查（名称允许重复修改）
const copySource = ref(null);

/** 当前档案的作用域展示文本。 */
const activeScopeLabel = computed(() => {
  const active = profiles.value.find((item) => item.id === activeRuleId.value);
  return active ? resolveScopeLabel(active) : '全局默认';
});

/** 继承解析得到的生效层级。 */
const resolvedScopeText = computed(() => {
  const map = {
    GLOBAL: '全局默认',
    CAMPUS: '校区覆盖',
    COLLEGE: '学院覆盖',
    STAGE: '学段覆盖',
    TERM: '学期覆盖'
  };
  return map[resolvedScope.value] || '全局默认';
});

/** 差异条右侧的保存范围说明。 */
const diffScopeText = computed(() => `保存范围：${activeScopeLabel.value}`);

/** 新建 / 复制弹窗中的作用域文本。 */
const dialogScopeText = computed(() => {
  const labels = [];
  if (scope.campusId) {
    labels.push(campuses.value.find((item) => item.id === scope.campusId)?.campusName);
  }
  if (scope.collegeId) {
    labels.push(colleges.value.find((item) => item.id === scope.collegeId)?.collegeName);
  }
  if (scope.stageId) {
    labels.push(stages.value.find((item) => item.id === scope.stageId)?.stageName);
  }
  return labels.filter(Boolean).join(' / ') || '全局（不限定校区、学院、学段）';
});

/** 网格相对上次保存的差异。 */
const changes = computed(() => diffAgainstBaseline(matrix.value, baselineSlots.value));

/**
 * 把档案组装成作用域展示文本。
 * @param {Object} profile 档案
 * @returns {string} 展示文本
 */
function resolveScopeLabel(profile) {
  const labels = [];
  if (profile.campusId) {
    labels.push(campuses.value.find((item) => item.id === profile.campusId)?.campusName || `校区#${profile.campusId}`);
  }
  if (profile.collegeId) {
    labels.push(colleges.value.find((item) => item.id === profile.collegeId)?.collegeName || `学院#${profile.collegeId}`);
  }
  if (profile.stageId) {
    labels.push(stages.value.find((item) => item.id === profile.stageId)?.stageName || `学段#${profile.stageId}`);
  }
  return labels.filter(Boolean).join(' / ') || '全局';
}

/** 当前作用域查询参数。 */
function scopeParams() {
  return {
    campusId: scope.campusId ?? undefined,
    collegeId: scope.collegeId ?? undefined,
    stageId: scope.stageId ?? undefined,
    termId: scope.termId ?? undefined
  };
}

async function loadScopeOptions() {
  const [campusRes, stageRes, termRes] = await Promise.all([
    fetchCampusList(),
    fetchStageList(),
    fetchTermList({ status: 1 })
  ]);
  campuses.value = campusRes.data || [];
  stages.value = stageRes.data || [];
  terms.value = termRes.data || [];
  // 未手动选择时跟随顶栏学期，保证默认落在当前教学期
  if (!scope.termId) {
    scope.termId = periodStore.termId ?? null;
  }
  await loadCollegeOptions();
}

async function loadCollegeOptions() {
  const response = await fetchCollegeList({ campusId: scope.campusId ?? undefined });
  colleges.value = response.data || [];
  if (scope.collegeId && !colleges.value.some((item) => item.id === scope.collegeId)) {
    scope.collegeId = null;
  }
}

/**
 * 拉取档案列表，并尽量保持当前选中项。
 */
async function loadProfiles() {
  const response = await fetchScheduleRuleList(scopeParams());
  profiles.value = response.data || [];
  const stillExists = profiles.value.some((item) => item.id === activeRuleId.value);
  if (!stillExists) {
    const preferred = profiles.value.find((item) => item.isDefault === 1) || profiles.value[0];
    activeRuleId.value = preferred ? preferred.id : null;
  }
  if (activeRuleId.value) {
    await loadRuleDetail(activeRuleId.value);
  } else {
    resetDetail();
  }
}

/**
 * 读取某条档案的规则、时间片、分组与生效开关。
 * @param {number|string} ruleId 规则 id
 */
async function loadRuleDetail(ruleId) {
  const profile = profiles.value.find((item) => item.id === ruleId);
  Object.assign(ruleForm, createDefaultRuleFormData(), profile || {});

  const [slotRes, groupRes, effectiveRes] = await Promise.all([
    fetchRuleTimeSlots(ruleId),
    fetchTimeSlotGroups(ruleId),
    fetchEffectiveScheduleConfig({
      campusId: profile?.campusId ?? scope.campusId ?? undefined,
      collegeId: profile?.collegeId ?? scope.collegeId ?? undefined,
      stageId: profile?.stageId ?? scope.stageId ?? undefined,
      termId: scope.termId ?? undefined
    })
  ]);

  // /config/time-slots 返回聚合对象，时间片在 timeSlots 字段里
  baselineSlots.value = slotRes.data?.timeSlots || [];
  groups.value = groupRes.data || [];
  matrix.value = buildRhythmMatrix(baselineSlots.value, ruleForm);

  const effective = effectiveRes.data || {};
  resolvedScope.value = effective.resolvedScope || 'GLOBAL';
  toggles.value = (effective.featureToggles || []).map((item) => ({ ...item }));
  dirtyToggleCodes.value = [];
}

function resetDetail() {
  Object.assign(ruleForm, createDefaultRuleFormData());
  baselineSlots.value = [];
  groups.value = [];
  matrix.value = buildRhythmMatrix([], ruleForm);
  toggles.value = [];
  dirtyToggleCodes.value = [];
}

async function reloadAll() {
  loading.value = true;
  try {
    await loadProfiles();
  } finally {
    loading.value = false;
  }
}

async function handleScopeChange() {
  await loadCollegeOptions();
  loading.value = true;
  try {
    await loadProfiles();
  } finally {
    loading.value = false;
  }
}

/**
 * 选中档案后加载其详情。
 * @param {Object} profile 档案
 */
async function selectProfile(profile) {
  if (profile.id === activeRuleId.value) {
    return;
  }
  activeRuleId.value = profile.id;
  loading.value = true;
  try {
    await loadRuleDetail(profile.id);
  } finally {
    loading.value = false;
  }
}

/**
 * 规则参数变更：重建网格但保留已编辑的格子。
 * @param {{field: string, value: *}} payload 变更
 */
function handleRuleUpdate({ field, value }) {
  // 网格重建交给下面的 watch 统一处理，避免同一次修改重建两次。
  ruleForm[field] = value;
}

/**
 * 单格编辑：时间、分组或休息标记。
 * @param {{weekdayNo: number, periodNo: number}} key 目标格
 * @param {Object} patch 变更字段
 */
function handleCellEdit(key, patch) {
  matrix.value = applyCellEdit(matrix.value, key, patch);
}

/**
 * 整行刷时段：把同一节次铺到整周。
 * @param {{periodNo: number, patch: Object}} payload 行变更
 */
function handleBulkApply({ periodNo, patch }) {
  let next = matrix.value;
  matrix.value.days.forEach((day) => {
    next = applyCellEdit(next, { weekdayNo: day.weekdayNo, periodNo }, patch);
  });
  matrix.value = next;
}

/**
 * 切换开关：只记录改动编码，未改动的继续保持继承。
 * @param {Object} item 开关项
 * @param {string} value 'true' / 'false'
 */
function handleToggleChange(item, value) {
  item.toggleValue = value;
  item.inherited = false;
  item.source = profileScopeLevel();
  if (!dirtyToggleCodes.value.includes(item.toggleCode)) {
    dirtyToggleCodes.value = [...dirtyToggleCodes.value, item.toggleCode];
  }
}

function profileScopeLevel() {
  if (scope.stageId) {
    return 'STAGE';
  }
  if (scope.collegeId) {
    return 'COLLEGE';
  }
  if (scope.campusId) {
    return 'CAMPUS';
  }
  return 'GLOBAL';
}

function openCreateDialog() {
  dialogMode.value = 'create';
  copySource.value = null;
  dialogForm.ruleCode = buildRuleCode();
  dialogForm.ruleName = `${dialogScopeText.value}排课规则`;
  dialogVisible.value = true;
}

/**
 * 复制档案：沿用当前档案参数，只改名称与编码。
 * @param {Object} profile 被复制的档案
 */
function openCopyDialog(profile) {
  dialogMode.value = 'copy';
  copySource.value = profile;
  dialogForm.ruleCode = `${profile.ruleCode}_COPY`;
  dialogForm.ruleName = `${profile.ruleName} 副本`;
  dialogVisible.value = true;
}

function buildRuleCode() {
  const segments = ['RULE'];
  if (scope.campusId) {
    segments.push(`CAMPUS_${scope.campusId}`);
  }
  if (scope.collegeId) {
    segments.push(`COLLEGE_${scope.collegeId}`);
  }
  if (scope.stageId) {
    segments.push(`STAGE_${scope.stageId}`);
  }
  if (segments.length === 1) {
    segments.push('GLOBAL');
  }
  segments.push(String(Date.now()).slice(-4));
  return segments.join('_');
}

async function submitDialog() {
  if (!dialogForm.ruleCode || !dialogForm.ruleName) {
    ElMessage.warning('规则名称与编码不能为空');
    return;
  }
  dialogSubmitting.value = true;
  try {
    const base = dialogMode.value === 'copy' ? copySource.value : null;
    const payload = {
      ...(base ? toRulePayload(base, { id: undefined }) : {}),
      ruleCode: dialogForm.ruleCode,
      ruleName: dialogForm.ruleName,
      campusId: scope.campusId ?? null,
      collegeId: scope.collegeId ?? null,
      stageId: scope.stageId ?? null,
      termId: scope.termId ?? null,
      isDefault: profiles.value.length === 0 ? 1 : 0,
      status: 1,
      weekDays: base?.weekDays ?? 5,
      dayPeriods: base?.dayPeriods ?? 8,
      morningPeriods: base?.morningPeriods ?? 5,
      afternoonPeriods: base?.afternoonPeriods ?? 3,
      nightPeriods: base?.nightPeriods ?? 0,
      allowWeekend: base?.allowWeekend ?? 0,
      defaultContinuousLimit: base?.defaultContinuousLimit ?? 2
    };
    const response = await saveScheduleConfig(payload);
    const created = response.data || {};
    dialogVisible.value = false;
    ElMessage.success('规则档案已创建');
    await loadProfiles();
    if (created.id) {
      activeRuleId.value = created.id;
      await loadRuleDetail(created.id);
    }
  } finally {
    dialogSubmitting.value = false;
  }
}

/**
 * 把档案 / 表单整理成规则保存请求。
 * 说明：只剔除 VO 展示字段，保留 id 供更新使用。
 * @param {Object} source 档案或表单
 * @param {Object} overrides 覆盖字段
 * @returns {Object} 规则保存请求体
 */
function toRulePayload(source, overrides = {}) {
  // 显式构造请求字段，避免把 VO 的展示字段（作用域类型、时间片数量、更新时间）回传后端。
  return {
    id: source.id,
    ruleCode: source.ruleCode,
    ruleName: source.ruleName,
    campusId: source.campusId ?? null,
    collegeId: source.collegeId ?? null,
    stageId: source.stageId ?? null,
    termId: source.termId ?? null,
    weekDays: source.weekDays,
    dayPeriods: source.dayPeriods,
    morningPeriods: source.morningPeriods,
    afternoonPeriods: source.afternoonPeriods,
    nightPeriods: source.nightPeriods,
    allowWeekend: source.allowWeekend,
    defaultContinuousLimit: source.defaultContinuousLimit,
    status: source.status ?? 1,
    isDefault: source.isDefault ?? 0,
    remark: source.remark || '',
    ...overrides
  };
}

async function handleSetDefault(profile) {
  await saveScheduleConfig(toRulePayload(profile, { isDefault: 1, status: 1 }));
  ElMessage.success(`已将「${profile.ruleName}」设为默认`);
  await loadProfiles();
}

async function handleRemoveProfile(profile) {
  await ElMessageBox.confirm(`确认删除规则档案「${profile.ruleName}」吗？`, '删除确认', { type: 'warning' });
  await deleteScheduleRule(profile.id);
  ElMessage.success('规则档案已删除');
  if (activeRuleId.value === profile.id) {
    activeRuleId.value = null;
  }
  await loadProfiles();
}

/**
 * 保存：先落规则，再落时间片与本次改动的开关。
 */
async function saveAll() {
  if (!activeRuleId.value) {
    ElMessage.warning('请先选择或新建一条规则档案');
    return;
  }
  const validation = validateRhythmMatrix(matrix.value, ruleForm);
  if (!validation.ok) {
    ElMessage.warning(validation.messages[0]);
    return;
  }
  const payloadSlots = toTimeSlotPayload(matrix.value);
  if (payloadSlots.length === 0) {
    ElMessage.warning('作息网格里还没有可保存的时间片');
    return;
  }

  saving.value = true;
  try {
    const ruleResponse = await saveScheduleConfig({
      ...toRulePayload(ruleForm),
      id: activeRuleId.value,
      campusId: ruleForm.campusId ?? scope.campusId ?? null,
      collegeId: ruleForm.collegeId ?? scope.collegeId ?? null,
      stageId: ruleForm.stageId ?? scope.stageId ?? null,
      termId: ruleForm.termId ?? scope.termId ?? null
    });
    const savedRule = ruleResponse.data || ruleForm;

    await saveTimeSlots({
      scheduleRuleId: savedRule.id || activeRuleId.value,
      items: payloadSlots
    });

    if (dirtyToggleCodes.value.length > 0) {
      const items = toggles.value
        .filter((item) => dirtyToggleCodes.value.includes(item.toggleCode))
        .map((item) => ({
          toggleCode: item.toggleCode,
          toggleName: item.toggleName,
          toggleValue: item.toggleValue,
          valueType: item.valueType || 'BOOLEAN',
          status: 1,
          campusId: ruleForm.campusId ?? scope.campusId ?? null,
          collegeId: ruleForm.collegeId ?? scope.collegeId ?? null,
          stageId: ruleForm.stageId ?? scope.stageId ?? null,
          termId: ruleForm.termId ?? scope.termId ?? null
        }));
      await saveFeatureToggles({ items });
    }

    ElMessage.success('配置已保存');
    await loadProfiles();
  } finally {
    saving.value = false;
  }
}

/** 依据规则生成默认时间片模板，替换当前网格。 */
function generateTemplate() {
  const templateSlots = buildTimeSlotTemplate(ruleForm);
  matrix.value = buildRhythmMatrix(templateSlots, ruleForm);
  ElMessage.info(`已按规则生成 ${templateSlots.length} 个时间片，保存后生效`);
}

watch(
  () => [ruleForm.weekDays, ruleForm.dayPeriods, ruleForm.morningPeriods, ruleForm.afternoonPeriods, ruleForm.nightPeriods],
  () => {
    // 参数变化时网格尺寸可能变化，按当前已编辑内容重建，避免丢失未保存改动。
    const currentSlots = toTimeSlotPayload(matrix.value);
    matrix.value = buildRhythmMatrix(currentSlots, ruleForm);
  }
);

onMounted(async () => {
  loading.value = true;
  try {
    await loadScopeOptions();
    await loadProfiles();
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.config-shell {
  display: flex;
  flex-direction: column;
  gap: 10px;
  /* 固定在一屏内：主体内部滚动，页面本身不出现纵向滚动条 */
  height: 100%;
  min-height: 0;
}

.scope-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
}

.scope-bar__label {
  color: var(--muted);
  font-size: 11.5px;
  white-space: nowrap;
}

.scope-bar__select {
  width: 168px;
}

.scope-bar__inherit {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-left: auto;
  padding: 3px 9px;
  border-radius: 999px;
  background: var(--surface-2);
  color: var(--muted-2);
  font-size: 11px;
}

.scope-bar__dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--teal);
}

.config-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 336px;
  /* 行高锁死为容器高度，避免右侧内容把整行撑高、压出视口 */
  grid-template-rows: minmax(0, 1fr);
  gap: 12px;
  /* 主体占满剩余高度，侧栏在自身范围内滚动，避免撑出整页 */
  flex: 1;
  min-height: 0;
}

.config-body > * {
  min-height: 0;
}

.config-side {
  display: flex;
  flex-direction: column;
  gap: 8px;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.side-switch {
  display: flex;
  gap: 3px;
  padding: 3px;
  border: 1px solid var(--line);
  border-radius: var(--radius-control);
  background: var(--surface-2);
}

.side-switch button {
  display: inline-flex;
  flex: 1;
  align-items: center;
  justify-content: center;
  gap: 4px;
  height: 26px;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: var(--muted);
  font-family: inherit;
  font-size: 12px;
  cursor: pointer;
}

.side-switch button b {
  color: var(--muted-3);
  font-size: 10.5px;
  font-weight: 600;
}

.side-switch--on {
  background: var(--surface);
  color: var(--brand) !important;
  font-weight: 600;
  box-shadow: 0 1px 3px rgb(17 34 68 / 10%);
}

.side-switch--on b {
  color: var(--brand) !important;
}

.side-switch__dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--brand);
}

.config-empty {
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
}

/* 1280×800 等较矮视口：压缩网格与侧栏，保证首屏仍可编辑 */
@media (max-height: 840px) {
  .config-body {
    grid-template-columns: minmax(0, 1fr) 312px;
  }
}
</style>
