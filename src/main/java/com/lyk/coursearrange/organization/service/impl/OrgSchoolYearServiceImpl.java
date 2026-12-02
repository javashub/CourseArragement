package com.lyk.coursearrange.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lyk.coursearrange.common.enums.ResultCode;
import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.organization.entity.OrgSchoolYear;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.mapper.OrgSchoolYearMapper;
import com.lyk.coursearrange.organization.mapper.OrgTermMapper;
import com.lyk.coursearrange.organization.request.OrgSchoolYearSaveRequest;
import com.lyk.coursearrange.organization.service.OrgSchoolYearService;
import com.lyk.coursearrange.organization.vo.SchoolYearSummaryVO;
import com.lyk.coursearrange.organization.vo.SchoolYearVO;
import com.lyk.coursearrange.organization.vo.TermSummaryVO;
import com.lyk.coursearrange.schedule.entity.SchTask;
import com.lyk.coursearrange.schedule.mapper.SchScheduleAdjustLogMapper;
import com.lyk.coursearrange.schedule.mapper.SchScheduleResultMapper;
import com.lyk.coursearrange.schedule.mapper.SchScheduleRunLogMapper;
import com.lyk.coursearrange.schedule.mapper.SchTaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 学年服务实现。
 * 说明：学年本身只描述区间，学期数与任务数由关联学期汇总而来。
 */
