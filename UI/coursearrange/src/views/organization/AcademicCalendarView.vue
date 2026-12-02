<template>
  <section v-loading="loading" class="calendar-shell">
    <PageHeader
      title="学年学期"
      description="学年为父、学期为子。当前学期决定课程任务的默认学期、配置作用域与课表默认视图，全局只能有一个。"
    >
      <template #actions>
        <el-button class="ghost-action" @click="loadAll">重新加载</el-button>
        <el-button class="soft-action" type="primary" plain @click="openYearDialog()">新建学年</el-button>
        <el-button class="primary-action" type="primary" @click="openTermDialog()">新建学期</el-button>
      </template>
    </PageHeader>

    <!-- 学年汇总：只读聚合，口径为该学年全部学期 -->
    <section v-loading="summaryLoading" class="card summary">
      <header class="summary__head">
        <span class="card__title">{{ selectedYear?.yearName || '学年' }} · 学年汇总</span>
        <span class="card__hint">按该学年全部学期合计，排课率 = 已排课任务 / 任务总数</span>
        <span class="tag tag--line" style="margin-left:auto">含 {{ summaryView.inactiveTermCount }} 个停用学期</span>
      </header>
      <div v-if="summaryError" class="summary__error" role="alert">
        <span>{{ summaryError }}</span>
        <el-button size="small" @click="loadSummary">重试</el-button>
      </div>
      <template v-else>
        <div class="summary__grid">
          <div class="metric"><span class="metric__label">学期数</span><span class="metric__value">{{ summaryView.termCount }}<small>个</small></span></div>
          <div class="metric"><span class="metric__label">排课任务</span><span class="metric__value">{{ summaryView.taskCount }}<small>条</small></span></div>
          <div class="metric"><span class="metric__label">计划课时</span><span class="metric__value">{{ summaryView.totalHours }}<small>课时</small></span></div>
          <div class="metric"><span class="metric__label">已排课任务</span><span class="metric__value">{{ summaryView.scheduledTaskCount }}<small>条</small></span></div>
          <div class="metric"><span class="metric__label">执行次数</span><span class="metric__value">{{ summaryView.runCount }}<small>次</small></span></div>
          <div class="metric"><span class="metric__label">调课次数</span><span class="metric__value">{{ summaryView.adjustCount }}<small>次</small></span></div>
          <div class="rate">
            <div class="rate__top"><span class="rate__num">{{ summaryView.scheduleRate }}</span><span class="rate__label">排课率</span></div>
            <span class="rate__track"><span class="rate__fill" :style="{ width: rateWidth }"></span></span>
            <span class="rate__foot">
              {{ summaryView.empty ? '该学年还没有排课任务' : `${summaryView.scheduledTaskCount} / ${summaryView.taskCount} 条任务已生成课表 · 剩余 ${summaryView.remainingTaskCount} 条待排` }}
            </span>
          </div>
        </div>
      </template>
    </section>

    <div class="calendar-layout">
      <!-- 左：学年列表 -->
      <section class="card years">
        <header class="card__head">
          <span class="card__title">学年</span>
          <span class="tag tag--line">{{ years.length }} 个</span>
        </header>
        <div class="years__body">
          <article
            v-for="year in years"
            :key="year.id"
            class="year"
            :class="{ 'year--active': year.id === selectedYearId }"
            @click="selectYear(year)"
          >
            <div class="year__top">
              <span class="year__name">{{ year.yearName }}</span>
              <span v-if="year.isCurrent === 1" class="year__current">
                <i class="year__current-dot" />当前
              </span>
            </div>
            <div class="year__range">{{ formatRange(year) }}</div>
            <div class="year__figs">
              <span>学期 <b>{{ year.termCount || 0 }}</b></span>
              <span>任务 <b>{{ year.taskCount || 0 }}</b></span>
            </div>
            <div class="year__actions" @click.stop>
              <button type="button" class="link" @click="openYearDialog(year)">编辑</button>
              <button type="button" class="link link--danger" @click="removeYear(year)">删除</button>
            </div>
          </article>
          <el-empty v-if="!years.length" :image-size="52" description="还没有学年，先新建一个" />
        </div>
        <!-- 固定入口：不随学年列表滚动 -->
        <el-button class="years__add" @click="openYearDialog()">+ 新建学年</el-button>
      </section>

      <!-- 右：学期表 -->
      <section class="card terms">
        <header class="card__head">
          <span class="card__title">{{ selectedYear?.yearName || '学期' }} · 学期</span>
          <span class="card__hint">停用后该学期仍可查看历史课表，但不再出现在任务与配置的默认选项里</span>
          <span v-if="selectedYear?.isCurrent === 1" class="tag tag--brand" style="margin-left:auto">当前学年</span>
        </header>

        <div class="terms__table-wrap">
          <table class="terms__table">
            <thead>
              <tr>
                <th style="width:210px">学期</th>
                <th style="width:160px">起止日期</th>
                <th class="col-progress" style="width:124px">周数进度</th>
                <th style="width:58px">任务数</th>
                <th style="width:76px">完成率</th>
                <th style="width:76px">状态</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="term in termsOfYear" :key="term.id">
                <td>
                  <div class="term-name">
                    <b>{{ term.termName }}</b>
                    <span v-if="term.isCurrent === 1" class="tag tag--teal">当前</span>
                  </div>
                  <div class="term-code">{{ term.termCode }} · semester {{ term.semesterText }}</div>
                </td>
                <td class="date">
                  <span class="date__line">{{ term.startDate }}</span>
                  <span class="date__line">→ {{ term.endDate }}</span>
                  <small>共 {{ term.weekCount }} 周</small>
                </td>
                <td class="col-progress">
                  <div class="weekbar">
                    <span class="weekbar__track">
                      <span class="weekbar__fill" :style="{ width: progressOf(term).percent + '%' }"></span>
                    </span>
                    <span class="weekbar__text">{{ progressText(term) }}</span>
                  </div>
                </td>
                <td class="date">{{ term.taskCount || 0 }}</td>
                <td><span class="pct">{{ rateOf(term) }}</span></td>
                <td>
                  <span class="tag" :class="term.status === 1 ? 'tag--teal' : 'tag--line'">
                    {{ term.status === 1 ? '启用' : '停用' }}
                  </span>
                </td>
                <td>
                  <div class="row-actions">
                    <span class="link" @click="openTermDialog(term)">编辑</span>
                    <span
                      v-if="term.isCurrent !== 1"
                      class="link"
                      @click="makeCurrent(term)"
                    >设为当前</span>
                    <span
                      v-else
                      class="link link--muted"
                    >设为当前</span>
                    <span
                      class="link"
                      :class="{ 'link--danger': term.isCurrent !== 1, 'link--muted': term.isCurrent === 1 }"
                      @click="removeTerm(term)"
                    >删除</span>
                  </div>
                </td>
              </tr>
              <tr v-if="!termsOfYear.length">
                <td colspan="7" class="empty-cell">该学年下还没有学期</td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- 当前学期条 -->
        <div class="current">
          <span class="current__label"><span class="current__dot"></span>{{ currentTermLabel }}</span>
          <template v-if="currentTerm">
            <span class="current__name">{{ currentTerm.termName }}</span>
            <span class="current__meta">{{ currentTermMeta }}</span>
            <span class="current__effects">
              <span class="effect">任务表单默认学期</span>
              <span class="effect">配置作用域默认值</span>
              <span class="effect">课表默认视图</span>
            </span>
          </template>
          <span v-else class="current__meta">尚未设置当前学期，任务与配置会缺少默认值</span>
        </div>

        <!-- 周历 -->
        <div class="weeks">
          <div class="weeks__head">
            <span class="card__title" style="font-size:12.5px">{{ weekStripTitle }}</span>
            <span class="card__hint">学期总周数是后续「按周排课」与「按周看课表」的基准</span>
            <span class="tag tag--line" style="margin-left:auto">共 {{ weekStrip.length }} 周</span>
          </div>
          <div class="weeks__strip">
            <span
              v-for="item in weekStrip"
              :key="item.week"
              class="week"
              :class="`week--${item.state}`"
            >{{ item.week }}</span>
          </div>
        </div>
      </section>
    </div>

    <!-- 学年弹窗 -->
    <el-dialog v-model="yearDialogVisible" :title="yearForm.id ? '编辑学年' : '新建学年'" width="560px" append-to-body class="compact-form">
      <el-form label-position="top">
        <div class="form-grid compact-form-grid--two">
          <el-form-item label="学年名称">
            <el-input v-model="yearForm.yearName" placeholder="例如 2025-2026学年" />
          </el-form-item>
          <el-form-item label="学年编码">
            <el-input v-model="yearForm.yearCode" placeholder="例如 2025-2026" />
          </el-form-item>
          <el-form-item label="开始日期">
            <el-date-picker v-model="yearForm.startDate" type="date" value-format="YYYY-MM-DD" placeholder="例如 2025-09-01" style="width: 100%" />
          </el-form-item>
          <el-form-item label="结束日期">
            <el-date-picker v-model="yearForm.endDate" type="date" value-format="YYYY-MM-DD" placeholder="例如 2026-07-15" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="备注">
          <el-input v-model="yearForm.remark" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="yearDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitYear">保存</el-button>
      </template>
    </el-dialog>

    <!-- 学期弹窗 -->
    <el-dialog v-model="termDialogVisible" :title="termForm.id ? '编辑学期' : '新建学期'" width="640px" append-to-body class="compact-form">
      <el-form label-position="top">
        <div class="form-grid compact-form-grid--two">
          <el-form-item label="学期名称">
            <el-input v-model="termForm.termName" placeholder="例如 2025-2026学年第一学期" @input="syncSemesterText" />
          </el-form-item>
          <el-form-item label="学期编码">
            <el-input v-model="termForm.termCode" placeholder="例如 SE26T251" />
          </el-form-item>
          <el-form-item label="学期文本标识">
            <el-input v-model="termForm.semesterText" placeholder="例如 2025-2026-1" />
          </el-form-item>
          <el-form-item label="所属学年">
            <el-select v-model="termForm.schoolYearId" placeholder="选择学年" style="width: 100%">
              <el-option v-for="year in years" :key="year.id" :label="year.yearName" :value="year.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="开始日期">
            <el-date-picker v-model="termForm.startDate" type="date" value-format="YYYY-MM-DD" placeholder="例如 2025-09-01" style="width: 100%" />
          </el-form-item>
          <el-form-item label="结束日期">
            <el-date-picker v-model="termForm.endDate" type="date" value-format="YYYY-MM-DD" placeholder="例如 2026-01-17" style="width: 100%" />
          </el-form-item>
          <el-form-item label="总周数">
            <el-input-number v-model="termForm.weekCount" :min="1" :max="52" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-switch v-model="termForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
          </el-form-item>
        </div>
        <el-alert v-if="termValidation.messages.length" type="warning" :closable="false" :title="termValidation.messages.join('；')" />
      </el-form>
      <template #footer>
        <el-button @click="termDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitTerm">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import PageHeader from '@/components/PageHeader.vue';
