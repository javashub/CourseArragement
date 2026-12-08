package com.lyk.coursearrange.schedule.engine;

import com.lyk.coursearrange.schedule.engine.model.SchedulingClassroom;
import com.lyk.coursearrange.schedule.engine.model.SchedulingFailureCode;
import com.lyk.coursearrange.schedule.engine.model.SchedulingTask;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 约束评估器单元测试：覆盖教师周上限、授课资格与固定教室失败原因。
 */
class SchedulingConstraintEvaluatorTest {

    private final SchedulingConstraintEvaluator evaluator = new SchedulingConstraintEvaluator();

    private SchedulingClassroom room(String code) {
        return SchedulingClassroom.builder()
                .classroomId(1L)
                .classroomCode(code)
                .roomType("NORMAL")
                .seatCount(60)
                .build();
    }

    private SchedulingTask task(String teacherNo, Integer maxWeekHours, Boolean eligible) {
        return SchedulingTask.builder()
                .taskId(1L)
                .taskCode("TK-1")
                .classNo("C1")
                .courseNo("K1")
                .teacherNo(teacherNo)
                .weekHours(2)
                .priorityLevel(9)
                .teacherMaxWeekHours(maxWeekHours)
                .teacherCourseEligible(eligible)
                .build();
    }

    @Test
    void weeklyLimit_shouldAllowExactlyAtCap() {
        SchedulingTask first = task("T1", 4, null);
        SchedulingTask second = task("T2", 4, null);
        second.setTeacherNo("T1");
        SchedulingConstraintEvaluator.SchedulingState state = new SchedulingConstraintEvaluator.SchedulingState();
        state.reserve(first, room("A101"), List.of("0101", "0102"), evaluator);

        // 已排 2 节，再排 2 节正好等于上限 4
        boolean success = evaluator.evaluate(second, List.of("0103", "0104"), room("A102"), state).success();

        assertTrue(success);
    }

    @Test
    void weeklyLimit_shouldRejectWhenExceedingByOneSlot() {
        SchedulingConstraintEvaluator.SchedulingState state = new SchedulingConstraintEvaluator.SchedulingState();
        state.reserve(task("T1", 4, null), room("A101"), List.of("0101", "0102"), evaluator);
        state.reserve(task("T1", 4, null), room("A101"), List.of("0103"), evaluator);

        var result = evaluator.evaluate(task("T1", 4, null), List.of("0104", "0105"), room("A102"), state);

        assertFalse(result.success());
        assertTrue(result.failures().contains(SchedulingFailureCode.TEACHER_WEEK_HOUR_LIMIT));
    }

    @Test
    void weeklyLimit_shouldBeIgnoredWhenNotConfigured() {
        SchedulingConstraintEvaluator.SchedulingState state = new SchedulingConstraintEvaluator.SchedulingState();
        state.reserve(task("T1", null, null), room("A101"), List.of("0101", "0102"), evaluator);

        var result = evaluator.evaluate(task("T1", null, null), List.of("0103", "0104"), room("A102"), state);

        assertTrue(result.success());
    }

    @Test
    void weeklyLimit_shouldFreeQuotaAfterRelease() {
        SchedulingTask reserved = task("T1", 2, null);
        SchedulingConstraintEvaluator.SchedulingState state = new SchedulingConstraintEvaluator.SchedulingState();
        state.reserve(reserved, room("A101"), List.of("0101", "0102"), evaluator);
        state.release(reserved, room("A101"), List.of("0101", "0102"), evaluator);

        // 释放后周课时归零，同一教师可以再排
        assertTrue(evaluator.evaluate(task("T1", 2, null), List.of("0103", "0104"), room("A102"), state).success());
    }

    @Test
    void eligibility_shouldRejectWhenTeacherNotInCourseList() {
        var result = evaluator.evaluate(task("T9", null, false), List.of("0101", "0102"), room("A101"),
                new SchedulingConstraintEvaluator.SchedulingState());

        assertFalse(result.success());
        assertTrue(result.failures().contains(SchedulingFailureCode.TEACHER_NOT_ELIGIBLE_FOR_COURSE));
    }

    @Test
    void fixedRoom_shouldReportDedicatedFailureCode() {
        SchedulingTask fixed = SchedulingTask.builder()
                .taskCode("TK-2")
                .classNo("C1")
                .courseNo("K1")
                .teacherNo("T1")
                .weekHours(1)
                .fixedRoomId(99L)
                .build();

        var result = evaluator.evaluate(fixed, List.of("0101"), room("A101"),
                new SchedulingConstraintEvaluator.SchedulingState());

        assertFalse(result.success());
        assertEquals(List.of(SchedulingFailureCode.FIXED_ROOM_UNAVAILABLE), result.failures());
    }
}
