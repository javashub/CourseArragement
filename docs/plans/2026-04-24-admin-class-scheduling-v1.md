# 行政班排课 V1 Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 把当前排课算法完善到可稳定支持传统行政班排课，在干净数据下能生成无教师/班级/教室硬冲突的标准课表，并在脏数据下给出明确失败原因。

**Architecture:** 保持现有“双阶段”结构不变：`ClassTaskServiceImpl` 继续负责读取任务、组装请求、落库与日志；`FeasibleSolutionBuilder` 负责行政班场景下的主排布；`GeneticScheduleOptimizer` 只做第二阶段补排和轻量优化。新增一层“排课前预校验”，先拦截不可能排成的固定约束冲突，再增强第一阶段的候选评分、局部换位和日分布策略。

**Tech Stack:** Java 17, Spring Boot 2.7.x, MyBatis-Plus, JUnit 5, Mockito, MySQL 8

---

## Implementation Notes

- 本计划只覆盖“传统行政班排课 V1”，不扩展走班、跨校区联合排课、复杂遗传目标优化。
- 注入继续遵守仓库规范，统一使用 `@Resource`，不要引入 `@Autowired`。
- 先写失败测试，再写最小实现，再跑定向测试，最后再扩测试范围。
- 课表时间片继续复用当前统一编码：优先使用四位 `WWPP`，兼容旧 `01..25`。
- 不要重用旧 `ClassTaskServiceImpl` 里基于字符串基因拼接的遗留算法实现，只参考约束思想。

### Task 1: 锁定行政班排课目标场景

**Files:**
- Create: `src/test/java/com/lyk/coursearrange/schedule/engine/AdministrativeClassSchedulingScenarioTest.java`
- Modify: `src/test/java/com/lyk/coursearrange/schedule/engine/FeasibleSolutionBuilderTest.java`
- Modify: `src/test/java/com/lyk/coursearrange/schedule/engine/StandardSchedulingEngineTest.java`

**Step 1: Write the failing scenario tests**

```java
package com.lyk.coursearrange.schedule.engine;

import com.lyk.coursearrange.schedule.engine.model.SchedulingClassroom;
import com.lyk.coursearrange.schedule.engine.model.SchedulingEngineRequest;
import com.lyk.coursearrange.schedule.engine.model.SchedulingExecutionResult;
import com.lyk.coursearrange.schedule.engine.model.SchedulingTask;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdministrativeClassSchedulingScenarioTest {

    @Test
    void execute_shouldScheduleAllTasksForAdministrativeClassTemplate() {
        StandardSchedulingEngine engine = new StandardSchedulingEngine(new GeneticScheduleOptimizer());
        SchedulingEngineRequest request = SchedulingEngineRequest.builder()
                .semester("2026-2027-1")
                .timeSlotCodes(List.of("0101", "0102", "0103", "0104", "0201", "0202", "0203", "0204"))
                .classrooms(List.of(
                        room(1L, "A101", 50),
                        room(2L, "A102", 50)
                ))
                .tasks(List.of(
                        task(1L, "TK-1", "AC-1", "MATH", "T-M1", 4, false, null, null),
                        task(2L, "TK-2", "AC-1", "ENGLISH", "T-E1", 4, false, null, null),
                        task(3L, "TK-3", "AC-2", "MATH", "T-M2", 4, false, null, null),
                        task(4L, "TK-4", "AC-2", "ENGLISH", "T-E2", 4, false, null, null)
                ))
                .build();

        SchedulingExecutionResult result = engine.execute(request);

        assertEquals(4, result.getTaskCount());
        assertEquals(4, result.getScheduledTaskCount());
        assertEquals(0, result.getUnscheduledTaskCount());
        assertTrue(result.getUnscheduledTasks().isEmpty());
    }

    @Test
    void execute_shouldReportFixedConflictBeforeTryingToArrange() {
        StandardSchedulingEngine engine = new StandardSchedulingEngine(new GeneticScheduleOptimizer());
        SchedulingEngineRequest request = SchedulingEngineRequest.builder()
                .semester("2026-2027-1")
                .timeSlotCodes(List.of("0101", "0102", "0201", "0202"))
                .classrooms(List.of(room(1L, "A101", 50)))
                .tasks(List.of(
                        task(1L, "TK-1", "AC-1", "MATH", "T-01", 2, true, List.of("0101"), null),
                        task(2L, "TK-2", "AC-2", "ENGLISH", "T-01", 2, true, List.of("0101"), null)
                ))
                .build();

        SchedulingExecutionResult result = engine.execute(request);

        assertEquals(1, result.getUnscheduledTaskCount());
        assertEquals("TEACHER_CONFLICT", result.getUnscheduledTasks().get(0).getReasonCode());
    }

    private SchedulingTask task(Long id,
                                String code,
                                String classNo,
                                String courseNo,
                                String teacherNo,
                                Integer weekHours,
                                boolean fixedTime,
                                List<String> fixedSlots,
                                List<String> classForbiddenSlots) {
        return SchedulingTask.builder()
                .taskId(id)
                .taskCode(code)
                .classNo(classNo)
                .courseNo(courseNo)
                .teacherNo(teacherNo)
                .weekHours(weekHours)
                .fixedTime(fixedTime)
                .fixedTimeSlots(fixedSlots)
                .classForbiddenTimeSlots(classForbiddenSlots)
                .teacherMaxDayHours(4)
                .priorityLevel(8)
                .build();
    }

    private SchedulingClassroom room(Long id, String code, Integer seats) {
        return SchedulingClassroom.builder()
                .classroomId(id)
                .classroomCode(code)
                .seatCount(seats)
                .roomType("NORMAL")
                .build();
    }
}
```

**Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=AdministrativeClassSchedulingScenarioTest test`

Expected: FAIL，至少一个断言失败，表现为 `scheduledTaskCount < taskCount` 或失败原因不符合预期。

**Step 3: Add one focused builder test for bounded rearrangement**

Modify `src/test/java/com/lyk/coursearrange/schedule/engine/FeasibleSolutionBuilderTest.java` and add:

```java
@Test
void build_shouldPreferAlternativeSlotInsteadOfLeavingAdministrativeClassTaskUnscheduled() {
    SchedulingTask first = SchedulingTask.builder()
            .taskId(11L)
            .taskCode("TK-11")
            .classNo("AC-1")
            .courseNo("MATH")
            .teacherNo("T-01")
            .weekHours(2)
            .fixedTime(true)
            .fixedTimeSlots(List.of("0101"))
            .build();
    SchedulingTask second = SchedulingTask.builder()
            .taskId(12L)
            .taskCode("TK-12")
            .classNo("AC-2")
            .courseNo("ENGLISH")
            .teacherNo("T-01")
            .weekHours(2)
            .build();

    SchedulingExecutionResult result = builder.build(SchedulingEngineRequest.builder()
            .timeSlotCodes(List.of("0101", "0102"))
            .tasks(List.of(first, second))
            .classrooms(List.of(normalRoom("A101")))
            .build());

    assertEquals(2, result.getScheduledTaskCount());
    assertEquals(0, result.getUnscheduledTaskCount());
}
```

**Step 4: Run the focused builder test**

Run: `mvn -q -Dtest=FeasibleSolutionBuilderTest#build_shouldPreferAlternativeSlotInsteadOfLeavingAdministrativeClassTaskUnscheduled test`

Expected: FAIL，当前一阶段无法稳定覆盖这种“固定任务 + 普通任务”组合时容易先后顺序依赖。

**Step 5: Commit**

```bash
git add src/test/java/com/lyk/coursearrange/schedule/engine/AdministrativeClassSchedulingScenarioTest.java src/test/java/com/lyk/coursearrange/schedule/engine/FeasibleSolutionBuilderTest.java src/test/java/com/lyk/coursearrange/schedule/engine/StandardSchedulingEngineTest.java
git commit -m "test: lock admin-class scheduling target scenarios"
```

### Task 2: 增加排课前固定约束预校验

**Files:**
- Create: `src/main/java/com/lyk/coursearrange/schedule/engine/AdministrativeClassSchedulingPreCheck.java`
- Create: `src/test/java/com/lyk/coursearrange/schedule/engine/AdministrativeClassSchedulingPreCheckTest.java`
- Modify: `src/main/java/com/lyk/coursearrange/service/impl/ClassTaskServiceImpl.java`

**Step 1: Write the failing validator test**