import { useNow } from '@/composables/useNow';
import {
  deleteSchoolYear,
  deleteTerm,
  fetchSchoolYearList,
  fetchSchoolYearSummary,
  fetchTermList,
  saveSchoolYear,
  saveTerm,
  setCurrentTerm
} from '@/api/modules/system';
import {
  buildSemesterText,
  buildWeekStrip,
  formatRate,
  suggestSemesterText,
  summarizeYear,
  calculateTermProgress,
  termStateLabel,
  validateTermDates
} from './academicCalendar.js';

// 时间基准：每分钟推进一次，周历与「第 N 周」无需刷新即可跨周更新
const { now } = useNow();

const loading = ref(false);
const saving = ref(false);
const years = ref([]);
const terms = ref([]);
const selectedYearId = ref(null);

const summary = ref(null);
const summaryLoading = ref(false);
const summaryError = ref('');
const yearDialogVisible = ref(false);
const termDialogVisible = ref(false);

const yearForm = reactive(createDefaultYear());
const termForm = reactive(createDefaultTerm());

/** 当前选中的学年。 */
const selectedYear = computed(() => years.value.find((item) => item.id === selectedYearId.value) || null);

/** 选中学年下的学期。 */
const termsOfYear = computed(() => terms.value.filter((item) => item.schoolYearId === selectedYearId.value));

