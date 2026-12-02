package com.lyk.coursearrange.schedule.service.impl;

import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.resource.entity.ResClassroom;
import com.lyk.coursearrange.resource.service.ResClassroomService;
import com.lyk.coursearrange.schedule.engine.model.SchedulingAssignment;
import com.lyk.coursearrange.schedule.entity.SchScheduleResult;
import com.lyk.coursearrange.schedule.service.SchScheduleResultService;
import com.lyk.coursearrange.schedule.service.SchTaskService;
import com.lyk.coursearrange.schedule.support.AcademicPeriodResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduleResultWriteServiceImplTest {

    @Mock
    private SchScheduleResultService resultService;
    @Mock
    private ResClassroomService resClassroomService;
    @Mock
    private SchTaskService schTaskService;
    @Mock
    private AcademicPeriodResolver academicPeriodResolver;

    @Test
    void replaceScheduleResults_shouldResolveClassroomIdFromStandardClassroomCode() {
        ScheduleResultWriteServiceImpl service = new ScheduleResultWriteServiceImpl(
                resultService,
                resClassroomService,
                schTaskService,
                academicPeriodResolver
        );
        OrgTerm term = new OrgTerm();
        term.setId(10L);
        term.setSchoolYearId(5L);
        term.setSemesterText("2025-2026-1");
        when(schTaskService.listByIds(List.of(11L))).thenReturn(List.of(buildTask(11L, 10L, 5L)));

        SchedulingAssignment assignment = SchedulingAssignment.builder()
                .taskId(11L)
                .taskCode("TK-11")
                .classNo("25010001")
                .courseNo("100001")
                .teacherNo("T0001")
                .timeSlotCode("01")
                .weekdayNo(1)
                .periodNo(1)
                .classroomCode("A101")
                .build();

        ResClassroom classroom = new ResClassroom();
        classroom.setId(21L);
        classroom.setClassroomCode("A101");

        when(resClassroomService.list(org.mockito.ArgumentMatchers.<com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ResClassroom>>any()))
                .thenReturn(List.of(classroom));

        service.replaceScheduleResults(term, "2025-2026-1", 9001L, List.of(), List.of(assignment));

        ArgumentCaptor<SchScheduleResult> captor = ArgumentCaptor.forClass(SchScheduleResult.class);
        verify(resultService).save(captor.capture());
        assertEquals(11L, captor.getValue().getTaskId());
        assertEquals(21L, captor.getValue().getClassroomId());
        assertEquals(9001L, captor.getValue().getRunLogId());
        assertEquals(10L, captor.getValue().getTermId());
        assertEquals(5L, captor.getValue().getSchoolYearId());
    }

    /**
     * 任务未绑定学期时必须拒绝写入，避免再次产生 0 值结果。
     */
    @Test
    void replaceScheduleResults_shouldRejectWhenTermCannotBeResolved() {
        ScheduleResultWriteServiceImpl service = new ScheduleResultWriteServiceImpl(
                resultService,
                resClassroomService,
                schTaskService,
                academicPeriodResolver
        );
        SchedulingAssignment assignment = SchedulingAssignment.builder()
                .taskId(12L)
                .taskCode("TK-12")
                .classNo("25010002")
                .courseNo("100002")
                .teacherNo("T0002")
                .timeSlotCode("01")
                .weekdayNo(1)
                .periodNo(1)
                .classroomCode("A101")
                .build();
        when(schTaskService.listByIds(List.of(12L))).thenReturn(List.of(buildTask(12L, 0L, 0L)));
        when(resClassroomService.list(org.mockito.ArgumentMatchers.<com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ResClassroom>>any()))
                .thenReturn(List.of());
        when(academicPeriodResolver.resolveForQuery(any(), any())).thenReturn(null);

        com.lyk.coursearrange.common.exception.BusinessException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        com.lyk.coursearrange.common.exception.BusinessException.class,
                        () -> service.replaceScheduleResults(null, "2099-2099-1", 9002L, List.of(), List.of(assignment)));

        assertTrue(exception.getMessage().contains("排课结果缺少学期"));
        verify(resultService, org.mockito.Mockito.never()).save(any(SchScheduleResult.class));
    }

    /**
     * 构造测试用任务。
     *
     * @param id           任务 id
     * @param termId       学期 id
     * @param schoolYearId 学年 id
     * @return 任务
     */
    private com.lyk.coursearrange.schedule.entity.SchTask buildTask(Long id, Long termId, Long schoolYearId) {
        com.lyk.coursearrange.schedule.entity.SchTask task = new com.lyk.coursearrange.schedule.entity.SchTask();
        task.setId(id);
        task.setTermId(termId);
        task.setSchoolYearId(schoolYearId);
        return task;
    }
}