```java
package com.lyk.coursearrange.schedule.engine;

import com.lyk.coursearrange.schedule.engine.model.SchedulingTask;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdministrativeClassSchedulingPreCheckTest {

    @Test
    void validate_shouldDetectTeacherFixedSlotConflict() {
        AdministrativeClassSchedulingPreCheck preCheck = new AdministrativeClassSchedulingPreCheck();
        List<AdministrativeClassSchedulingPreCheck.PreCheckIssue> issues = preCheck.validate(
                List.of(
                        SchedulingTask.builder().taskId(1L).taskCode("TK-1").teacherNo("T-01").classNo("AC-1").fixedTime(true).fixedTimeSlots(List.of("0101")).build(),
                        SchedulingTask.builder().taskId(2L).taskCode("TK-2").teacherNo("T-01").classNo("AC-2").fixedTime(true).fixedTimeSlots(List.of("0101")).build()
                ),
                List.of("0101", "0102")
        );

        assertEquals(1, issues.size());
        assertEquals("TEACHER_CONFLICT", issues.get(0).reasonCode());
    }
}
```

**Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=AdministrativeClassSchedulingPreCheckTest test`

Expected: FAIL with class not found / method not found.

**Step 3: Write minimal implementation**

Create `src/main/java/com/lyk/coursearrange/schedule/engine/AdministrativeClassSchedulingPreCheck.java`:

```java
package com.lyk.coursearrange.schedule.engine;

import com.lyk.coursearrange.schedule.engine.model.SchedulingTask;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 行政班排课前置校验器。
 * 只拦截“必然排不成”的固定约束冲突，避免把脏数据直接交给排课引擎。
 */
public class AdministrativeClassSchedulingPreCheck {

    public List<PreCheckIssue> validate(List<SchedulingTask> tasks, List<String> availableSlotCodes) {
        List<PreCheckIssue> issues = new ArrayList<>();
        if (tasks == null || tasks.isEmpty()) {
            return issues;
        }
        Set<String> available = availableSlotCodes == null ? Set.of() : new LinkedHashSet<>(availableSlotCodes);
        Map<String, SchedulingTask> teacherFixedMap = new LinkedHashMap<>();
        Map<String, SchedulingTask> classFixedMap = new LinkedHashMap<>();
        Map<String, SchedulingTask> roomFixedMap = new LinkedHashMap<>();

        for (SchedulingTask task : tasks) {
            if (task == null || !task.isFixedTime() || task.getFixedTimeSlots() == null || task.getFixedTimeSlots().isEmpty()) {
                continue;
            }
            for (String slotCode : task.getFixedTimeSlots()) {
                if (!available.contains(slotCode)) {
                    issues.add(new PreCheckIssue(task.getTaskId(), task.getTaskCode(), "FIXED_TIME_UNSATISFIED", "固定时间不在当前可用时间片内"));
                    continue;
                }
                collectConflict(teacherFixedMap, task.getTeacherNo() + "::" + slotCode, task, "TEACHER_CONFLICT", "教师固定时间冲突", issues);
                collectConflict(classFixedMap, task.getClassNo() + "::" + slotCode, task, "CLASS_CONFLICT", "班级固定时间冲突", issues);
                if (task.getFixedRoomId() != null) {
                    collectConflict(roomFixedMap, task.getFixedRoomId() + "::" + slotCode, task, "CLASSROOM_CONFLICT", "教室固定时间冲突", issues);
                }
            }
        }
        return issues;
    }

    private void collectConflict(Map<String, SchedulingTask> map,
                                 String key,
                                 SchedulingTask current,
                                 String reasonCode,
                                 String reasonMessage,
                                 List<PreCheckIssue> issues) {
        if (key == null || key.isBlank()) {
            return;
        }
        SchedulingTask existing = map.putIfAbsent(key, current);
        if (existing != null && !Objects.equals(existing.getTaskId(), current.getTaskId())) {
            issues.add(new PreCheckIssue(current.getTaskId(), current.getTaskCode(), reasonCode, reasonMessage));
        }
    }