/** 全库当前学期（不限于选中学年）。 */
const currentTerm = computed(() => terms.value.find((item) => item.isCurrent === 1) || null);

/** 周历展示对象：优先选中学年内的当前学期，其次第一个学期。 */
const weekFocusTerm = computed(() => {
  const inYear = termsOfYear.value;
  return inYear.find((item) => item.isCurrent === 1) || inYear[0] || null;
});

const weekStripTitle = computed(() =>
  weekFocusTerm.value ? `${weekFocusTerm.value.termName} · 周历` : '学期周历'
);

const weekStrip = computed(() => {
  if (!weekFocusTerm.value) {
    return [];
  }
  const progress = calculateTermProgress(weekFocusTerm.value, now.value);
  // 只有学期进行中才会出现 current 周，未开学/已结束都不高亮
  return buildWeekStrip(weekFocusTerm.value.weekCount, progress.currentWeek, progress.state);
});

/** 当前学期条标题：选中学年不含全局当前学期时明确标注，避免误读。 */
const currentTermLabel = computed(() => {
  const term = currentTerm.value;
  if (!term) {
    return '当前学期';
  }
  const inSelectedYear = termsOfYear.value.some((item) => item.id === term.id);
  return inSelectedYear ? '当前学期' : '全局当前学期';
});