@Slf4j
@Service
public class OrgSchoolYearServiceImpl extends ServiceImpl<OrgSchoolYearMapper, OrgSchoolYear>
        implements OrgSchoolYearService {

    private final OrgTermMapper termMapper;
    private final SchTaskMapper schTaskMapper;
    private final SchScheduleResultMapper schScheduleResultMapper;
    private final SchScheduleRunLogMapper schScheduleRunLogMapper;
    private final SchScheduleAdjustLogMapper schScheduleAdjustLogMapper;

    public OrgSchoolYearServiceImpl(OrgTermMapper termMapper,
                                    SchTaskMapper schTaskMapper,
                                    SchScheduleResultMapper schScheduleResultMapper,
                                    SchScheduleRunLogMapper schScheduleRunLogMapper,
                                    SchScheduleAdjustLogMapper schScheduleAdjustLogMapper) {
        this.termMapper = termMapper;
        this.schTaskMapper = schTaskMapper;
        this.schScheduleResultMapper = schScheduleResultMapper;
        this.schScheduleRunLogMapper = schScheduleRunLogMapper;
        this.schScheduleAdjustLogMapper = schScheduleAdjustLogMapper;
    }

    @Override
    public List<SchoolYearVO> listVOs() {
        LambdaQueryWrapper<OrgSchoolYear> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(OrgSchoolYear::getStartDate);
        List<OrgSchoolYear> years = list(wrapper);
        if (years.isEmpty()) {
            return List.of();
        }

        List<OrgTerm> terms = termMapper.selectList(new LambdaQueryWrapper<OrgTerm>());
        Map<Long, Long> termCountByYear = new HashMap<>();
        Map<Long, Long> taskCountByTerm = countTasksByTerm();
        Map<Long, Long> taskCountByYear = new HashMap<>();
        // 学年是否「当前」以学期为准：存在当前学期即为当前，避免与学年表的旧值不一致
        java.util.Set<Long> currentYearIds = new java.util.HashSet<>();
        for (OrgTerm term : terms) {
            termCountByYear.merge(term.getSchoolYearId(), 1L, Long::sum);
            taskCountByYear.merge(term.getSchoolYearId(),
                    taskCountByTerm.getOrDefault(term.getId(), 0L), Long::sum);
            if (term.getIsCurrent() != null && term.getIsCurrent() == 1) {
                currentYearIds.add(term.getSchoolYearId());
            }
        }

        List<SchoolYearVO> result = new ArrayList<>(years.size());
        for (OrgSchoolYear year : years) {
            result.add(SchoolYearVO.builder()
                    .id(year.getId())
                    .yearCode(year.getYearCode())
                    .yearName(year.getYearName())
                    .startDate(year.getStartDate() == null ? null : year.getStartDate().toLocalDate())
                    .endDate(year.getEndDate() == null ? null : year.getEndDate().toLocalDate())
                    .isCurrent(currentYearIds.contains(year.getId()) ? 1 : 0)
                    .status(year.getStatus())
                    .remark(year.getRemark())
                    .termCount(termCountByYear.getOrDefault(year.getId(), 0L))
                    .taskCount(taskCountByYear.getOrDefault(year.getId(), 0L))
                    .build());
        }
        return result;
    }

    @Override
    public SchoolYearSummaryVO summarize(Long yearId) {
        OrgSchoolYear year = getYearOrThrow(yearId);
        List<OrgTerm> terms = termMapper.selectList(new LambdaQueryWrapper<OrgTerm>()
                .eq(OrgTerm::getSchoolYearId, yearId)
                .orderByAsc(OrgTerm::getStartDate));
        SchoolYearSummaryVO.SchoolYearSummaryVOBuilder builder = SchoolYearSummaryVO.builder()
                .yearId(year.getId())
                .yearName(year.getYearName())
                .termCount(terms.size())
                .inactiveTermCount((int) terms.stream()
                        .filter(term -> term.getStatus() != null && term.getStatus() != 1)
                        .count())
                .taskCount(0L)
                .totalHours(0L)
                .scheduledTaskCount(0L)
                .scheduleRate(0)
                .runCount(0L)
                .adjustCount(0L)
                .terms(List.of());
        if (terms.isEmpty()) {
            // 没有学期时不发聚合查询，直接返回全 0 汇总
            return builder.build();
        }

        List<Long> termIds = terms.stream().map(OrgTerm::getId).filter(id -> id != null && id > 0).toList();
        Map<Long, long[]> taskAgg = aggregateTaskByTerm(termIds);
        Map<Long, Long> scheduledByTerm = aggregateScheduledTasksByTerm(termIds);
        Map<Long, Long> runByTerm = aggregateRunsByTerm(termIds);
        Map<Long, Long> adjustByTerm = aggregateAdjustsByTerm(termIds);

        long taskTotal = 0L;
        long hoursTotal = 0L;
        long scheduledTotal = 0L;
        long runTotal = 0L;
        long adjustTotal = 0L;
        List<TermSummaryVO> termSummaries = new ArrayList<>(terms.size());
        for (OrgTerm term : terms) {
            long[] taskStat = taskAgg.getOrDefault(term.getId(), new long[]{0L, 0L});
            long scheduled = scheduledByTerm.getOrDefault(term.getId(), 0L);
            long runs = runByTerm.getOrDefault(term.getId(), 0L);
            long adjusts = adjustByTerm.getOrDefault(term.getId(), 0L);
            taskTotal += taskStat[0];
            hoursTotal += taskStat[1];
            scheduledTotal += scheduled;
            runTotal += runs;
            adjustTotal += adjusts;
            termSummaries.add(TermSummaryVO.builder()
                    .termId(term.getId())
                    .termName(term.getTermName())
                    .semesterText(term.getSemesterText())
                    .status(term.getStatus())
                    .taskCount(taskStat[0])
                    .totalHours(taskStat[1])
                    .scheduledTaskCount(scheduled)
                    .scheduleRate(calcRate(scheduled, taskStat[0]))
                    .build());
        }
        return builder.taskCount(taskTotal)
                .totalHours(hoursTotal)
                .scheduledTaskCount(scheduledTotal)
                .scheduleRate(calcRate(scheduledTotal, taskTotal))
                .runCount(runTotal)
                .adjustCount(adjustTotal)
                .terms(termSummaries)
                .build();
    }

    /**
     * 计算排课率：分母为任务数，无任务时固定 0。
     *
     * @param scheduled 已排课任务数
     * @param total     任务总数
     * @return 0~100 的整数百分比
     */
    static int calcRate(long scheduled, long total) {
        if (total <= 0) {
            return 0;
        }
        return (int) Math.round(scheduled * 100.0 / total);
    }

    /**
     * 按学期聚合任务数与计划课时。
     *
     * @param termIds 学期 id
     * @return termId → {任务数, 课时}
     */
    private Map<Long, long[]> aggregateTaskByTerm(List<Long> termIds) {
        List<Map<String, Object>> rows = schTaskMapper.selectMaps(new QueryWrapper<SchTask>()
                .select("term_id", "COUNT(*) AS task_count", "COALESCE(SUM(total_hours), 0) AS hour_total")
                .in("term_id", termIds)
                .eq("deleted", 0)
                .groupBy("term_id"));
        Map<Long, long[]> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long termId = toLong(row.get("term_id"));
            if (termId != null) {
                result.put(termId, new long[]{toLong(row.get("task_count"), 0L), toLong(row.get("hour_total"), 0L)});
            }
        }
        return result;
    }

    /**
     * 按学期统计已排课任务数（按任务去重）。
     *
     * @param termIds 学期 id
     * @return termId → 已排课任务数
     */
    private Map<Long, Long> aggregateScheduledTasksByTerm(List<Long> termIds) {
        List<Map<String, Object>> rows = schScheduleResultMapper.selectMaps(new QueryWrapper<com.lyk.coursearrange.schedule.entity.SchScheduleResult>()
                .select("term_id", "COUNT(DISTINCT task_id) AS scheduled_count")
                .in("term_id", termIds)
                .eq("deleted", 0)
                .groupBy("term_id"));
        Map<Long, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long termId = toLong(row.get("term_id"));
            if (termId != null) {
                result.put(termId, toLong(row.get("scheduled_count"), 0L));
            }
        }
        return result;
    }

    /**
     * 按学期统计排课执行次数。
     *
     * @param termIds 学期 id
     * @return termId → 执行次数
     */
    private Map<Long, Long> aggregateRunsByTerm(List<Long> termIds) {
        List<Map<String, Object>> rows = schScheduleRunLogMapper.selectMaps(
                new QueryWrapper<com.lyk.coursearrange.schedule.entity.SchScheduleRunLog>()
                        .select("term_id", "COUNT(*) AS log_count")
                        .in("term_id", termIds)
                        .eq("deleted", 0)
                        .groupBy("term_id"));
        return toCountMap(rows);
    }

    /**
     * 按学期统计调课次数。
     *
     * @param termIds 学期 id
     * @return termId → 调课次数
     */
    private Map<Long, Long> aggregateAdjustsByTerm(List<Long> termIds) {
        List<Map<String, Object>> rows = schScheduleAdjustLogMapper.selectMaps(
                new QueryWrapper<com.lyk.coursearrange.schedule.entity.SchScheduleAdjustLog>()
                        .select("term_id", "COUNT(*) AS log_count")
                        .in("term_id", termIds)
                        .eq("deleted", 0)
                        .groupBy("term_id"));
        return toCountMap(rows);
    }

    /**
     * 把 term_id + COUNT(*) 的聚合结果转成映射。
     *
     * @param rows 聚合结果
     * @return termId → 条数
     */
    private Map<Long, Long> toCountMap(List<Map<String, Object>> rows) {
        Map<Long, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long termId = toLong(row.get("term_id"));
            if (termId != null) {
                result.put(termId, toLong(row.get("log_count"), 0L));
            }
        }
        return result;
    }

    private Long toLong(Object value) {
        return value == null ? null : Long.valueOf(value.toString());
    }

    private long toLong(Object value, long fallback) {
        return value == null ? fallback : Long.parseLong(value.toString());
    }

    @Override
    public OrgSchoolYear saveYear(OrgSchoolYearSaveRequest request) {
        validateDates(request);
        validateYearCodeUnique(request.getId(), request.getYearCode());
        OrgSchoolYear entity = request.getId() == null ? new OrgSchoolYear() : getYearOrThrow(request.getId());
        BeanUtils.copyProperties(request, entity, "startDate", "endDate");
        entity.setStartDate(request.getStartDate().atStartOfDay());
        // 结束日期取当天最后一秒：LocalTime.MAX 的纳秒会被 MySQL DATETIME(0) 进位到次日零点
        entity.setEndDate(request.getEndDate().atTime(LocalTime.of(23, 59, 59)));
        entity.setIsCurrent(request.getIsCurrent() == null ? 0 : request.getIsCurrent());
        entity.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        saveOrUpdate(entity);
        if (entity.getIsCurrent() != null && entity.getIsCurrent() == 1) {
            clearOtherCurrent(entity.getId());
        }
        log.info("保存学年成功，yearCode={}, id={}", entity.getYearCode(), entity.getId());
        return entity;
    }

    @Override
    public void deleteYear(Long id) {
        OrgSchoolYear year = getYearOrThrow(id);
        long termCount = termMapper.selectCount(new LambdaQueryWrapper<OrgTerm>()
                .eq(OrgTerm::getSchoolYearId, id));
        if (termCount > 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR,
                    "该学年下仍有 " + termCount + " 个学期，请先删除或转移到其他学年");
        }
        removeById(id);
        log.info("删除学年成功，yearCode={}, id={}", year.getYearCode(), id);
    }

    /**
     * 统计每个学期的任务数量，供学年与学期列表复用。
     */
    private Map<Long, Long> countTasksByTerm() {
        List<Map<String, Object>> rows = schTaskMapper.selectMaps(new QueryWrapper<SchTask>()
                .select("term_id", "COUNT(*) AS task_count")
                .groupBy("term_id"));
        Map<Long, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object termId = row.get("term_id");
            Object count = row.get("task_count");
            if (termId != null && count != null) {
                result.put(Long.valueOf(termId.toString()), Long.valueOf(count.toString()));
            }
        }
        return result;
    }

    /**
     * 同一时刻只允许一个当前学年。
     */
    private void clearOtherCurrent(Long id) {
        LambdaQueryWrapper<OrgSchoolYear> wrapper = new LambdaQueryWrapper<>();
        wrapper.ne(OrgSchoolYear::getId, id).eq(OrgSchoolYear::getIsCurrent, 1);
        for (OrgSchoolYear other : list(wrapper)) {
            other.setIsCurrent(0);
            updateById(other);
        }
    }

    private void validateDates(OrgSchoolYearSaveRequest request) {
        if (request.getEndDate() == null || request.getStartDate() == null) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "学年起止日期不能为空");
        }
        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "学年结束日期必须晚于开始日期");
        }
    }

    private void validateYearCodeUnique(Long id, String yearCode) {
        LambdaQueryWrapper<OrgSchoolYear> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrgSchoolYear::getYearCode, yearCode)
                .ne(id != null, OrgSchoolYear::getId, id);
        if (count(wrapper) > 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "学年编码已存在");
        }
    }

    private OrgSchoolYear getYearOrThrow(Long id) {
        OrgSchoolYear year = getById(id);
        if (year == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学年不存在");
        }
        return year;
    }
}
