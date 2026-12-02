package com.lyk.coursearrange.dashboard.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lyk.coursearrange.dashboard.service.DashboardOverviewService;
import com.lyk.coursearrange.dashboard.vo.DashboardOverviewVO;
import com.lyk.coursearrange.dashboard.vo.DashboardRecentAdjustmentVO;
import com.lyk.coursearrange.dashboard.vo.DashboardRecentTaskVO;
import com.lyk.coursearrange.dashboard.vo.DashboardResourceCountsVO;
import com.lyk.coursearrange.dashboard.vo.DashboardTaskStatsVO;
import com.lyk.coursearrange.dashboard.vo.DashboardTimetableItemVO;
import com.lyk.coursearrange.dashboard.vo.DashboardTodayTimetableVO;
import com.lyk.coursearrange.resource.entity.ResClassroom;
import com.lyk.coursearrange.resource.entity.ResTeacher;
import com.lyk.coursearrange.resource.service.ResClassroomService;
import com.lyk.coursearrange.resource.service.ResTeacherService;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.service.OrgTermService;
import com.lyk.coursearrange.schedule.engine.model.SchedulingFailureCode;
import com.lyk.coursearrange.schedule.engine.model.UnscheduledTaskDetail;
import com.lyk.coursearrange.schedule.entity.SchScheduleAdjustLog;
import com.lyk.coursearrange.schedule.entity.SchScheduleResult;
import com.lyk.coursearrange.schedule.entity.SchScheduleRunLog;
import com.lyk.coursearrange.schedule.entity.SchTask;
import com.lyk.coursearrange.schedule.service.AdminClassService;
import com.lyk.coursearrange.schedule.service.SchScheduleAdjustLogService;
import com.lyk.coursearrange.schedule.service.SchScheduleResultService;
import com.lyk.coursearrange.schedule.service.SchScheduleRunDetailService;
import com.lyk.coursearrange.schedule.service.SchScheduleRunLogService;
import com.lyk.coursearrange.schedule.service.SchTaskService;
import com.lyk.coursearrange.schedule.util.ScheduleTaskMetaUtils;
import com.lyk.coursearrange.schedule.vo.AdminClassVO;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlot;
import com.lyk.coursearrange.system.config.service.CfgTimeSlotService;
import com.lyk.coursearrange.system.rbac.entity.SysUser;
import com.lyk.coursearrange.system.rbac.service.SysUserService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 工作台总览服务实现。
 *
 * 数据口径说明：
 * 1. 当前学期以学期档案（org_term.is_current）为准，档案缺失时才回退最近任务或最近课表结果。
 * 2. 任务、课表结果、执行日志与调课日志都按 term_id 过滤，不再用 remark 里的学期文本。
 * 3. 冲突数取最近一次执行（sch_schedule_run_log）中原因码为教师/班级/教室冲突的失败任务数。
 * 4. 全程只读，不写 sch_task / sch_schedule_result / 调课日志。
 */
@Service
public class DashboardOverviewServiceImpl implements DashboardOverviewService {

    private static final int RECENT_LIMIT = 10;

    private static final Set<String> CONFLICT_REASON_CODES = Set.of(
            SchedulingFailureCode.TEACHER_CONFLICT.name(),
            SchedulingFailureCode.CLASS_CONFLICT.name(),
            SchedulingFailureCode.CLASSROOM_CONFLICT.name());

    private final SchTaskService schTaskService;
    private final SchScheduleResultService schScheduleResultService;
    private final SchScheduleAdjustLogService schScheduleAdjustLogService;
    private final SchScheduleRunLogService schScheduleRunLogService;
    private final SchScheduleRunDetailService schScheduleRunDetailService;
    private final SysUserService sysUserService;
    private final AdminClassService adminClassService;
    private final ResTeacherService resTeacherService;
    private final ResClassroomService resClassroomService;
    private final CfgTimeSlotService cfgTimeSlotService;
    private final OrgTermService orgTermService;

