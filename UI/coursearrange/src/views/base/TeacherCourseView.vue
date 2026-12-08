<!--
  授课关系管理：维护教师可授课程及适用范围，是排课资格校验的数据来源。
  说明：一个教师可对应多门课程，一条关系包含适用范围（校区/学院/学段）与优先级。
-->
<template>
  <section v-loading="loading" class="page-card">
    <PageHeader
      title="授课关系"
      description="维护教师可授课程。排课时按课程校验教师资格，未维护授课关系的课程不做资格校验。"
      :count="total"
    >
      <template #actions>
        <el-button @click="handleBatchCreate">批量补录</el-button>
        <el-button type="primary" @click="handleCreate">新增授课关系</el-button>
      </template>
    </PageHeader>

    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar-grid">
        <el-input
          v-model="filters.teacherKeyword"
          clearable
          placeholder="搜索教师工号或姓名"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="filters.courseId"
          clearable
          filterable
          placeholder="按课程筛选"
          @change="handleSearch"
          @clear="handleSearch"
        >
          <el-option
            v-for="course in courseOptions"
            :key="course.id"
            :label="`${course.courseCode} ${course.courseName}`"
            :value="course.id"
          />
        </el-select>
        <div class="toolbar-actions">
          <el-button @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="table-card">
      <el-table :data="rows" stripe empty-text="还没有授课关系，先新增或批量补录">
        <el-table-column label="教师" min-width="160">
          <template #default="{ row }">
            <div class="cell-main">{{ row.teacherName || '--' }}</div>
            <div class="cell-sub">{{ row.teacherCode || '--' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="课程" min-width="200">
          <template #default="{ row }">
            <div class="cell-main">{{ row.courseName || '--' }}</div>
            <div class="cell-sub">{{ row.courseCode || '--' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="适用范围" min-width="220">
          <template #default="{ row }">
            <div class="cell-sub">
              {{ row.campusName || '全部校区' }} · {{ row.collegeName || '全部学院' }} ·
              {{ row.stageName || '全部学段' }}
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="priorityLevel" label="优先级" width="90" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager-row">
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          layout="total, prev, pager, next"
          :total="total"
          @current-change="loadRows"
        />
      </div>
    </el-card>

    <!-- 单条新增 -->
    <el-dialog v-model="dialogVisible" title="新增授课关系" width="520px" append-to-body>
      <el-form label-position="top">
        <el-form-item label="教师">
          <el-select v-model="form.teacherId" filterable placeholder="选择教师">
            <el-option
              v-for="teacher in teacherOptions"
              :key="teacher.id"
              :label="`${teacher.teacherCode} ${teacher.teacherName}`"
              :value="teacher.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="课程">
          <el-select v-model="form.courseId" filterable placeholder="选择课程">
            <el-option
              v-for="course in courseOptions"
              :key="course.id"
              :label="`${course.courseCode} ${course.courseName}`"
              :value="course.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-input-number v-model="form.priorityLevel" :min="1" :max="9" controls-position="right" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitSingle">保存</el-button>
      </template>
    </el-dialog>

    <!-- 批量补录 -->
    <el-dialog v-model="batchVisible" title="批量补录授课关系" width="560px" append-to-body>
      <el-form label-position="top">
        <el-form-item label="教师">
          <el-select v-model="batchForm.teacherId" filterable placeholder="选择教师">
            <el-option
              v-for="teacher in teacherOptions"
              :key="teacher.id"
              :label="`${teacher.teacherCode} ${teacher.teacherName}`"
              :value="teacher.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="课程（可多选，已存在的关系会自动跳过）">
          <el-select v-model="batchForm.courseIds" multiple filterable collapse-tags placeholder="选择课程">
            <el-option
              v-for="course in courseOptions"
              :key="course.id"
              :label="`${course.courseCode} ${course.courseName}`"
              :value="course.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-input-number v-model="batchForm.priorityLevel" :min="1" :max="9" controls-position="right" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitBatch">批量保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import PageHeader from '@/components/PageHeader.vue';
import {
  deleteTeacherCourse,
  fetchCoursePage,
  fetchTeacherCoursePage,
  fetchTeacherPage,
  saveTeacherCourse
} from '@/api/modules/base';

const loading = ref(false);
const saving = ref(false);
const rows = ref([]);
const total = ref(0);
const teacherOptions = ref([]);
const courseOptions = ref([]);

const filters = reactive({ teacherKeyword: '', courseId: null });
const pagination = reactive({ pageNum: 1, pageSize: 10 });

const dialogVisible = ref(false);
const batchVisible = ref(false);
const form = reactive({ teacherId: null, courseId: null, priorityLevel: 1 });
const batchForm = reactive({ teacherId: null, courseIds: [], priorityLevel: 1 });

/** 加载授课关系列表。 */
async function loadRows() {
  loading.value = true;
  try {
    const response = await fetchTeacherCoursePage(pagination.pageNum, pagination.pageSize, {
      teacherKeyword: filters.teacherKeyword || undefined,
      courseId: filters.courseId || undefined
    });
    rows.value = response.data?.records || [];
    total.value = response.data?.total || 0;
  } finally {
    loading.value = false;
  }
}

/** 加载教师与课程下拉数据；分页接口一次取足，避免额外维护选项接口。 */
async function loadOptions() {
  const [teacherResponse, courseResponse] = await Promise.all([
    fetchTeacherPage(1, 200),
    fetchCoursePage(1, 200)
  ]);
  teacherOptions.value = teacherResponse.data?.records || [];
  courseOptions.value = courseResponse.data?.records || [];
}

function handleSearch() {
  pagination.pageNum = 1;
  loadRows();
}

function handleReset() {
  filters.teacherKeyword = '';
  filters.courseId = null;
  handleSearch();
}

function handleCreate() {
  form.teacherId = null;
  form.courseId = null;
  form.priorityLevel = 1;
  dialogVisible.value = true;
}

function handleBatchCreate() {
  batchForm.teacherId = null;
  batchForm.courseIds = [];
  batchForm.priorityLevel = 1;
  batchVisible.value = true;
}

async function submitSingle() {
  if (!form.teacherId || !form.courseId) {
    ElMessage.warning('请选择教师和课程');
    return;
  }
  saving.value = true;
  try {
    await saveTeacherCourse({ ...form });
    ElMessage.success('授课关系已保存');
    dialogVisible.value = false;
    await loadRows();
  } finally {
    saving.value = false;
  }
}

async function submitBatch() {
  if (!batchForm.teacherId || !batchForm.courseIds.length) {
    ElMessage.warning('请选择教师并至少勾选一门课程');
    return;
  }
  saving.value = true;
  try {
    await saveTeacherCourse({ ...batchForm });
    ElMessage.success('批量补录完成');
    batchVisible.value = false;
    await loadRows();
  } finally {
    saving.value = false;
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(
    `确认删除「${row.teacherName || row.teacherCode} · ${row.courseName || row.courseCode}」的授课关系吗？`,
    '删除授课关系',
    { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' }
  );
  await deleteTeacherCourse(row.id);
  ElMessage.success('授课关系已删除');
  await loadRows();
}

onMounted(async () => {
  await loadOptions();
  await loadRows();
});
</script>

<style scoped>
.page-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.toolbar-grid {
  display: grid;
  grid-template-columns: minmax(200px, 1fr) minmax(180px, 240px) auto;
  gap: 10px;
  align-items: center;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
}

.cell-main {
  color: var(--ink);
  font-size: 12.5px;
  font-weight: 600;
}

.cell-sub {
  color: var(--muted);
  font-size: 11px;
}

.pager-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}
</style>
