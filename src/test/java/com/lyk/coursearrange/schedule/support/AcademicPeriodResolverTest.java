package com.lyk.coursearrange.schedule.support;

import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.service.OrgTermService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 学年学期解析器测试。
 */
@ExtendWith(MockitoExtension.class)
class AcademicPeriodResolverTest {

    @Mock
    private OrgTermService orgTermService;

    @Test
    void resolve_shouldPreferTermId() {
        AcademicPeriodResolver resolver = new AcademicPeriodResolver(orgTermService);
        OrgTerm term = new OrgTerm();
        term.setId(10L);
        term.setSemesterText("2025-2026-1");
        when(orgTermService.getById(10L)).thenReturn(term);

        OrgTerm resolved = resolver.resolve(10L, "2024-2025-1");

        assertEquals(10L, resolved.getId());
    }

    @Test
    void resolve_shouldFallbackToSemesterText() {
        AcademicPeriodResolver resolver = new AcademicPeriodResolver(orgTermService);
        OrgTerm term = new OrgTerm();
        term.setId(11L);
        term.setSemesterText("2025-2026-2");
        when(orgTermService.getOne(any(), any(Boolean.class))).thenReturn(term);

        OrgTerm resolved = resolver.resolve(null, "2025-2026-2 ");

        assertEquals(11L, resolved.getId());
    }

    @Test
    void resolve_shouldThrowWhenSemesterTextUnknown() {
        AcademicPeriodResolver resolver = new AcademicPeriodResolver(orgTermService);
        when(orgTermService.getOne(any(), any(Boolean.class))).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> resolver.resolve(null, "2099-2099-1"));

        assertTrue(exception.getMessage().contains("学期不存在"));
    }

    @Test
    void resolve_shouldReturnNullWhenNothingPassed() {
        AcademicPeriodResolver resolver = new AcademicPeriodResolver(orgTermService);

        assertNull(resolver.resolve(null, " "));
    }

    @Test
    void resolveForQuery_shouldFallbackToCurrentTerm() {
        AcademicPeriodResolver resolver = new AcademicPeriodResolver(orgTermService);
        OrgTerm current = new OrgTerm();
        current.setId(12L);
        when(orgTermService.getCurrentTerm()).thenReturn(current);

        assertEquals(12L, resolver.resolveForQuery(null, null).getId());
    }

    @Test
    void require_shouldThrowWhenNoCurrentTerm() {
        AcademicPeriodResolver resolver = new AcademicPeriodResolver(orgTermService);
        when(orgTermService.getCurrentTerm()).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> resolver.require(null, null, "排课执行"));

        assertTrue(exception.getMessage().contains("缺少可用学期"));
    }
}