    public record PreCheckIssue(Long taskId, String taskCode, String reasonCode, String reasonMessage) {
    }
}
```

**Step 4: 接入到排课服务**

Modify `src/main/java/com/lyk/coursearrange/service/impl/ClassTaskServiceImpl.java`:

```java
private final AdministrativeClassSchedulingPreCheck administrativeClassSchedulingPreCheck = new AdministrativeClassSchedulingPreCheck();
```

Inside `classScheduling(String semester)` right before `schedulingEngine.execute(...)` add:

```java
List<SchedulingTask> engineTasks = buildEngineTasks(schedulingTasks);
List<AdministrativeClassSchedulingPreCheck.PreCheckIssue> preCheckIssues =
        administrativeClassSchedulingPreCheck.validate(engineTasks, runtimeContext.availableClassTimes());
if (!preCheckIssues.isEmpty()) {
    throw buildSchedulingException(
            start,
            semester,
            taskCount,
            "排课前校验失败，存在固定约束冲突或非法固定时间，请先修正任务数据",
            ResultCode.BUSINESS_ERROR
    );
}
SchedulingExecutionResult executionResult = schedulingEngine.execute(SchedulingEngineRequest.builder()
        .semester(semester)
        .timeSlotCodes(runtimeContext.availableClassTimes())
        .tasks(engineTasks)
        .classrooms(buildSchedulingClassrooms())
        .build());
```

**Step 5: Run tests to verify it passes**

Run: `mvn -q -Dtest=AdministrativeClassSchedulingPreCheckTest test`

Expected: PASS

**Step 6: Commit**

```bash
git add src/main/java/com/lyk/coursearrange/schedule/engine/AdministrativeClassSchedulingPreCheck.java src/main/java/com/lyk/coursearrange/service/impl/ClassTaskServiceImpl.java src/test/java/com/lyk/coursearrange/schedule/engine/AdministrativeClassSchedulingPreCheckTest.java
git commit -m "feat: add admin-class scheduling precheck"
```

### Task 3: 强化第一阶段可行解生成器

**Files:**
- Modify: `src/main/java/com/lyk/coursearrange/schedule/engine/FeasibleSolutionBuilder.java`
- Modify: `src/main/java/com/lyk/coursearrange/schedule/engine/SchedulingConstraintEvaluator.java`
- Test: `src/test/java/com/lyk/coursearrange/schedule/engine/FeasibleSolutionBuilderTest.java`
- Test: `src/test/java/com/lyk/coursearrange/schedule/engine/AdministrativeClassSchedulingScenarioTest.java`

**Step 1: Write the failing day-distribution and bounded-swap tests**

Add to `AdministrativeClassSchedulingScenarioTest.java`:

```java
@Test
void execute_shouldSpreadAdministrativeClassHoursAcrossDaysBeforeDeclaringFailure() {
    StandardSchedulingEngine engine = new StandardSchedulingEngine(new GeneticScheduleOptimizer());
    SchedulingEngineRequest request = SchedulingEngineRequest.builder()
            .semester("2026-2027-1")
            .timeSlotCodes(List.of("0101", "0102", "0201", "0202", "0301", "0302"))
            .classrooms(List.of(room(1L, "A101", 50)))
            .tasks(List.of(
                    task(1L, "TK-1", "AC-1", "MATH", "T-01", 4, false, null, null),
                    task(2L, "TK-2", "AC-1", "ENGLISH", "T-02", 4, false, null, null),
                    task(3L, "TK-3", "AC-1", "PHYSICS", "T-03", 2, false, null, null)
            ))
            .build();

    SchedulingExecutionResult result = engine.execute(request);

    assertEquals(3, result.getScheduledTaskCount());
    assertEquals(0, result.getUnscheduledTaskCount());
}
```

**Step 2: Run the scenario test and watch it fail**

Run: `mvn -q -Dtest=AdministrativeClassSchedulingScenarioTest#execute_shouldSpreadAdministrativeClassHoursAcrossDaysBeforeDeclaringFailure test`

Expected: FAIL because first-stage placement is still too first-fit and fragile.

**Step 3: Implement minimal scoring + bounded local rearrangement**

Modify `src/main/java/com/lyk/coursearrange/schedule/engine/FeasibleSolutionBuilder.java`:

```java
private static final int MAX_LOCAL_REARRANGE_DEPTH = 2;
private static final int MAX_LOCAL_BLOCKERS = 2;
```

Replace the inner placement loop with a scored-candidate list:

