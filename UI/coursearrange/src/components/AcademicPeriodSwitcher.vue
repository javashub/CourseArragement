<template>
  <div class="period-switcher" :class="{ 'period-switcher--empty': !yearOptions.length }">
    <el-select
      :model-value="yearId"
      class="period-switcher__select period-switcher__select--year"
      placeholder="学年"
      size="small"
      @update:model-value="handleYearChange"
    >
      <el-option
        v-for="item in yearOptions"
        :key="item.id"
        :label="item.name"
        :value="item.id"
      />
    </el-select>
    <el-select
      :model-value="termId"
      class="period-switcher__select"
      placeholder="学期"
      size="small"
      @update:model-value="handleTermChange"
    >
      <el-option
        v-for="item in termOptions"
        :key="item.id"
        :label="item.semesterText || item.termName"
        :value="item.id"
      />
    </el-select>
    <span v-if="weekLabel" class="period-switcher__week">{{ weekLabel }}</span>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue';
import { ElMessage } from 'element-plus';
import { useAcademicPeriodStore } from '@/stores/academicPeriod';
import { useNow } from '@/composables/useNow';
import { calculateTermProgress } from '@/views/organization/academicCalendar';

const periodStore = useAcademicPeriodStore();
// 与学年学期页共用同一时间基准，顶栏周次也能跨周自动推进
const { now } = useNow();

const yearId = computed(() => periodStore.yearId);
const termId = computed(() => periodStore.termId);
const yearOptions = computed(() => periodStore.yearOptions);
const termOptions = computed(() => periodStore.termOptions);

/** 当前周提示：只在学期进行中显示。 */
const weekLabel = computed(() => {
  const term = periodStore.currentTerm;
  if (!term) {
    return '';
  }
  const progress = calculateTermProgress(term, now.value);
  return progress.state === 'ongoing' ? `第 ${progress.currentWeek}/${progress.totalWeeks} 周` : '';
});

function handleYearChange(value) {
  periodStore.setYear(value);
}

function handleTermChange(value) {
  periodStore.setTerm(value);
}

onMounted(async () => {
  try {
    await periodStore.loadOptions();
  } catch (error) {
    // 学期档案不可用时不影响顶栏其它操作，仅提示一次
    ElMessage.warning('学期档案加载失败，学年学期切换暂不可用');
  }
});
</script>

<style scoped>
.period-switcher {
  display: flex;
  align-items: center;
  gap: 8px;
}

.period-switcher__select {
  width: 118px;
}

.period-switcher__select--year {
  width: 136px;
}

.period-switcher__week {
  padding: 2px 8px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: var(--surface-2);
  color: var(--muted-2);
  font-size: 10.5px;
  white-space: nowrap;
}

@media (max-width: 1360px) {
  .period-switcher__select {
    width: 126px;
  }

  .period-switcher__select--year {
    width: 138px;
  }

  .period-switcher__week {
    display: none;
  }
}
</style>