    public DashboardOverviewServiceImpl(SchTaskService schTaskService,
                                        SchScheduleResultService schScheduleResultService,
                                        SchScheduleAdjustLogService schScheduleAdjustLogService,
                                        SchScheduleRunLogService schScheduleRunLogService,
                                        SchScheduleRunDetailService schScheduleRunDetailService,
                                        SysUserService sysUserService,
                                        AdminClassService adminClassService,
                                        ResTeacherService resTeacherService,
                                        ResClassroomService resClassroomService,
                                        CfgTimeSlotService cfgTimeSlotService,
                                        OrgTermService orgTermService) {
        this.schTaskService = schTaskService;
        this.schScheduleResultService = schScheduleResultService;
        this.schScheduleAdjustLogService = schScheduleAdjustLogService;
        this.schScheduleRunLogService = schScheduleRunLogService;
        this.schScheduleRunDetailService = schScheduleRunDetailService;
        this.sysUserService = sysUserService;
        this.adminClassService = adminClassService;
        this.resTeacherService = resTeacherService;
        this.resClassroomService = resClassroomService;
        this.cfgTimeSlotService = cfgTimeSlotService;
        this.orgTermService = orgTermService;
    }

    @Override
    public DashboardOverviewVO getOverview(String classNo, Long termId, String semester) {
        CurrentPeriod period = resolveCurrentPeriod(termId, semester);
        OrgTerm term = period.term();
        Map<Long, Integer> conflictCounts = loadConflictCountsByTask(term);
        DashboardOverviewVO overview = new DashboardOverviewVO();
        overview.setSemester(term == null ? "" : safe(term.getSemesterText()));
        overview.setSemesterFallback(period.fallback());
        overview.setTaskStats(buildTaskStats(term, conflictCounts));
        overview.setRecentTasks(buildRecentTasks(term, conflictCounts));
        overview.setTodayTimetable(buildTodayTimetable(term, classNo));
        overview.setRecentAdjustments(buildRecentAdjustments(term));
        overview.setResourceCounts(buildResourceCounts());
        return overview;
    }

    /**
     * 当前学期：先读学期档案的当前标记，取不到再回退最近任务或最近课表结果上的学期。
     *
     * @return 当前学期与是否为回退结果
     */
    CurrentPeriod resolveCurrentPeriod(Long termId, String semesterText) {
        OrgTerm explicit = resolveExplicitTerm(termId, semesterText);
        if (explicit != null) {
            return new CurrentPeriod(explicit, false);
        }
        OrgTerm current = orgTermService.getCurrentTerm();
        if (current != null) {
            return new CurrentPeriod(current, false);
        }
        // 回退一：最近更新任务绑定的学期
        List<SchTask> latestTasks = schTaskService.list(new LambdaQueryWrapper<SchTask>()
                .eq(SchTask::getDeleted, 0)
                .orderByDesc(SchTask::getUpdatedAt)
                .orderByDesc(SchTask::getId)
                .last("limit 1"));
        if (!latestTasks.isEmpty()) {
            Long taskTermId = latestTasks.get(0).getTermId();
            if (taskTermId != null && taskTermId > 0) {
                OrgTerm term = orgTermService.getById(taskTermId);
                if (term != null) {
                    return new CurrentPeriod(term, true);
                }
            }
        }
        // 回退二：最近课表结果绑定的学期
        List<SchScheduleResult> latestResults = schScheduleResultService.list(new LambdaQueryWrapper<SchScheduleResult>()
                .eq(SchScheduleResult::getDeleted, 0)
                .orderByDesc(SchScheduleResult::getUpdatedAt)
                .orderByDesc(SchScheduleResult::getId)
                .last("limit 1"));
        if (!latestResults.isEmpty()) {
            Long resultTermId = latestResults.get(0).getTermId();
            if (resultTermId != null && resultTermId > 0) {
                OrgTerm term = orgTermService.getById(resultTermId);
                if (term != null) {
                    return new CurrentPeriod(term, true);
                }
            }
        }
        return new CurrentPeriod(null, true);
    }