```java
List<PlacementCandidate> placementCandidates = enumeratePlacementCandidates(task, request, state, candidateBlocks);
for (PlacementCandidate candidate : placementCandidates) {
    SchedulingConstraintEvaluator.EvaluationResult evaluation =
            constraintEvaluator.evaluate(task, candidate.slotCodes(), candidate.classroom(), state);
    if (evaluation.success()) {
        PendingAssignment pending = new PendingAssignment(candidate.slotCodes(), candidate.classroom());
        pendingAssignments.add(pending);
        state.reserve(task, candidate.classroom(), candidate.slotCodes(), constraintEvaluator);
        boolean placed = placeChunk(task, chunkSizes, chunkIndex + 1, request, state, pendingAssignments, failureCounter);
        if (placed) {
            return true;
        }
        state.release(task, candidate.classroom(), candidate.slotCodes(), constraintEvaluator);
        pendingAssignments.remove(pendingAssignments.size() - 1);
        continue;
    }
    evaluation.failures().forEach(code -> incrementFailure(failureCounter, code));
}
```

Add a scored candidate helper:

```java
private List<PlacementCandidate> enumeratePlacementCandidates(SchedulingTask task,
                                                              SchedulingEngineRequest request,
                                                              SchedulingConstraintEvaluator.SchedulingState state,
                                                              List<List<String>> candidateBlocks) {
    List<PlacementCandidate> candidates = new ArrayList<>();
    for (List<String> slotCodes : candidateBlocks) {
        List<SchedulingClassroom> classrooms = constraintEvaluator.selectCandidateClassrooms(task, request.getClassrooms(), state, slotCodes);
        for (SchedulingClassroom classroom : classrooms) {
            int score = scorePlacement(task, slotCodes, classroom, state);
            candidates.add(new PlacementCandidate(slotCodes, classroom, score));
        }
    }
    return candidates.stream()
            .sorted(Comparator.comparingInt(PlacementCandidate::score))
            .toList();
}

private int scorePlacement(SchedulingTask task,
                           List<String> slotCodes,
                           SchedulingClassroom classroom,
                           SchedulingConstraintEvaluator.SchedulingState state) {
    Map<Integer, Long> byDay = slotCodes.stream()
            .collect(Collectors.groupingBy(constraintEvaluator::resolveWeekday, Collectors.counting()));
    int teacherLoadPenalty = byDay.entrySet().stream()
            .mapToInt(entry -> state.teacherDayLoad(task.getTeacherNo(), entry.getKey()) + entry.getValue().intValue())
            .sum();
    int classLoadPenalty = byDay.entrySet().stream()
            .mapToInt(entry -> state.classDayLoad(task.getClassNo(), entry.getKey()) + entry.getValue().intValue())
            .sum();
    int periodPenalty = slotCodes.stream()
            .mapToInt(constraintEvaluator::resolvePeriod)
            .map(period -> period == 1 || period >= 7 ? 2 : 0)
            .sum();
    int seatPenalty = classroom == null || classroom.getSeatCount() == null || task.getStudentCount() == null
            ? 0
            : Math.abs(classroom.getSeatCount() - task.getStudentCount());
    return teacherLoadPenalty * 10 + classLoadPenalty * 10 + periodPenalty * 5 + seatPenalty;
}

private record PlacementCandidate(List<String> slotCodes, SchedulingClassroom classroom, int score) {
}
```

Also expose class day load in `SchedulingConstraintEvaluator.SchedulingState` if not already present and reuse it in the scoring path.

**Step 4: Run focused tests**

Run:

```bash
mvn -q -Dtest=FeasibleSolutionBuilderTest,AdministrativeClassSchedulingScenarioTest test
```

Expected: PASS for the new scenarios, with no regression in existing fixed-time / continuous / special-room tests.

**Step 5: Commit**

```bash
git add src/main/java/com/lyk/coursearrange/schedule/engine/FeasibleSolutionBuilder.java src/main/java/com/lyk/coursearrange/schedule/engine/SchedulingConstraintEvaluator.java src/test/java/com/lyk/coursearrange/schedule/engine/FeasibleSolutionBuilderTest.java src/test/java/com/lyk/coursearrange/schedule/engine/AdministrativeClassSchedulingScenarioTest.java
git commit -m "feat: strengthen feasible builder for admin-class scheduling"
```

