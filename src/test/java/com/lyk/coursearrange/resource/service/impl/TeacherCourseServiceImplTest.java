package com.lyk.coursearrange.resource.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.resource.entity.ResTeacher;
import com.lyk.coursearrange.resource.entity.ResTeacherCourse;
import com.lyk.coursearrange.resource.mapper.ResTeacherCourseMapper;
import com.lyk.coursearrange.resource.request.TeacherCourseSaveRequest;
import com.lyk.coursearrange.resource.service.ResCourseService;
import com.lyk.coursearrange.resource.service.ResTeacherService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 授课关系服务单元测试：覆盖去重补录与参数校验。
 */
class TeacherCourseServiceImplTest {

    private ResTeacherService teacherService;
    private ResCourseService courseService;
    private TeacherCourseServiceImpl service;

    @BeforeEach
    void setUp() {
        teacherService = Mockito.mock(ResTeacherService.class);
        courseService = Mockito.mock(ResCourseService.class);
        service = Mockito.spy(new TeacherCourseServiceImpl(teacherService, courseService, null, null, null));
    }

    @Test
    void saveRelations_shouldCreateMissingCoursesOnly() {
        ResTeacher teacher = new ResTeacher();
        teacher.setId(1L);
        when(teacherService.getById(1L)).thenReturn(teacher);
        ResTeacherCourse existing = new ResTeacherCourse();
        existing.setCourseId(10L);
        Mockito.doReturn(List.of(existing)).when(service).list(Mockito.<Wrapper<ResTeacherCourse>>any());
        Mockito.doReturn(true).when(service).saveBatch(any());

        TeacherCourseSaveRequest request = new TeacherCourseSaveRequest();
        request.setTeacherId(1L);
        request.setCourseIds(List.of(10L, 11L, 12L));
        int created = service.saveRelations(request);

        assertEquals(2, created);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ResTeacherCourse>> captor = ArgumentCaptor.forClass(List.class);
        verify(service).saveBatch(captor.capture());
        assertEquals(List.of(11L, 12L),
                captor.getValue().stream().map(ResTeacherCourse::getCourseId).toList());
    }

    @Test
    void saveRelations_shouldSkipWhenAllExist() {
        ResTeacher teacher = new ResTeacher();
        teacher.setId(2L);
        when(teacherService.getById(2L)).thenReturn(teacher);
        ResTeacherCourse existing = new ResTeacherCourse();
        existing.setCourseId(20L);
        Mockito.doReturn(List.of(existing)).when(service).list(Mockito.<Wrapper<ResTeacherCourse>>any());

        TeacherCourseSaveRequest request = new TeacherCourseSaveRequest();
        request.setTeacherId(2L);
        request.setCourseId(20L);

        assertEquals(0, service.saveRelations(request));
        verify(service, never()).saveBatch(any());
    }

    @Test
    void saveRelations_shouldRejectMissingTeacher() {
        TeacherCourseSaveRequest request = new TeacherCourseSaveRequest();
        request.setTeacherId(99L);
        request.setCourseId(1L);

        assertThrows(BusinessException.class, () -> service.saveRelations(request));
    }

    @Test
    void saveRelations_shouldRejectEmptyCourseSelection() {
        ResTeacher teacher = new ResTeacher();
        teacher.setId(3L);
        when(teacherService.getById(3L)).thenReturn(teacher);
        TeacherCourseSaveRequest request = new TeacherCourseSaveRequest();
        request.setTeacherId(3L);

        BusinessException error = assertThrows(BusinessException.class, () -> service.saveRelations(request));
        assertTrue(error.getMessage().contains("课程"));
    }
}