    /**
     * 解析显式传入的学期，未传或查不到时返回 null（由调用方回退）。
     *
     * @param termId       学期主键
     * @param semesterText 学期文本
     * @return 学期或 null
     */
    private OrgTerm resolveExplicitTerm(Long termId, String semesterText) {
        if (termId != null && termId > 0) {
            return orgTermService.getById(termId);
        }
        if (semesterText != null && !semesterText.isBlank()) {
            return orgTermService.getOne(new LambdaQueryWrapper<OrgTerm>()
                    .eq(OrgTerm::getSemesterText, semesterText.trim())
                    .last("LIMIT 1"), false);
        }
        return null;
    }

    /**
     * 当前学期与回退标记。
     *
     * @param term     学期，可能为 null
     * @param fallback 是否来自回退
     */
    record CurrentPeriod(OrgTerm term, boolean fallback) {
    }

    DashboardTaskStatsVO buildTaskStats(OrgTerm term, Map<Long, Integer> conflictCounts) {
        DashboardTaskStatsVO stats = new DashboardTaskStatsVO();
        if (term == null) {
            return stats;
        }
        int total = (int) schTaskService.count(semesterTaskWrapper(term));
        int completed = countCompletedTasks(term);
        int conflict = conflictCounts == null ? 0 : conflictCounts.size();
        stats.setTotal(total);
        stats.setCompleted(completed);
        stats.setConflict(conflict);
        stats.setPending(Math.max(0, total - completed - conflict));
        return stats;
    }

    List<DashboardRecentTaskVO> buildRecentTasks(OrgTerm term, Map<Long, Integer> conflictCounts) {
        if (term == null) {
            return new ArrayList<>();
        }
        List<SchTask> tasks = schTaskService.list(semesterTaskWrapper(term)
                .orderByDesc(SchTask::getUpdatedAt)
                .orderByDesc(SchTask::getId)
                .last("limit " + RECENT_LIMIT));
        List<DashboardRecentTaskVO> recentTasks = new ArrayList<>(tasks.size());
        for (SchTask task : tasks) {
            Map<String, String> meta = ScheduleTaskMetaUtils.parseTaskRemark(task.getRemark());
            DashboardRecentTaskVO vo = new DashboardRecentTaskVO();
            vo.setTaskCode(task.getTaskCode());
            vo.setClassNo(meta.getOrDefault("classNo", ""));
            vo.setSemester(meta.getOrDefault("semester", safe(term.getSemesterText())));
            vo.setStatus(task.getTaskStatus());
            vo.setConflictCount(conflictCounts == null ? 0 : conflictCounts.getOrDefault(task.getId(), 0));
            vo.setUpdatedAt(task.getUpdatedAt());
            recentTasks.add(vo);
        }
        return recentTasks;
    }