### Task 4: 让第二阶段补排更适合行政班课表

**Files:**
- Modify: `src/main/java/com/lyk/coursearrange/schedule/engine/GeneticScheduleOptimizer.java`
- Test: `src/test/java/com/lyk/coursearrange/schedule/engine/GeneticScheduleOptimizerTest.java`
- Test: `src/test/java/com/lyk/coursearrange/schedule/engine/StandardSchedulingEngineTest.java`

**Step 1: Write the failing optimizer recovery test**

Add to `GeneticScheduleOptimizerTest.java`:

```java
@Test
void optimize_shouldRecoverAdministrativeClassTaskWithoutBreakingExistingAssignments() {
    SchedulingTask task1 = task(1L, "TK-1", "AC-1", "MATH", "T-01");
    SchedulingTask task2 = task(2L, "TK-2", "AC-1", "ENGLISH", "T-02");
    SchedulingTask task3 = task(3L, "TK-3", "AC-2", "MATH", "T-01");

    SchedulingEngineRequest request = SchedulingEngineRequest.builder()
            .semester("2026-2027-1")
            .timeSlotCodes(List.of("0101", "0102", "0201", "0202"))
            .tasks(List.of(task1, task2, task3))
            .classrooms(List.of(normalRoom("A101"), normalRoom("A102")))
            .build();

    OptimizationContext optimized = optimizer(17).optimize(OptimizationContext.builder()
            .request(request)
            .assignments(List.of(
                    assignment(task1, "A101", "0101"),
                    assignment(task2, "A101", "0102")
            ))
            .unscheduledTasks(List.of(UnscheduledTaskDetail.builder()
                    .taskId(task3.getTaskId())
                    .taskCode(task3.getTaskCode())
                    .classNo(task3.getClassNo())
                    .courseNo(task3.getCourseNo())
                    .teacherNo(task3.getTeacherNo())
                    .reasonCode("TEACHER_CONFLICT")
                    .reasonMessage("教师冲突")
                    .build()))
            .build());

    assertEquals(3, optimized.getAssignments().size());
    assertTrue(optimized.getUnscheduledTasks().isEmpty());
}
```

**Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=GeneticScheduleOptimizerTest#optimize_shouldRecoverAdministrativeClassTaskWithoutBreakingExistingAssignments test`

Expected: FAIL if current recovery logic still stops too early.

**Step 3: Write minimal optimizer adjustments**

Modify `src/main/java/com/lyk/coursearrange/schedule/engine/GeneticScheduleOptimizer.java`:

- Increase recovery search room slightly, but only for administrative class V1:

```java
private static final int MAX_GENERATIONS = 8;
private static final int MAX_REARRANGE_DEPTH = 4;
private static final int MAX_CONFLICTING_GENES = 4;
```

- Tighten candidate sorting to prefer “same class not overloaded / same teacher not concentrated / room scope closer / periods less extreme”:

```java
private List<SchedulingGene> sortCandidateGenes(...) {
    return candidates.stream()
            .sorted(Comparator
                    .comparingInt((SchedulingGene gene) -> distributionPenalty(task, gene, state))
                    .thenComparingInt(gene -> sameDayExtremePenalty(gene))
                    .thenComparingInt(gene -> seatWastePenalty(gene, fitnessContext))
                    .thenComparingInt(this::periodPenalty)
                    .thenComparing(SchedulingGene::getClassroomCode, Comparator.nullsLast(String::compareTo))
                    .thenComparing(gene -> String.join(",", gene.getTimeSlotCodes())))
            .toList();
}

private int sameDayExtremePenalty(SchedulingGene gene) {
    return gene.getTimeSlotCodes().stream()
            .mapToInt(slot -> {
                int period = constraintEvaluator.resolvePeriod(slot);
                return period == 1 || period >= 7 ? 2 : 0;
            })
            .sum();
}
```

**Step 4: Run optimizer and engine tests**

Run:

```bash
mvn -q -Dtest=GeneticScheduleOptimizerTest,StandardSchedulingEngineTest test
```

Expected: PASS，且 `StandardSchedulingEngine` 的摘要统计仍然正确。

**Step 5: Commit**

