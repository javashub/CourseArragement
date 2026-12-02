package com.lyk.coursearrange.schedule.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lyk.coursearrange.common.enums.ResultCode;
import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.resource.entity.ResClassroom;
import com.lyk.coursearrange.resource.service.ResClassroomService;
import com.lyk.coursearrange.schedule.engine.model.SchedulingAssignment;
import com.lyk.coursearrange.schedule.entity.SchScheduleResult;
import com.lyk.coursearrange.schedule.service.SchScheduleResultService;
import com.lyk.coursearrange.schedule.service.ScheduleResultWriteService;
import com.lyk.coursearrange.schedule.service.SchTaskService;
import com.lyk.coursearrange.schedule.support.AcademicPeriodResolver;
import com.lyk.coursearrange.schedule.vo.SchedulingTaskInput;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 标准课表结果写服务实现。
 */
@Service
public class ScheduleResultWriteServiceImpl implements ScheduleResultWriteService {

    private final SchScheduleResultService resultService;
    private final ResClassroomService resClassroomService;
    private final SchTaskService schTaskService;
    private final AcademicPeriodResolver academicPeriodResolver;

    public ScheduleResultWriteServiceImpl(SchScheduleResultService resultService,
                                          ResClassroomService resClassroomService,
                                          SchTaskService schTaskService,
                                          AcademicPeriodResolver academicPeriodResolver) {
        this.resultService = resultService;
        this.resClassroomService = resClassroomService;
        this.schTaskService = schTaskService;
        this.academicPeriodResolver = academicPeriodResolver;
    }

    @Override
    public void replaceScheduleResults(OrgTerm term,
                                       String semesterText,
                                       Long runLogId,
                                       List<SchedulingTaskInput> schedulingTasks,
                                       List<SchedulingAssignment> assignments) {
        Map<String, Long> classroomIdMap = buildClassroomIdMap(assignments);
        Map<Long, com.lyk.coursearrange.schedule.entity.SchTask> taskMap = loadTaskMap(assignments);

        // 清理旧结果：有学期主键按主键删，迁移期没有主键时才回退备注
        LambdaQueryWrapper<SchScheduleResult> removeWrapper = new LambdaQueryWrapper<>();
        if (term != null && term.getId() != null) {
            removeWrapper.eq(SchScheduleResult::getTermId, term.getId());
        } else {
            removeWrapper.eq(SchScheduleResult::getRemark, semesterText);
        }
        resultService.remove(removeWrapper);

        for (SchedulingAssignment assignment : assignments) {
            SchScheduleResult result = new SchScheduleResult();
            result.setRunLogId(runLogId);
            result.setTaskId(assignment.getTaskId());
            // 学年学期来自任务，任务缺失时回退本次排课的学期；两者都没有则拒绝写入
            com.lyk.coursearrange.schedule.entity.SchTask sourceTask = taskMap.get(assignment.getTaskId());
            Long termId = sourceTask != null && sourceTask.getTermId() != null && sourceTask.getTermId() > 0
                    ? sourceTask.getTermId()
                    : (term == null ? null : term.getId());
            Long schoolYearId = sourceTask != null && sourceTask.getSchoolYearId() != null
                    && sourceTask.getSchoolYearId() > 0
                    ? sourceTask.getSchoolYearId()
                    : (term == null ? null : term.getSchoolYearId());
            if (termId == null || termId == 0) {
                OrgTerm resolved = academicPeriodResolver.resolveForQuery(null, semesterText);
                if (resolved != null) {
                    termId = resolved.getId();
                    schoolYearId = resolved.getSchoolYearId();
                }
            }
            if (termId == null || termId == 0) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR,
                        "排课结果缺少学期：" + assignment.getTaskCode() + "（任务未绑定学期且学期文本无法解析）");
            }
            result.setSchoolYearId(schoolYearId == null ? 0L : schoolYearId);
            result.setTermId(termId);
            result.setStageId(0L);
            result.setCourseId(0L);
            result.setTeacherId(0L);
            result.setClassroomId(classroomIdMap.getOrDefault(assignment.getClassroomCode(), 0L));
            result.setWeekdayNo(assignment.getWeekdayNo());
            result.setPeriodNo(assignment.getPeriodNo());
            result.setWeekRangeType("ALL");
            result.setIsLocked(0);
            result.setSourceType("AUTO");
            result.setConflictFlag(0);
            result.setStatus(1);
            result.setRemark(semesterText);
            resultService.save(result);
        }
    }

    /**
     * 批量加载本次结果涉及的任务，用于复制学年学期。
     *
     * @param assignments 算法分配结果
     * @return 任务主键到任务的映射
     */
    private Map<Long, com.lyk.coursearrange.schedule.entity.SchTask> loadTaskMap(
            List<SchedulingAssignment> assignments) {
        List<Long> taskIds = assignments.stream()
                .map(SchedulingAssignment::getTaskId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
        Map<Long, com.lyk.coursearrange.schedule.entity.SchTask> result = new HashMap<>();
        if (taskIds.isEmpty()) {
            return result;
        }
        for (com.lyk.coursearrange.schedule.entity.SchTask task : schTaskService.listByIds(taskIds)) {
            result.put(task.getId(), task);
        }
        return result;
    }

    private Map<String, Long> buildClassroomIdMap(List<SchedulingAssignment> assignments) {
        if (assignments == null || assignments.isEmpty()) {
            return Map.of();
        }
        List<String> classroomCodes = assignments.stream()
                .map(SchedulingAssignment::getClassroomCode)
                .filter(code -> code != null && !code.isBlank())
                .distinct()
                .toList();
        if (classroomCodes.isEmpty()) {
            return Map.of();
        }
        return resClassroomService.list(new LambdaQueryWrapper<ResClassroom>()
                        .eq(ResClassroom::getDeleted, 0)
                        .in(ResClassroom::getClassroomCode, classroomCodes))
                .stream()
                .collect(java.util.stream.Collectors.toMap(ResClassroom::getClassroomCode, ResClassroom::getId, (left, right) -> left));
    }
}