    DashboardTodayTimetableVO buildTodayTimetable(OrgTerm term, String classNo) {
        DashboardTodayTimetableVO timetable = new DashboardTodayTimetableVO();
        String overrideClassNo = classNo == null ? "" : classNo.trim();
        timetable.setClassNo(overrideClassNo.isBlank() ? null : overrideClassNo);
        if (term == null) {
            return timetable;
        }
        int weekdayNo = LocalDate.now().getDayOfWeek().getValue();
        List<SchScheduleResult> results = schScheduleResultService.list(new LambdaQueryWrapper<SchScheduleResult>()
                .eq(SchScheduleResult::getDeleted, 0)
                .eq(SchScheduleResult::getTermId, term.getId())
                .eq(SchScheduleResult::getWeekdayNo, weekdayNo)
                .orderByAsc(SchScheduleResult::getPeriodNo)
                .orderByAsc(SchScheduleResult::getId));
        if (results.isEmpty()) {
            return timetable;
        }
        Map<Long, SchTask> taskMap = loadTasksByIds(results.stream()
                .map(SchScheduleResult::getTaskId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList());
        List<TimetableEntry> entries = new ArrayList<>();
        for (SchScheduleResult result : results) {
            Long taskId = result.getTaskId();
            SchTask task = taskId == null ? null : taskMap.get(taskId);
            if (task == null) {
                continue;
            }
            Map<String, String> meta = ScheduleTaskMetaUtils.parseTaskRemark(task.getRemark());
            String entryClassNo = meta.getOrDefault("classNo", "");
            if (entryClassNo.isBlank()) {
                continue;
            }
            entries.add(new TimetableEntry(entryClassNo,
                    result.getClassroomId(),
                    result.getPeriodNo(),
                    meta.getOrDefault("courseName", meta.getOrDefault("courseNo", "")),
                    meta.getOrDefault("teacherName", meta.getOrDefault("teacherNo", ""))));
        }
        if (entries.isEmpty()) {
            return timetable;
        }
        String selectedClassNo = overrideClassNo.isBlank()
                ? entries.stream().map(TimetableEntry::classNo).distinct().sorted().findFirst().orElse(null)
                : overrideClassNo;
        if (selectedClassNo == null) {
            return timetable;
        }
        timetable.setClassNo(selectedClassNo);
        List<TimetableEntry> selectedEntries = entries.stream()
                .filter(entry -> selectedClassNo.equals(entry.classNo()))
                .toList();
        if (selectedEntries.isEmpty()) {
            return timetable;
        }
        Map<Integer, CfgTimeSlot> timeSlotMap = loadTimeSlotsByPeriod(weekdayNo);
        Map<Long, String> classroomCodeMap = loadClassroomCodes(selectedEntries.stream()
                .map(TimetableEntry::classroomId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList());
        List<DashboardTimetableItemVO> items = new ArrayList<>(selectedEntries.size());
        for (TimetableEntry entry : selectedEntries) {
            CfgTimeSlot timeSlot = timeSlotMap.get(entry.periodNo());
            DashboardTimetableItemVO item = new DashboardTimetableItemVO();
            item.setPeriodIndex(entry.periodNo());
            item.setStartTime(timeSlot == null ? "" : safe(timeSlot.getStartTimeText()));
            item.setEndTime(timeSlot == null ? "" : safe(timeSlot.getEndTimeText()));
            item.setCourseName(entry.courseName());
            item.setTeacherName(entry.teacherName());
            item.setClassroomNo(entry.classroomId() == null ? "" : classroomCodeMap.getOrDefault(entry.classroomId(), ""));
            items.add(item);
        }
        timetable.setItems(items);
        return timetable;
    }

    List<DashboardRecentAdjustmentVO> buildRecentAdjustments(OrgTerm term) {
        if (term == null) {
            return new ArrayList<>();
        }
        List<SchScheduleAdjustLog> adjustLogs = schScheduleAdjustLogService.list(new LambdaQueryWrapper<SchScheduleAdjustLog>()
                .eq(SchScheduleAdjustLog::getDeleted, 0)
                .eq(SchScheduleAdjustLog::getTermId, term.getId())
                .orderByDesc(SchScheduleAdjustLog::getCreatedAt)
                .orderByDesc(SchScheduleAdjustLog::getId)
                .last("limit " + RECENT_LIMIT));
        if (adjustLogs.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, SchScheduleResult> resultMap = loadResultsByIds(adjustLogs.stream()
                .map(SchScheduleAdjustLog::getSourceResultId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList());
        Map<Long, SchTask> taskMap = loadTasksByIds(resultMap.values().stream()
                .map(SchScheduleResult::getTaskId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList());
        Map<String, String> classNameMap = loadClassNames(taskMap.values().stream()
                .map(task -> ScheduleTaskMetaUtils.parseTaskRemark(task.getRemark()).get("classNo"))
                .filter(Objects::nonNull)
                .distinct()
                .toList());
        Map<Long, String> operatorNameMap = loadOperatorNames(adjustLogs.stream()
                .map(SchScheduleAdjustLog::getOperatorUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList());
        List<DashboardRecentAdjustmentVO> adjustments = new ArrayList<>(adjustLogs.size());
        for (SchScheduleAdjustLog adjustLog : adjustLogs) {
            Long sourceResultId = adjustLog.getSourceResultId();
            SchScheduleResult result = sourceResultId == null ? null : resultMap.get(sourceResultId);
            Long taskId = result == null ? null : result.getTaskId();
            SchTask task = taskId == null ? null : taskMap.get(taskId);
            Map<String, String> meta = ScheduleTaskMetaUtils.parseTaskRemark(task == null ? "" : task.getRemark());
            String classNo = meta.getOrDefault("classNo", "");
            Long operatorUserId = adjustLog.getOperatorUserId();
            DashboardRecentAdjustmentVO vo = new DashboardRecentAdjustmentVO();
            vo.setClassName(classNameMap.getOrDefault(classNo, classNo));
            vo.setCourseName(meta.getOrDefault("courseName", meta.getOrDefault("courseNo", "")));
            vo.setBeforeClassTime(ScheduleTaskMetaUtils.buildClassTime(adjustLog.getBeforeWeekdayNo(), adjustLog.getBeforePeriodNo()));
            vo.setAfterClassTime(ScheduleTaskMetaUtils.buildClassTime(adjustLog.getAfterWeekdayNo(), adjustLog.getAfterPeriodNo()));
            vo.setOperatorName(operatorUserId == null ? "--" : operatorNameMap.getOrDefault(operatorUserId, "--"));
            vo.setCreateTime(adjustLog.getCreatedAt());
            adjustments.add(vo);
        }
        return adjustments;
    }

    DashboardResourceCountsVO buildResourceCounts() {
        DashboardResourceCountsVO counts = new DashboardResourceCountsVO();
        counts.setTeacher(resTeacherService.count(new LambdaQueryWrapper<ResTeacher>()
                .eq(ResTeacher::getDeleted, 0)));
        counts.setClassCount(adminClassService.countActiveClasses());
        counts.setClassroom(resClassroomService.count(new LambdaQueryWrapper<ResClassroom>()
                .eq(ResClassroom::getDeleted, 0)));
        return counts;
    }

    /**
     * 最近一次执行中，各任务的冲突次数；无执行日志时为空。
     */
    Map<Long, Integer> loadConflictCountsByTask(OrgTerm term) {
        if (term == null) {
            return new LinkedHashMap<>();
        }
        SchScheduleRunLog latestRun = schScheduleRunLogService.getOne(new LambdaQueryWrapper<SchScheduleRunLog>()
                .eq(SchScheduleRunLog::getDeleted, 0)
                .eq(SchScheduleRunLog::getTermId, term.getId())
                .orderByDesc(SchScheduleRunLog::getCreatedAt)
                .orderByDesc(SchScheduleRunLog::getId)
                .last("limit 1"), false);
        if (latestRun == null || latestRun.getId() == null) {
            return new LinkedHashMap<>();
        }
        List<UnscheduledTaskDetail> details = schScheduleRunDetailService.listByRunLogId(latestRun.getId());
        if (details == null || details.isEmpty()) {
            return new LinkedHashMap<>();
        }
        Map<Long, Integer> conflictCounts = new LinkedHashMap<>();
        for (UnscheduledTaskDetail detail : details) {
            if (detail == null || detail.getTaskId() == null || !isConflictReason(detail.getReasonCode())) {
                continue;
            }
            conflictCounts.merge(detail.getTaskId(), 1, Integer::sum);
        }
        return conflictCounts;
    }

    private int countCompletedTasks(OrgTerm term) {
        List<SchScheduleResult> results = schScheduleResultService.list(new LambdaQueryWrapper<SchScheduleResult>()
                .eq(SchScheduleResult::getDeleted, 0)
                .eq(SchScheduleResult::getTermId, term.getId()));
        return (int) results.stream()
                .map(SchScheduleResult::getTaskId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .count();
    }

    private Map<Long, SchTask> loadTasksByIds(List<Long> taskIds) {
        if (taskIds == null || taskIds.isEmpty()) {
            return Map.of();
        }
        return schTaskService.listByIds(taskIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(SchTask::getId, Function.identity(), (left, right) -> left));
    }

    private Map<Long, SchScheduleResult> loadResultsByIds(List<Long> resultIds) {
        if (resultIds == null || resultIds.isEmpty()) {
            return Map.of();
        }
        return schScheduleResultService.listByIds(resultIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(SchScheduleResult::getId, Function.identity(), (left, right) -> left));
    }

    private Map<Integer, CfgTimeSlot> loadTimeSlotsByPeriod(int weekdayNo) {
        List<CfgTimeSlot> timeSlots = cfgTimeSlotService.list(new LambdaQueryWrapper<CfgTimeSlot>()
                .eq(CfgTimeSlot::getDeleted, 0)
                .eq(CfgTimeSlot::getWeekdayNo, weekdayNo));
        Map<Integer, CfgTimeSlot> timeSlotMap = new LinkedHashMap<>();
        for (CfgTimeSlot timeSlot : timeSlots) {
            if (timeSlot.getPeriodNo() == null) {
                continue;
            }
            timeSlotMap.putIfAbsent(timeSlot.getPeriodNo(), timeSlot);
        }
        return timeSlotMap;
    }

    private Map<Long, String> loadClassroomCodes(List<Long> classroomIds) {
        if (classroomIds.isEmpty()) {
            return Map.of();
        }
        return resClassroomService.listByIds(classroomIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(ResClassroom::getId, ResClassroom::getClassroomCode, (left, right) -> left));
    }

    private Map<String, String> loadClassNames(List<String> classNos) {
        if (classNos.isEmpty()) {
            return Map.of();
        }
        List<AdminClassVO> classes = adminClassService.listClassesByCodes(classNos);
        if (classes == null || classes.isEmpty()) {
            return Map.of();
        }
        return classes.stream()
                .filter(item -> item != null && item.getClassNo() != null)
                .collect(Collectors.toMap(AdminClassVO::getClassNo,
                        item -> item.getClassName() == null ? item.getClassNo() : item.getClassName(),
                        (left, right) -> left));
    }

    private Map<Long, String> loadOperatorNames(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return sysUserService.listByIds(userIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(SysUser::getId, this::resolveOperatorName, (left, right) -> left));
    }

    private String resolveOperatorName(SysUser user) {
        if (user.getDisplayName() != null && !user.getDisplayName().isBlank()) {
            return user.getDisplayName();
        }
        if (user.getRealName() != null && !user.getRealName().isBlank()) {
            return user.getRealName();
        }
        return user.getUsername() == null ? "--" : user.getUsername();
    }

    /**
     * 任务查询条件：按学期主键过滤；学期为空时回退备注里的学期文本，保证迁移期可用。
     */
    private LambdaQueryWrapper<SchTask> semesterTaskWrapper(OrgTerm term) {
        LambdaQueryWrapper<SchTask> wrapper = new LambdaQueryWrapper<SchTask>()
                .eq(SchTask::getDeleted, 0);
        if (term != null && term.getId() != null) {
            wrapper.eq(SchTask::getTermId, term.getId());
        } else if (term != null && hasSemester(term.getSemesterText())) {
            wrapper.like(SchTask::getRemark, "semester=" + term.getSemesterText());
        }
        return wrapper;
    }

    private boolean isConflictReason(String reasonCode) {
        return reasonCode != null && CONFLICT_REASON_CODES.contains(reasonCode);
    }

    private boolean hasSemester(String semester) {
        return semester != null && !semester.isBlank();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    /**
     * 今日课表中间态：班级 + 节次 + 课程/教师。
     */
    private record TimetableEntry(String classNo,
                                  Long classroomId,
                                  Integer periodNo,
                                  String courseName,
                                  String teacherName) {
    }
}