```bash
git add src/main/java/com/lyk/coursearrange/schedule/engine/GeneticScheduleOptimizer.java src/test/java/com/lyk/coursearrange/schedule/engine/GeneticScheduleOptimizerTest.java src/test/java/com/lyk/coursearrange/schedule/engine/StandardSchedulingEngineTest.java
git commit -m "feat: improve optimizer recovery for admin-class scheduling"
```

### Task 5: 打通服务层与管理员闭环验证

**Files:**
- Modify: `src/main/java/com/lyk/coursearrange/service/impl/ClassTaskServiceImpl.java`
- Modify: `src/main/java/com/lyk/coursearrange/schedule/controller/ScheduleTaskController.java`
- Modify: `src/test/java/com/lyk/coursearrange/service/impl/ClassTaskServiceImplTest.java`
- Modify: `src/test/java/com/lyk/coursearrange/schedule/controller/ScheduleTaskControllerTest.java`

**Step 1: Write the failing service/controller tests**

Add to `ClassTaskServiceImplTest.java`:

```java
@Test
void classScheduling_shouldReturnSuccessWhenAdministrativeClassTasksAllScheduled() {
    when(schedulingEngine.execute(any())).thenReturn(SchedulingExecutionResult.builder()
            .taskCount(2)
            .scheduledTaskCount(2)
            .unscheduledTaskCount(0)
            .successRate(100D)
            .assignments(List.of(
                    SchedulingAssignment.builder().taskId(1L).taskCode("TK-1").timeSlotCode("0101").build(),
                    SchedulingAssignment.builder().taskId(2L).taskCode("TK-2").timeSlotCode("0102").build()
            ))
            .unscheduledTasks(List.of())
            .constraintSummary(List.of())
            .build());

    ServerResponse<?> response = service.classScheduling("2026-2027-1");

    assertEquals(0, response.getCode());
    assertTrue(String.valueOf(response.getMessage()).contains("排课成功"));
}
```

Add to `ScheduleTaskControllerTest.java`:

```java
@Test
void createExecution_shouldExposeAdministrativeClassSchedulingSummary() {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("taskCount", 4);
    payload.put("scheduledTaskCount", 4);
    payload.put("unscheduledTaskCount", 0);
    when(classTaskService.classScheduling("2026-2027-1"))
            .thenReturn(ServerResponse.ofSuccess("排课成功", payload));

    ServerResponse<?> response = controller.createExecution("2026-2027-1");

    assertEquals(0, response.getCode());
}
```

**Step 2: Run tests to verify failure points**

Run:

```bash
mvn -q -Dtest=ClassTaskServiceImplTest,ScheduleTaskControllerTest test
```

Expected: FAIL if service still doesn’t surface precheck / summary path cleanly.

**Step 3: Implement minimal service/controller cleanup**

In `src/main/java/com/lyk/coursearrange/service/impl/ClassTaskServiceImpl.java`:

- Extract precheck + execute + summary into small private methods.
- Ensure `buildSchedulingSummaryMessage(...)` uses the final optimized result.
- Ensure `buildSchedulingSuccessResponse(...)` returns:

```java
data.put("taskCount", executionResult.getTaskCount());
data.put("scheduledTaskCount", executionResult.getScheduledTaskCount());
data.put("unscheduledTaskCount", executionResult.getUnscheduledTaskCount());
data.put("constraintSummary", executionResult.getConstraintSummary());
```

In `src/main/java/com/lyk/coursearrange/schedule/controller/ScheduleTaskController.java`:

- No API shape change.
- Keep `/api/schedule/tasks/executions` and `/api/schedule/tasks/arrange` returning the exact `ServerResponse` from service.

**Step 4: Run service/controller tests**

Run:

```bash
mvn -q -Dtest=ClassTaskServiceImplTest,ScheduleTaskControllerTest test
```

Expected: PASS

**Step 5: Commit**

```bash
git add src/main/java/com/lyk/coursearrange/service/impl/ClassTaskServiceImpl.java src/main/java/com/lyk/coursearrange/schedule/controller/ScheduleTaskController.java src/test/java/com/lyk/coursearrange/service/impl/ClassTaskServiceImplTest.java src/test/java/com/lyk/coursearrange/schedule/controller/ScheduleTaskControllerTest.java
git commit -m "feat: complete admin-class scheduling service flow"
```

