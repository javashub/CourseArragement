package com.lyk.coursearrange.schedule.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lyk.coursearrange.common.ServerResponse;
import com.lyk.coursearrange.common.enums.ResultCode;
import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.entity.request.ClassTaskDTO;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.service.OrgTermService;
import com.lyk.coursearrange.resource.entity.ResClassroom;
import com.lyk.coursearrange.resource.entity.ResTeacher;
import com.lyk.coursearrange.resource.service.ResClassroomService;
import com.lyk.coursearrange.resource.service.ResTeacherService;
import com.lyk.coursearrange.resource.util.ClassForbiddenTimeSlotUtils;
import com.lyk.coursearrange.resource.util.TeacherForbiddenTimeSlotUtils;
import com.lyk.coursearrange.schedule.entity.SchTask;
import com.lyk.coursearrange.schedule.service.AdminClassService;
import com.lyk.coursearrange.schedule.service.SchTaskService;
import com.lyk.coursearrange.schedule.util.ScheduleTaskMetaUtils;
import com.lyk.coursearrange.schedule.vo.AdminClassVO;
import com.lyk.coursearrange.schedule.vo.ScheduleTaskPageVO;
import com.lyk.coursearrange.service.ClassTaskService;
import com.lyk.coursearrange.system.config.query.ConfigScopeQuery;
import com.lyk.coursearrange.system.config.service.ScheduleConfigFacadeService;
import com.lyk.coursearrange.system.config.vo.ScheduleConfigVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 标准排课任务控制器。
 */
@Slf4j
@RestController
@RequestMapping("/api/schedule/tasks")
public class ScheduleTaskController {

    private final ClassTaskService classTaskService;
    private final SchTaskService schTaskService;
    private final ScheduleConfigFacadeService scheduleConfigFacadeService;
    private final ResTeacherService resTeacherService;
    private final AdminClassService adminClassService;
    private final OrgTermService orgTermService;
    private final ResClassroomService resClassroomService;

    public ScheduleTaskController(ClassTaskService classTaskService,
                                  SchTaskService schTaskService,
                                  ScheduleConfigFacadeService scheduleConfigFacadeService,
                                  ResTeacherService resTeacherService,
                                  AdminClassService adminClassService,
                                  OrgTermService orgTermService,
                                  ResClassroomService resClassroomService) {
        this.classTaskService = classTaskService;
        this.schTaskService = schTaskService;
        this.scheduleConfigFacadeService = scheduleConfigFacadeService;
        this.resTeacherService = resTeacherService;
        this.adminClassService = adminClassService;
        this.orgTermService = orgTermService;
        this.resClassroomService = resClassroomService;
    }

