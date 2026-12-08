<!--
  教学楼档案：维护教学楼编码、名称、所属校区与状态。
  说明：教室通过教学楼下拉归属到具体楼栋，停用的教学楼不会再出现在新教室的可选范围内。
-->
<template>
  <section v-loading="loading" class="page-card">
    <PageHeader title="教学楼" description="维护教学楼档案。教室归属到教学楼，停用后不再出现在新教室的可选范围内。" :count="total">
      <template #actions>
        <el-button type="primary" @click="handleCreate">新增教学楼</el-button>
      </template>
    </PageHeader>

    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar-grid">
        <el-input v-model="filters.keyword" clearable placeholder="搜索教学楼编码或名称" @keyup.enter="handleSearch" />
        <el-select v-model="filters.campusId" clearable filterable placeholder="按校区筛选" @change="handleSearch" @clear="handleSearch">
          <el-option v-for="campus in campusOptions" :key="campus.id" :label="campus.campusName" :value="campus.id" />
        </el-select>
        <el-select v-model="filters.status" clearable placeholder="筛选状态" @change="handleSearch" @clear="handleSearch">
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
        <div class="toolbar-actions">
          <el-button @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="table-card">
      <el-table :data="rows" stripe empty-text="还没有教学楼，先新增一栋">
        <el-table-column label="教学楼" min-width="200">
          <template #default="{ row }">
            <div class="cell-main">{{ row.buildingName }}</div>
            <div class="cell-sub">{{ row.buildingCode }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="campusName" label="所属校区" min-width="150" />
        <el-table-column prop="buildingType" label="类型" width="120" />
        <el-table-column prop="floorCount" label="楼层数" width="90" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑教学楼' : '新增教学楼'" width="520px" append-to-body>
      <el-form label-position="top">
        <el-form-item label="教学楼编码">
          <el-input v-model="form.buildingCode" placeholder="例如 B01" />
        </el-form-item>
        <el-form-item label="教学楼名称">
          <el-input v-model="form.buildingName" placeholder="例如 第一教学楼" />
        </el-form-item>
        <el-form-item label="所属校区">
          <el-select v-model="form.campusId" clearable filterable placeholder="选择校区">
            <el-option v-for="campus in campusOptions" :key="campus.id" :label="campus.campusName" :value="campus.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-input v-model="form.buildingType" placeholder="例如 教学、实验、综合" />
        </el-form-item>
        <el-form-item label="楼层数">
          <el-input-number v-model="form.floorCount" :min="1" :max="50" controls-position="right" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import PageHeader from '@/components/PageHeader.vue';
import { createBuilding, deleteBuilding, fetchBuildingPage, updateBuilding } from '@/api/modules/base';
import { fetchCampusList } from '@/api/modules/system';

const loading = ref(false);
const saving = ref(false);
const rows = ref([]);
const total = ref(0);
const campusOptions = ref([]);
const filters = reactive({ keyword: '', campusId: null, status: null });
const pagination = reactive({ pageNum: 1, pageSize: 10 });
const dialogVisible = ref(false);
const form = reactive(createForm());

function createForm() {
  return {
    id: null,
    buildingCode: '',
    buildingName: '',
    campusId: null,
    buildingType: '',
    floorCount: 1,
    status: 1
  };
}

/** 加载教学楼分页。 */
async function loadRows() {
  loading.value = true;
  try {
    const response = await fetchBuildingPage(pagination.pageNum, pagination.pageSize, {
      keyword: filters.keyword || undefined,
      campusId: filters.campusId || undefined,
      status: filters.status ?? undefined
    });
    rows.value = response.data?.records || [];
    total.value = response.data?.total || 0;
  } finally {
    loading.value = false;
  }
}

async function loadCampusOptions() {
  try {
    const response = await fetchCampusList();
    campusOptions.value = response.data || [];
  } catch (error) {
    campusOptions.value = [];
  }
}

function handleSearch() {
  pagination.pageNum = 1;
  loadRows();
}

function handleReset() {
  filters.keyword = '';
  filters.campusId = null;
  filters.status = null;
  handleSearch();
}

function handleCreate() {
  Object.assign(form, createForm());
  dialogVisible.value = true;
}

function handleEdit(row) {
  Object.assign(form, {
    id: row.id,
    buildingCode: row.buildingCode,
    buildingName: row.buildingName,
    campusId: row.campusId,
    buildingType: row.buildingType,
    floorCount: row.floorCount || 1,
    status: row.status
  });
  dialogVisible.value = true;
}

async function submit() {
  if (!form.buildingCode?.trim() || !form.buildingName?.trim()) {
    ElMessage.warning('请填写教学楼编码和名称');
    return;
  }
  saving.value = true;
  try {
    if (form.id) {
      await updateBuilding(form.id, { ...form });
    } else {
      await createBuilding({ ...form });
    }
    ElMessage.success(form.id ? '教学楼已更新' : '教学楼已新增');
    dialogVisible.value = false;
    await loadRows();
  } finally {
    saving.value = false;
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(
    `确认删除教学楼「${row.buildingName}」吗？楼下还有教室时无法删除。`,
    '删除教学楼',
    { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' }
  );
  await deleteBuilding(row.id);
  ElMessage.success('教学楼已删除');
  await loadRows();
}

onMounted(async () => {
  await loadCampusOptions();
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
  grid-template-columns: minmax(180px, 1fr) minmax(150px, 200px) minmax(120px, 160px) auto;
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