/** 当前学期条文案：进行中显示周次，未开始/已结束显示状态。 */
const currentTermMeta = computed(() => {
  const term = currentTerm.value;
  if (!term) {
    return '';
  }
  const progress = calculateTermProgress(term, now.value);
  if (progress.state === 'ongoing') {
    return `第 ${progress.currentWeek} / ${progress.totalWeeks} 周 · ${term.startDate} 起`;
  }
  if (progress.state === 'finished') {
    return `已结束 · 共 ${progress.totalWeeks} 周 · ${term.startDate} 起`;
  }
  if (progress.state === 'upcoming') {
    return `未开始 · ${term.startDate} 起`;
  }
  return `${term.startDate} 起`;
});

/** 学年汇总的展示口径。 */
const summaryView = computed(() => summarizeYear(summary.value || {}));

/** 排课率进度条宽度，限制在 0~100。 */
const rateWidth = computed(() => `${Math.min(100, Math.max(0, Number(summary.value?.scheduleRate ?? 0)))}%`);

/** termId → 学期排课率，供学期表完成率列使用。 */
const termRateMap = computed(() => {
  const map = {};
  for (const item of summary.value?.terms || []) {
    map[item.termId] = item.scheduleRate;
  }
  return map;
});

/**
 * 取学期完成率文本，汇总缺失时显示 --。
 * @param {Object} term 学期
 * @returns {string} 百分比文本
 */
function rateOf(term) {
  return termRateMap.value[term.id] === undefined ? '--' : formatRate(termRateMap.value[term.id]);
}

/** 学期表单的日期校验。 */
const termValidation = computed(() => validateTermDates(termForm));

function createDefaultYear() {
  return { id: null, yearCode: '', yearName: '', startDate: '', endDate: '', remark: '', isCurrent: 0, status: 1 };
}

function createDefaultTerm() {
  return {
    id: null,
    termCode: '',
    termName: '',
    semesterText: '',
    schoolYearId: null,
    startDate: '',
    endDate: '',
    weekCount: 20,
    status: 1,
    remark: ''
  };
}

/**
 * 加载学年与学期列表。
 */