    @GetMapping("/page")
    public ServerResponse<?> page(@RequestParam(required = false) Long termId,
                                  @RequestParam(required = false) String semester,
                                  @RequestParam(defaultValue = "1") Integer pageNum,
                                  @RequestParam(defaultValue = "10") Integer pageSize,
                                  @RequestParam(required = false) String classNo,
                                  @RequestParam(required = false) String teacherNo,
                                  @RequestParam(required = false) String courseNo) {
        IPage<ScheduleTaskPageVO> standardPage = queryStandardTaskPage(termId, semester, pageNum, pageSize, classNo, teacherNo, courseNo);
        if (standardPage != null) {
            return ServerResponse.ofSuccess(standardPage);
        }
        return ServerResponse.ofSuccess(new Page<>(pageNum, pageSize, 0));
    }

    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public ServerResponse<?> save(@RequestBody ClassTaskDTO request) {
        validateTaskDuplicate(request, null);
        validateContinuousConstraint(request);
        validateTeacherForbiddenConstraint(request);
        validateClassForbiddenConstraint(request);
        validateFixedRoom(request);
        SchTask standardTask = buildStandardTask(request, new SchTask());
        if (!schTaskService.save(standardTask)) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "添加课程任务失败");
        }
        log.info("新增标准排课任务，semester={}, courseNo={}, classNo={}",
                request.getSemester(), request.getCourseNo(), request.getClassNo());
        return ServerResponse.ofSuccess("添加课程任务成功");
    }

    @PutMapping("/{id}")
    @Transactional(rollbackFor = Exception.class)
    public ServerResponse<?> update(@PathVariable("id") Long id, @RequestBody ClassTaskDTO request) {
        SchTask existingTask = schTaskService.getById(id);
        if (existingTask == null || existingTask.getDeleted() != null && existingTask.getDeleted() == 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "标准排课任务不存在");
        }
        validateTaskDuplicate(request, id);
        validateContinuousConstraint(request);
        validateTeacherForbiddenConstraint(request);
        validateClassForbiddenConstraint(request);
        validateFixedRoom(request);
        SchTask standardTask = buildStandardTask(request, existingTask);
        standardTask.setId(id);
        if (!schTaskService.updateById(standardTask)) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "修改课程任务失败");
        }
        log.info("修改标准排课任务，id={}, semester={}, courseNo={}, classNo={}",
                id, request.getSemester(), request.getCourseNo(), request.getClassNo());
        return ServerResponse.ofSuccess("修改课程任务成功");
    }

    @DeleteMapping("/{id}")
    public ServerResponse<?> delete(@PathVariable Integer id) {
        SchTask standardTask = schTaskService.getById(id.longValue());
        if (standardTask != null && (standardTask.getDeleted() == null || standardTask.getDeleted() == 0)
                && schTaskService.removeById(standardTask.getId())) {
            return ServerResponse.ofSuccess("删除成功");
        }
        throw new BusinessException(ResultCode.NOT_FOUND, "标准排课任务不存在");
    }

    @DeleteMapping("/standard/{id}")
    public ServerResponse<?> deleteStandard(@PathVariable Long id) {
        SchTask task = schTaskService.getById(id);
        if (task == null || task.getDeleted() != null && task.getDeleted() == 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "标准排课任务不存在");
        }
        if (schTaskService.removeById(id)) {
            return ServerResponse.ofSuccess("删除成功");
        }
        throw new BusinessException(ResultCode.SYSTEM_ERROR, "删除失败");
    }

    @GetMapping("/semesters")
    public ServerResponse<?> listSemesters() {
        return ServerResponse.ofSuccess(listStandardSemesters());
    }

    @PostMapping("/executions")
    public ServerResponse<?> createExecution(@RequestParam(required = false) Long termId,
                                             @RequestParam(required = false) String semester) {
        log.info("开始执行标准排课任务，termId={}, semester={}", termId, semester);
        return classTaskService.classScheduling(termId, semester);
    }

    @GetMapping("/executions")
    public ServerResponse<?> listExecutions(@RequestParam(required = false) Long termId,
                                            @RequestParam(required = false) String semester,
                                            @RequestParam(defaultValue = "10") Integer limit) {
        return ServerResponse.ofSuccess(classTaskService.listRecentExecuteLogs(termId, semester, limit));
    }

    @GetMapping("/executions/{runLogId}")
    public ServerResponse<?> getExecutionDetail(@PathVariable Long runLogId) {
        return ServerResponse.ofSuccess(classTaskService.getExecutionDetail(runLogId));
    }

    @PostMapping("/arrange")
    public ServerResponse<?> arrange(@RequestParam(required = false) Long termId,
                                     @RequestParam(required = false) String semester) {
        return createExecution(termId, semester);
    }

    @GetMapping("/logs")
    public ServerResponse<?> logs(@RequestParam(required = false) Long termId,
                                  @RequestParam(required = false) String semester,
                                  @RequestParam(defaultValue = "10") Integer limit) {
        return listExecutions(termId, semester, limit);
    }

    /**
     * 步骤说明：
     * 1. 优先从标准 sch_task 中读取任务。
     * 2. 再把标准任务转换成当前页面所需的表格字段结构。
     */
    private IPage<ScheduleTaskPageVO> queryStandardTaskPage(Long termId,
                                                            String semester,
                                                            Integer pageNum,
                                                            Integer pageSize,
                                                            String classNo,
                                                            String teacherNo,
                                                            String courseNo) {
        LambdaQueryWrapper<SchTask> wrapper = new LambdaQueryWrapper<SchTask>()
                .eq(SchTask::getDeleted, 0)
                .eq(termId != null && termId > 0, SchTask::getTermId, termId)
                .eq(termId == null || termId <= 0, SchTask::getDeleted, 0)
                .like(termId == null || termId <= 0, SchTask::getRemark, "semester=" + semester)
                .like(classNo != null && !classNo.isBlank(), SchTask::getRemark, ",classNo=" + ScheduleTaskMetaUtils.safe(classNo) + ",")
                .like(teacherNo != null && !teacherNo.isBlank(), SchTask::getRemark, ",teacherNo=" + ScheduleTaskMetaUtils.safe(teacherNo) + ",")
                .like(courseNo != null && !courseNo.isBlank(), SchTask::getRemark, ",courseNo=" + ScheduleTaskMetaUtils.safe(courseNo) + ",")
                .orderByDesc(SchTask::getUpdatedAt)
                .orderByDesc(SchTask::getId);
        Page<SchTask> taskPage = schTaskService.page(new Page<>(pageNum, pageSize), wrapper);
        if (taskPage.getTotal() <= 0) {
            return new Page<>(pageNum, pageSize, 0);
        }

        List<ScheduleTaskPageVO> filteredRecords = taskPage.getRecords().stream()
                .map(this::buildStandardTaskVO)
                .filter(item -> matchesFilters(item, classNo, teacherNo, courseNo))
                .toList();
        long total = taskPage.getTotal();
        if (filteredRecords.size() != taskPage.getRecords().size()) {
            total = filteredRecords.size();
        }

        Page<ScheduleTaskPageVO> resultPage = new Page<>(taskPage.getCurrent(), taskPage.getSize(), total);
        resultPage.setRecords(filteredRecords);
        return resultPage;
    }

    private ScheduleTaskPageVO buildStandardTaskVO(SchTask task) {
        Map<String, String> meta = ScheduleTaskMetaUtils.parseTaskRemark(task.getRemark());
        ScheduleTaskPageVO vo = new ScheduleTaskPageVO();
        vo.setId(task.getId() == null ? null : task.getId().intValue());
        vo.setStandardId(task.getId());
        vo.setSemester(meta.getOrDefault("semester", ""));
        vo.setGradeNo(meta.getOrDefault("gradeNo", ""));
        vo.setClassNo(meta.getOrDefault("classNo", ""));
        vo.setCourseNo(meta.getOrDefault("courseNo", ""));
        vo.setCourseName(meta.getOrDefault("courseName", ""));
        vo.setTeacherNo(meta.getOrDefault("teacherNo", ""));
        vo.setTeacherName(meta.getOrDefault("teacherName", ""));
        vo.setCourseAttr(meta.getOrDefault("courseAttr", ""));
        vo.setStudentNum(task.getStudentCount());
        vo.setWeeksNumber(task.getWeekHours());
        vo.setWeeksSum(calculateWeeksSum(task));
        vo.setIsFix(task.getNeedFixedTime() != null && task.getNeedFixedTime() == 1 ? "1" : "0");
        vo.setNeedContinuous(task.getNeedContinuous() != null && task.getNeedContinuous() == 1 ? 1 : 0);
        vo.setContinuousSize(task.getContinuousSize() == null || task.getContinuousSize() <= 0 ? 1 : task.getContinuousSize());
        vo.setPriorityLevel(normalizePriorityLevel(task.getPriorityLevel()));
        vo.setClassTime(toLegacyClassTime(task.getFixedWeekdayNo(), task.getFixedPeriodNo()));
        return vo;
    }

    private Set<String> listStandardSemesters() {
        // 学期下拉以学期档案为准：未建任务的学期也要出现，停用学期不出现
        List<OrgTerm> terms = orgTermService.list(new LambdaQueryWrapper<OrgTerm>()
                .eq(OrgTerm::getStatus, 1)
                .isNotNull(OrgTerm::getSemesterText)
                .orderByDesc(OrgTerm::getIsCurrent)
                .orderByDesc(OrgTerm::getStartDate));
        if (!terms.isEmpty()) {
            return terms.stream()
                    .map(OrgTerm::getSemesterText)
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
        // 学期档案为空时回退旧的备注解析，避免空库直接没有任何选项
        LambdaQueryWrapper<SchTask> wrapper = new LambdaQueryWrapper<SchTask>()
                .eq(SchTask::getDeleted, 0)
                .select(SchTask::getRemark)
                .orderByDesc(SchTask::getUpdatedAt);
        return schTaskService.list(wrapper).stream()
                .map(SchTask::getRemark)
                .map(ScheduleTaskMetaUtils::parseTaskRemark)
                .map(meta -> meta.get("semester"))
                .filter(item -> item != null && !item.isBlank())
                .collect(Collectors.toSet());
    }

    private Integer calculateWeeksSum(SchTask task) {
        if (task.getTotalHours() == null || task.getWeekHours() == null || task.getWeekHours() <= 0) {
            return 0;
        }
        return task.getTotalHours() / task.getWeekHours();
    }

    private boolean matchesFilters(ScheduleTaskPageVO item, String classNo, String teacherNo, String courseNo) {
        return matches(item.getClassNo(), classNo)
                && matches(item.getTeacherNo(), teacherNo)
                && matches(item.getCourseNo(), courseNo);
    }

    private boolean matches(String actualValue, String expectedValue) {
        return expectedValue == null || expectedValue.isBlank() || expectedValue.equals(actualValue);
    }

    private String toLegacyClassTime(Integer weekdayNo, Integer periodNo) {
        return ScheduleTaskMetaUtils.buildClassTime(weekdayNo, periodNo);
    }

    private void validateTaskDuplicate(ClassTaskDTO request, Long currentTaskId) {
        String taskCode = ScheduleTaskMetaUtils.buildTaskCode(request);
        LambdaQueryWrapper<SchTask> wrapper = new LambdaQueryWrapper<SchTask>()
                .eq(SchTask::getTaskCode, taskCode)
                .eq(SchTask::getDeleted, 0)
                .ne(currentTaskId != null, SchTask::getId, currentTaskId)
                .last("limit 1");
        if (schTaskService.getOne(wrapper, false) != null) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "相同班级、课程、教师、学期的任务已存在");
        }
    }

    private void validateTeacherForbiddenConstraint(ClassTaskDTO request) {
        if (!Objects.equals("1", request.getIsFix()) || request.getTeacherNo() == null || request.getTeacherNo().isBlank()) {
            return;
        }
        ResTeacher teacher = resTeacherService.getOne(new LambdaQueryWrapper<ResTeacher>()
                .eq(ResTeacher::getDeleted, 0)
                .eq(ResTeacher::getTeacherCode, request.getTeacherNo())
                .last("limit 1"), false);
        if (teacher == null) {
            return;
        }
        List<String> forbiddenTimeSlots = TeacherForbiddenTimeSlotUtils.parse(teacher.getForbiddenTimeSlots());
        if (forbiddenTimeSlots.isEmpty()) {
            return;
        }
        for (String classTime : splitClassTimes(request.getClassTime())) {
            if (forbiddenTimeSlots.contains(classTime)) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR,
                        String.format("教师 %s 在时间片 %s 已配置禁排，请调整固定时间或教师约束",
                                request.getTeacherName() == null || request.getTeacherName().isBlank() ? request.getTeacherNo() : request.getTeacherName(),
                                classTime));
            }
        }
    }

    private void validateClassForbiddenConstraint(ClassTaskDTO request) {
        if (!Objects.equals("1", request.getIsFix()) || request.getClassNo() == null || request.getClassNo().isBlank()) {
            return;
        }
        AdminClassVO adminClass = adminClassService.getClassByCode(request.getClassNo());
        if (adminClass == null) {
            return;
        }
        List<String> forbiddenTimeSlots = ClassForbiddenTimeSlotUtils.parse(adminClass.getForbiddenTimeSlots());
        if (forbiddenTimeSlots.isEmpty()) {
            return;
        }
        for (String classTime : splitClassTimes(request.getClassTime())) {
            if (forbiddenTimeSlots.contains(classTime)) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR,
                        String.format("班级 %s 在时间片 %s 已配置禁排，请调整固定时间或班级约束",
                                request.getClassNo(), classTime));
            }
        }
    }

    private List<String> splitClassTimes(String classTime) {
        if (classTime == null || classTime.isBlank()) {
            return List.of();
        }
        if (classTime.contains(",") || classTime.contains("，")) {
            return java.util.Arrays.stream(classTime.split("[,，]"))
                    .map(String::trim)
                    .filter(item -> !item.isBlank())
                    .toList();
        }
        if (classTime.length() <= 4) {
            return List.of(classTime);
        }
        List<String> result = new java.util.ArrayList<>();
        if (classTime.length() % 4 == 0) {
            for (int i = 0; i + 3 < classTime.length(); i += 4) {
                result.add(classTime.substring(i, i + 4));
            }
            return result;
        }
        for (int i = 0; i + 1 < classTime.length(); i += 2) {
            result.add(classTime.substring(i, i + 2));
        }
        return result;
    }

    /**
     * 解析任务所属学期。
     * 顺序：termId → 学期文本 → 当前学期；都取不到时返回 null，由调用方写 0 兼容旧数据。
     *
     * @param request 任务请求
     * @return 学期实体或 null
     */
    private OrgTerm resolveTerm(ClassTaskDTO request) {
        if (request.getTermId() != null) {
            OrgTerm term = orgTermService.getById(request.getTermId());
            if (term != null) {
                return term;
            }
        }
        if (StringUtils.isNotBlank(request.getSemester())) {
            OrgTerm term = orgTermService.getOne(new LambdaQueryWrapper<OrgTerm>()
                    .eq(OrgTerm::getSemesterText, request.getSemester().trim())
                    .last("LIMIT 1"), false);
            if (term != null) {
                return term;
            }
        }
        return orgTermService.getCurrentTerm();
    }

    /**
     * 决定写入备注的学期文本：请求带了就用请求的，否则用解析到的学期。
     *
     * @param request 任务请求
     * @param term    解析到的学期
     * @return 学期文本
     */
    private String resolveSemesterText(ClassTaskDTO request, OrgTerm term) {
        if (StringUtils.isNotBlank(request.getSemester())) {
            return request.getSemester().trim();
        }
        return term == null ? "" : term.getSemesterText();
    }

    /**
     * 校验固定教室：开启固定教室时教室必须存在且启用，座位要能容纳任务人数。
     *
     * @param request 任务请求
     */
    private void validateFixedRoom(ClassTaskDTO request) {
        int needFixedRoom = request.getNeedFixedRoom() != null && request.getNeedFixedRoom() == 1 ? 1 : 0;
        if (needFixedRoom == 0) {
            return;
        }
        if (request.getFixedRoomId() == null || request.getFixedRoomId() <= 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "固定教室任务必须选择教室");
        }
        if (resClassroomService == null) {
            return;
        }
        ResClassroom classroom = resClassroomService.getById(request.getFixedRoomId());
        if (classroom == null || (classroom.getDeleted() != null && classroom.getDeleted() == 1)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "固定教室不存在");
        }
        if (classroom.getStatus() != null && classroom.getStatus() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "固定教室已停用，不能用于排课");
        }
        int students = request.getStudentNum() == null ? 0 : request.getStudentNum();
        int seats = classroom.getSeatCount() == null ? 0 : classroom.getSeatCount();
        if (students > 0 && seats > 0 && seats < students) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR,
                    String.format("固定教室座位数 %s 小于上课人数 %s", seats, students));
        }
    }

    private SchTask buildStandardTask(ClassTaskDTO request, SchTask task) {
        int needContinuous = request.getNeedContinuous() != null && request.getNeedContinuous() == 1 ? 1 : 0;
        int continuousSize = needContinuous == 1
                ? Math.max(2, request.getContinuousSize() == null ? 2 : request.getContinuousSize())
                : 1;
        task.setTaskCode(ScheduleTaskMetaUtils.buildTaskCode(request));
        // 学期主键来自学期档案：优先 termId，其次学期文本，最后回退当前学期，避免再写 0
        OrgTerm term = resolveTerm(request);
        task.setSchoolYearId(term == null || term.getSchoolYearId() == null ? 0L : term.getSchoolYearId());
        task.setTermId(term == null ? 0L : term.getId());
        task.setStageId(0L);
        task.setCourseId(0L);
        task.setTeacherId(0L);
        task.setStudentCount(request.getStudentNum() == null ? 0 : request.getStudentNum());
        task.setWeekHours(request.getWeeksNumber() == null ? 0 : request.getWeeksNumber());
        task.setTotalHours((request.getWeeksNumber() == null || request.getWeeksSum() == null)
                ? 0
                : request.getWeeksNumber() * request.getWeeksSum());
        task.setNeedContinuous(needContinuous);
        task.setContinuousSize(continuousSize);
        task.setNeedFixedRoom(request.getNeedFixedRoom() != null && request.getNeedFixedRoom() == 1 ? 1 : 0);
        task.setFixedRoomId(task.getNeedFixedRoom() == 1 ? request.getFixedRoomId() : null);
        task.setNeedFixedTime("1".equals(request.getIsFix()) ? 1 : 0);
        task.setFixedWeekdayNo(ScheduleTaskMetaUtils.resolveWeekdayNo(request.getClassTime()));
        task.setFixedPeriodNo(ScheduleTaskMetaUtils.resolvePeriodNo(request.getClassTime()));
        task.setPriorityLevel(normalizePriorityLevel(request.getPriorityLevel()));
        task.setAllowConflict(0);
        task.setTaskStatus("PENDING");
        task.setSourceType("MANUAL");
        task.setStatus(1);
        task.setRemark("semester=" + ScheduleTaskMetaUtils.safe(resolveSemesterText(request, term))
                + ",classNo=" + ScheduleTaskMetaUtils.safe(request.getClassNo())
                + ",courseNo=" + ScheduleTaskMetaUtils.safe(request.getCourseNo())
                + ",teacherNo=" + ScheduleTaskMetaUtils.safe(request.getTeacherNo())
                + ",gradeNo=" + ScheduleTaskMetaUtils.safe(request.getGradeNo())
                + ",courseName=" + ScheduleTaskMetaUtils.safe(request.getCourseName())
                + ",courseAttr=" + ScheduleTaskMetaUtils.safe(request.getCourseAttr())
                + ",teacherName=" + ScheduleTaskMetaUtils.safe(request.getTeacherName()));
        return task;
    }

    private void validateContinuousConstraint(ClassTaskDTO request) {
        int needContinuous = request.getNeedContinuous() != null && request.getNeedContinuous() == 1 ? 1 : 0;
        int continuousSize = request.getContinuousSize() == null ? 0 : request.getContinuousSize();
        if (needContinuous == 0) {
            return;
        }
        if (continuousSize < 2) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "连堂任务的连堂节数不能小于 2");
        }
        ScheduleConfigVO config = scheduleConfigFacadeService == null
                ? null
                : scheduleConfigFacadeService.getScheduleConfig(new ConfigScopeQuery());
        Integer defaultContinuousLimit = config == null || config.getScheduleRule() == null
                ? null
                : config.getScheduleRule().getDefaultContinuousLimit();
        if (defaultContinuousLimit != null && defaultContinuousLimit > 0 && continuousSize > defaultContinuousLimit) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR,
                    "连堂节数不能超过当前排课规则允许的上限 " + defaultContinuousLimit);
        }
    }

    private int normalizePriorityLevel(Integer priorityLevel) {
        if (priorityLevel == null) {
            return 5;
        }
        return Math.max(1, Math.min(priorityLevel, 9));
    }
}
