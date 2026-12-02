package com.lyk.coursearrange.organization.controller;

import com.lyk.coursearrange.common.ServerResponse;
import com.lyk.coursearrange.organization.entity.OrgSchoolYear;
import com.lyk.coursearrange.organization.request.OrgSchoolYearSaveRequest;
import com.lyk.coursearrange.organization.service.OrgSchoolYearService;
import com.lyk.coursearrange.organization.vo.SchoolYearSummaryVO;
import com.lyk.coursearrange.organization.vo.SchoolYearVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 学年控制器测试。
 */
@ExtendWith(MockitoExtension.class)
class OrgSchoolYearControllerTest {

    @Mock
    private OrgSchoolYearService schoolYearService;

    @Test
    void list_shouldDelegateToService() {
        OrgSchoolYearController controller = new OrgSchoolYearController(schoolYearService);
        SchoolYearVO vo = SchoolYearVO.builder().id(5L).yearName("2025-2026学年").termCount(2L).build();
        when(schoolYearService.listVOs()).thenReturn(List.of(vo));

        ServerResponse<?> response = controller.list();

        assertTrue(response.isSuccess());
        assertEquals(List.of(vo), response.getData());
    }

    @Test
    void create_shouldDelegateToService() {
        OrgSchoolYearController controller = new OrgSchoolYearController(schoolYearService);
        OrgSchoolYearSaveRequest request = new OrgSchoolYearSaveRequest();
        request.setYearCode("2026-2027");
        OrgSchoolYear saved = new OrgSchoolYear();
        saved.setId(6L);
        when(schoolYearService.saveYear(request)).thenReturn(saved);

        ServerResponse<?> response = controller.create(request);

        assertEquals(saved, response.getData());
    }

    @Test
    void summary_shouldDelegateToService() {
        OrgSchoolYearController controller = new OrgSchoolYearController(schoolYearService);
        SchoolYearSummaryVO summary = SchoolYearSummaryVO.builder()
                .yearId(5L).yearName("2025-2026学年").taskCount(49L).scheduleRate(96).build();
        when(schoolYearService.summarize(5L)).thenReturn(summary);

        ServerResponse<?> response = controller.summary(5L);

        assertTrue(response.isSuccess());
        assertEquals(summary, response.getData());
        verify(schoolYearService).summarize(5L);
    }

    @Test
    void delete_shouldDelegateToService() {
        OrgSchoolYearController controller = new OrgSchoolYearController(schoolYearService);

        ServerResponse<?> response = controller.delete(6L);

        assertTrue(response.isSuccess());
        verify(schoolYearService).deleteYear(6L);
    }
}