async function loadAll() {
  const yearIdBeforeLoad = selectedYearId.value;
  loading.value = true;
  try {
    const [yearRes, termRes] = await Promise.all([fetchSchoolYearList(), fetchTermList()]);
    years.value = yearRes.data || [];
    terms.value = termRes.data || [];
    const stillExists = years.value.some((item) => item.id === selectedYearId.value);
    if (!stillExists) {
      const preferred = years.value.find((item) => item.isCurrent === 1) || years.value[0];
      selectedYearId.value = preferred ? preferred.id : null;
    }
  } finally {
    loading.value = false;
  }
  // 选中学年发生变化时由 watch 负责加载，避免重复请求
  if (selectedYearId.value === yearIdBeforeLoad) {
    await loadSummary();
  }
}

function selectYear(year) {
  selectedYearId.value = year.id;
}

/**
 * 加载选中学年的汇总，失败只降级汇总区块。
 */
async function loadSummary() {
  if (!selectedYearId.value) {
    summary.value = null;
    summaryError.value = '';
    return;
  }
  summaryLoading.value = true;
  summaryError.value = '';
  try {
    const response = await fetchSchoolYearSummary(selectedYearId.value);
    summary.value = response.data || null;
  } catch (error) {
    summary.value = null;
    summaryError.value = '学年汇总加载失败，可重试';
  } finally {
    summaryLoading.value = false;
  }
}

function formatRange(year) {
  return `${year.startDate || '--'} → ${year.endDate || '--'}`;
}

function progressOf(term) {
  return calculateTermProgress(term, now.value);
}

function progressText(term) {
  const progress = calculateTermProgress(term, now.value);
  if (progress.state === 'ongoing') {
    return `第 ${progress.currentWeek} / ${progress.totalWeeks} 周`;
  }
  if (progress.state === 'finished') {
    return `已结束 · 共 ${progress.totalWeeks} 周`;
  }
  if (progress.state === 'upcoming') {
    return '未开始';
  }
  return termStateLabel(progress.state);
}

function openYearDialog(year = null) {
  Object.assign(yearForm, createDefaultYear(), year || {});
  yearDialogVisible.value = true;
}

function openTermDialog(term = null) {
  Object.assign(termForm, createDefaultTerm(), term || {});
  if (!termForm.id) {
    termForm.schoolYearId = termForm.schoolYearId || selectedYearId.value;
    // 新建时按该学年已有学期顺延生成文本标识，避免与「第一/第二学期」撞车
    const yearName = years.value.find((item) => item.id === termForm.schoolYearId)?.yearName || '';
    termForm.semesterText = termForm.semesterText || suggestSemesterText(yearName, terms.value);
  }
  termDialogVisible.value = true;
}

/**
 * 学期名称变化时同步推导学期文本，减少手填错误。
 * @param {string} value 学期名称
 */
function syncSemesterText(value) {
  const yearName = years.value.find((item) => item.id === termForm.schoolYearId)?.yearName || '';
  const derived = buildSemesterText(yearName, value);
  if (derived) {
    termForm.semesterText = derived;
  }
}

async function submitYear() {
  if (!yearForm.yearName || !yearForm.yearCode || !yearForm.startDate || !yearForm.endDate) {
    ElMessage.warning('请填写学年名称、编码与起止日期');
    return;
  }
  saving.value = true;
  try {
    await saveSchoolYear({ ...yearForm });
    yearDialogVisible.value = false;
    ElMessage.success('学年已保存');
    await loadAll();
  } finally {
    saving.value = false;
  }
}

async function submitTerm() {
  if (!termForm.termCode || !termForm.termName || !termForm.semesterText || !termForm.schoolYearId) {
    ElMessage.warning('请填写学期名称、编码、文本标识与所属学年');
    return;
  }
  if (!termValidation.value.ok) {
    ElMessage.warning(termValidation.value.messages[0]);
    return;
  }
  saving.value = true;
  try {
    await saveTerm({ ...termForm });
    termDialogVisible.value = false;
    ElMessage.success('学期已保存');
    await loadAll();
  } finally {
    saving.value = false;
  }
}

async function removeYear(year) {
  await ElMessageBox.confirm(`确认删除学年「${year.yearName}」吗？`, '删除确认', {
    type: 'warning',
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  });
  await deleteSchoolYear(year.id);
  ElMessage.success('学年已删除');
  await loadAll();
}