### Task 6: 做最终验证并记录边界

**Files:**
- Modify: `docs/plans/2026-04-24-admin-class-scheduling-v1.md`

**Step 1: Run the full targeted backend suite**

Run:

```bash
mvn -q -Dtest=AdministrativeClassSchedulingPreCheckTest,AdministrativeClassSchedulingScenarioTest,FeasibleSolutionBuilderTest,GeneticScheduleOptimizerTest,StandardSchedulingEngineTest,ClassTaskServiceImplTest,ScheduleTaskControllerTest test
```

Expected: PASS

**Step 2: Run compile check**

Run:

```bash
mvn -q -DskipTests compile
```

Expected: PASS

**Step 3: Manual verification on current seed data**

Use the existing admin page:

- `POST /api/schedule/tasks/executions?semester=<existing_semester>`
- 确认返回字段包含：
  - `taskCount`
  - `scheduledTaskCount`
  - `unscheduledTaskCount`
  - `constraintSummary`
  - `runLogId`

Expected:

- 干净行政班测试数据能全部排成
- 如果仍有未排成任务，返回原因必须是明确可解释的约束，而不是空泛失败

**Step 4: Record residual risks in this plan file**

Append a short section:

```markdown
## Residual Risks

- 仍未覆盖走班场景
- 仍未覆盖跨校区联合教室池
- 优化器仍然是轻量 GA，不保证全局最优
```

**Step 5: Commit**

```bash
git add docs/plans/2026-04-24-admin-class-scheduling-v1.md
git commit -m "docs: record admin-class scheduling verification"
```

## Verification Record

- 2026-04-24: `mvn -q -Dtest=AdministrativeClassSchedulingPreCheckTest,AdministrativeClassSchedulingScenarioTest,FeasibleSolutionBuilderTest,GeneticScheduleOptimizerTest,StandardSchedulingEngineTest,ClassTaskServiceImplTest,ScheduleTaskControllerTest test` 已通过。
- 2026-04-24: `mvn -q -DskipTests compile` 已通过。
- 2026-04-24: Task 2 到 Task 5 已完成并分别经过规范评审与代码质量评审闭环。
- 2026-04-24: 已完成真实接口联调。使用管理员账号 `900001 / 123456 / ADMIN` 登录后，先后调用 `/api/schedule/tasks/executions?semester=2025-2026-1` 与 `/api/schedule/tasks/arrange?semester=2025-2026-1`，两者均返回相同业务结果：`排课前校验失败，存在固定约束冲突或非法固定时间，请先修正任务数据。任务：SE26TK030，原因：教师固定时间冲突`。
- 2026-04-24: 联调确认认证链路、控制层路由、服务层执行链路已打通；当前真实阻塞点来自种子数据中的固定时间冲突，而不是接口不可用或算法异常退出。
- 2026-04-24: 数据核查显示 `SE26TK030` 的固定时间为周五第 7 节，且同教师 `T26031` 在多个行政班存在固定时间任务；其中 `SE26TK005` 也固定在周五第 7 节，构成当前预校验拦截的直接冲突。
- 2026-04-24: 本次失败请求在服务日志中触发了 `sch_schedule_run_log` 插入，但由于事务回滚，数据库中未保留新的失败运行记录；这说明“失败日志是否应持久化”仍需单独确认。

## Residual Risks

- 仍未覆盖走班场景，当前范围只保证传统行政班排课 V1。
- 仍未覆盖跨校区联合教室池与更复杂的资源共享约束。
- 优化器仍然是轻量遗传优化与受控重排，不保证全局最优。
- 当前课时换算仍按 `weekHours / 2` 处理，若后续引入非 2 学时单位课程，需要单独定义换算规则。
- 当前 `2025-2026-1` 种子数据存在真实固定时间冲突（`SE26TK030` 与 `SE26TK005` 的教师固定时间重叠），在修正数据前无法完成“全排成”联调验收。
- 失败场景下运行日志插入会随事务一并回滚，若产品希望保留失败执行痕迹，需要单独调整日志持久化策略。
- 登录后查询角色时，当前 MySQL 8 环境还存在 `DISTINCT + ORDER BY` 的兼容性警告回退路径，虽不阻塞本次联调，但建议后续单独修复。