async function removeTerm(term) {
  await ElMessageBox.confirm(`确认删除学期「${term.termName}」吗？`, '删除确认', {
    type: 'warning',
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  });
  await deleteTerm(term.id);
  ElMessage.success('学期已删除');
  await loadAll();
}

async function makeCurrent(term) {
  await ElMessageBox.confirm(
    `将「${term.termName}」设为当前学期？切换后只影响默认值，不改动历史任务与课表。`,
    '切换当前学期',
    { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' }
  );
  await setCurrentTerm(term.id);
  ElMessage.success('当前学期已切换');
  await loadAll();
}

watch(selectedYearId, () => {
  loadSummary();
});

onMounted(loadAll);
</script>

<style scoped>
.calendar-shell {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 100%;
}

.summary {
  padding: 10px 14px 12px;
}

.summary__head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 9px;
}

.summary__grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr)) minmax(180px, 1.4fr);
  gap: 10px;
  align-items: center;
}

.summary__error {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #b45309;
  font-size: 12px;
}

.metric {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.metric__label {
  color: var(--muted);
  font-size: 10.5px;
}

.metric__value {
  color: var(--ink);
  font-size: 16px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.metric__value small {
  margin-left: 2px;
  color: var(--muted-3);
  font-size: 10px;
  font-weight: 500;
}

.rate {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.rate__top {
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.rate__num {
  color: var(--brand);
  font-size: 16px;
  font-weight: 700;
}

.rate__label {
  color: var(--muted);
  font-size: 10.5px;
}

.rate__track {
  height: 6px;
  border-radius: 4px;
  background: #e8eef7;
  overflow: hidden;
}

.rate__fill {
  display: block;
  height: 100%;
  border-radius: 4px;
  background: var(--grad);
}

.rate__foot {
  overflow: hidden;
  color: var(--muted-3);
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pct {
  color: var(--ink-2);
  font-size: 11.5px;
  font-variant-numeric: tabular-nums;
}

.calendar-layout {
  display: grid;
  grid-template-columns: 244px minmax(0, 1fr);
  gap: 12px;
  align-items: start;
}

.card {
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
  box-shadow: 0 10px 26px rgb(17 34 68 / 5%);
}

.card__head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 11px 14px 9px;
  border-bottom: 1px solid var(--line);
}

.card__title {
  color: var(--ink);
  font-size: 13px;
  font-weight: 600;
}

.card__hint {
  color: var(--muted);
  font-size: 11px;
}

.years {
  display: flex;
  flex-direction: column;
  /* 跟随视口高度：扣除顶栏、页头、汇总带与间距，窗口变矮时列表收缩而不是把整页顶出滚动条 */
  max-height: calc(100vh - 305px);
}

.years__body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 6px;
  min-height: 0;
  padding: 10px;
  overflow-y: auto;
}

.years__body::-webkit-scrollbar {
  width: 6px;
}

.years__body::-webkit-scrollbar-thumb {
  border-radius: 3px;
  background: #d6e2f0;
}

.years__body::-webkit-scrollbar-track {
  background: transparent;
}

.years__add {
  flex: 0 0 auto;
  margin: 2px 10px 12px;
}

.year {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 9px 11px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--surface);
  cursor: pointer;
}

.year:hover {
  border-color: #c9ddff;
}

.year--active {
  border-color: #b9d3ff;
  background: linear-gradient(180deg, #f6faff 0%, #fff 62%);
}

.year--active::after {
  position: absolute;
  inset: 0 auto 0 0;
  width: 3px;
  border-radius: 3px 0 0 3px;
  background: var(--grad);
  content: '';
}

.year__top {
  display: flex;
  align-items: center;
  gap: 6px;
}

.year__name {
  color: var(--ink);
  font-size: 12.5px;
  font-weight: 600;
}

/* 当前学年用绿色状态胶囊，与页头蓝色标签区分 */
.year__current {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-left: auto;
  padding: 1px 7px;
  border-radius: 999px;
  background: #ecfdf5;
  color: #0f9d76;
  font-size: 10px;
  font-weight: 700;
  white-space: nowrap;
}

.year__current-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 0 2px rgb(16 185 129 / 18%);
}

.year__range {
  color: var(--muted-3);
  font-size: 10.5px;
  font-variant-numeric: tabular-nums;
}

.year__figs {
  display: flex;
  gap: 10px;
  color: var(--muted);
  font-size: 10px;
}

.year__figs b {
  color: var(--ink-2);
  font-weight: 600;
}

.year__actions {
  display: flex;
  gap: 10px;
  margin-top: 2px;
}

.link {
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--brand);
  font-family: inherit;
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
}

.link:hover {
  text-decoration: underline;
}

.link--danger {
  color: #c2410c;
}

.link--muted {
  color: var(--muted-3);
  cursor: not-allowed;
}

.terms {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.terms__table-wrap {
  overflow: auto;
}

.terms__table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

.terms__table th {
  padding: 8px 12px;
  border-bottom: 1px solid var(--line);
  background: var(--surface-2);
  color: var(--muted);
  font-size: 10.5px;
  font-weight: 600;
  text-align: left;
  white-space: nowrap;
}

.terms__table td {
  padding: 10px 12px;
  border-bottom: 1px solid var(--line);
  vertical-align: middle;
}

.terms__table tr:last-child td {
  border-bottom: 0;
}

.empty-cell {
  padding: 28px 12px !important;
  color: var(--muted-3);
  text-align: center;
}

.term-name {
  display: flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}

.term-name b {
  color: var(--ink);
  font-size: 12.5px;
  font-weight: 600;
}

.term-code {
  margin-top: 2px;
  overflow: hidden;
  color: var(--muted-3);
  font-family: var(--mono, monospace);
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.date {
  color: var(--ink-2);
  font-size: 11.5px;
  font-variant-numeric: tabular-nums;
}

.date__line {
  display: block;
  white-space: nowrap;
}

.date small {
  display: block;
  color: var(--muted-3);
  font-size: 10px;
}

.weekbar {
  display: flex;
  align-items: center;
  gap: 8px;
}

.weekbar__track {
  position: relative;
  width: 72px;
  height: 5px;
  border-radius: 3px;
  background: #e8eef7;
}

.weekbar__fill {
  position: absolute;
  inset: 0 auto 0 0;
  border-radius: 3px;
  background: var(--grad);
}

.weekbar__text {
  color: var(--muted);
  font-size: 10.5px;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.row-actions {
  display: flex;
  gap: 8px;
  white-space: nowrap;
}

.current {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 10px 16px;
  border-top: 1px solid var(--line);
  background: var(--surface-2);
  flex-wrap: wrap;
}

.current__label {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--brand);
  font-size: 11.5px;
  font-weight: 700;
}

.current__dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--teal);
  box-shadow: 0 0 0 3px rgb(14 165 164 / 16%);
}

.current__name {
  color: var(--ink);
  font-size: 12.5px;
  font-weight: 600;
}

.current__meta {
  color: var(--muted);
  font-size: 11px;
}

.current__effects {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.effect {
  padding: 3px 9px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: var(--surface);
  color: var(--muted-2);
  font-size: 10.5px;
}

.weeks {
  padding: 10px 16px 14px;
  border-top: 1px solid var(--line);
}

.weeks__head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.weeks__strip {
  display: flex;
  gap: 5px;
  flex-wrap: wrap;
}

.week {
  flex: 1;
  min-width: 0;
  padding: 5px 0;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: var(--surface-2);
  color: var(--muted);
  font-size: 10px;
  text-align: center;
  font-variant-numeric: tabular-nums;
}

.week--past {
  border-color: #d9e6f8;
  background: #f4f8ff;
  color: #5a7aa8;
}

.week--current {
  border-color: transparent;
  background: var(--grad);
  color: #fff;
  font-weight: 700;
}

@media (max-width: 1360px) {
  .col-progress {
    display: none;
  }
}

@media (max-height: 840px) {
  .years__body {
    max-height: 420px;
  }
}
</style>
