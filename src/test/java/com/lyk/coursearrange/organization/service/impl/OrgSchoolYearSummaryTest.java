package com.lyk.coursearrange.organization.service.impl;

import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.organization.entity.OrgSchoolYear;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.mapper.OrgSchoolYearMapper;
import com.lyk.coursearrange.organization.mapper.OrgTermMapper;
import com.lyk.coursearrange.organization.vo.SchoolYearSummaryVO;
import com.lyk.coursearrange.schedule.mapper.SchScheduleAdjustLogMapper;
import com.lyk.coursearrange.schedule.mapper.SchScheduleResultMapper;
import com.lyk.coursearrange.schedule.mapper.SchScheduleRunLogMapper;
import com.lyk.coursearrange.schedule.mapper.SchTaskMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 学年汇总聚合测试。
 * 说明：用 mock 的 Mapper 覆盖聚合拼装、零数据与除零保护，不启动 Spring。
 */
@ExtendWith(MockitoExtension.class)
class OrgSchoolYearSummaryTest {

    @Mock
    private OrgSchoolYearMapper schoolYearMapper;
    @Mock
    private OrgTermMapper termMapper;
    @Mock
    private SchTaskMapper schTaskMapper;
    @Mock
    private SchScheduleResultMapper schScheduleResultMapper;
    @Mock
    private SchScheduleRunLogMapper schScheduleRunLogMapper;
    @Mock
    private SchScheduleAdjustLogMapper schScheduleAdjustLogMapper;

    private OrgSchoolYearServiceImpl newService() {
        OrgSchoolYearServiceImpl service = new OrgSchoolYearServiceImpl(termMapper, schTaskMapper,
                schScheduleResultMapper, schScheduleRunLogMapper, schScheduleAdjustLogMapper);
        ReflectionTestUtils.setField(service, "baseMapper", schoolYearMapper);
        return service;
    }

    @Test
    void summarize_shouldAggregateYearTotalsAndTermBreakdown() {
        OrgSchoolYearServiceImpl service = newService();
        when(schoolYearMapper.selectById(5L)).thenReturn(year(5L, "2025-2026学年"));
        when(termMapper.selectList(any())).thenReturn(List.of(term(10L, "第一学期", "2025-2026-1", 1),
                term(11L, "第二学期", "2025-2026-2", 0)));
        when(schTaskMapper.selectMaps(any())).thenReturn(List.of(
                Map.of("term_id", 10L, "task_count", 49L, "hour_total", 1920L)));
        when(schScheduleResultMapper.selectMaps(any())).thenReturn(List.of(
                Map.of("term_id", 10L, "scheduled_count", 47L)));
        when(schScheduleRunLogMapper.selectMaps(any())).thenReturn(List.of(
                Map.of("term_id", 10L, "log_count", 1L)));
        when(schScheduleAdjustLogMapper.selectMaps(any())).thenReturn(List.of());

        SchoolYearSummaryVO summary = service.summarize(5L);

        assertEquals(2, summary.getTermCount());
        assertEquals(1, summary.getInactiveTermCount());
        assertEquals(49L, summary.getTaskCount());
        assertEquals(1920L, summary.getTotalHours());
        assertEquals(47L, summary.getScheduledTaskCount());
        assertEquals(96, summary.getScheduleRate());
        assertEquals(1L, summary.getRunCount());
        assertEquals(0L, summary.getAdjustCount());
        assertEquals(2, summary.getTerms().size());
        assertEquals(96, summary.getTerms().get(0).getScheduleRate());
        assertEquals(0, summary.getTerms().get(1).getScheduleRate());
    }

    @Test
    void summarize_shouldReturnZeroRateWhenNoTasks() {
        OrgSchoolYearServiceImpl service = newService();
        when(schoolYearMapper.selectById(4L)).thenReturn(year(4L, "2024-2025学年"));
        when(termMapper.selectList(any())).thenReturn(List.of(term(8L, "第一学期", "2024-2025-1", 1)));
        when(schTaskMapper.selectMaps(any())).thenReturn(List.of());
        when(schScheduleResultMapper.selectMaps(any())).thenReturn(List.of());
        when(schScheduleRunLogMapper.selectMaps(any())).thenReturn(List.of());
        when(schScheduleAdjustLogMapper.selectMaps(any())).thenReturn(List.of());

        SchoolYearSummaryVO summary = service.summarize(4L);

        assertEquals(0L, summary.getTaskCount());
        assertEquals(0, summary.getScheduleRate());
        assertEquals(0, summary.getTerms().get(0).getScheduleRate());
    }

    @Test
    void summarize_shouldSkipAggregationWhenYearHasNoTerm() {
        OrgSchoolYearServiceImpl service = newService();
        when(schoolYearMapper.selectById(6L)).thenReturn(year(6L, "2026-2027学年"));
        when(termMapper.selectList(any())).thenReturn(List.of());

        SchoolYearSummaryVO summary = service.summarize(6L);

        assertEquals(0, summary.getTermCount());
        assertEquals(0L, summary.getTaskCount());
        assertEquals(0, summary.getScheduleRate());
        assertTrue(summary.getTerms().isEmpty());
        verify(schTaskMapper, never()).selectMaps(any());
    }

    @Test
    void listVOs_shouldDeriveCurrentYearFromCurrentTerm() {
        OrgSchoolYearServiceImpl service = newService();
        OrgSchoolYear oldYear = year(5L, "2025-2026学年");
        oldYear.setIsCurrent(1);
        OrgSchoolYear newYear = year(14L, "2026-2027学年");
        newYear.setIsCurrent(0);
        when(schoolYearMapper.selectList(any())).thenReturn(List.of(oldYear, newYear));
        OrgTerm currentTerm = term(43L, "第一学期", "2026-2027-1", 1);
        currentTerm.setSchoolYearId(14L);
        currentTerm.setIsCurrent(1);
        when(termMapper.selectList(any())).thenReturn(List.of(currentTerm));
        when(schTaskMapper.selectMaps(any())).thenReturn(List.of());

        var years = service.listVOs();

        // 学年表里旧值是 2025-2026，但当前学期属于 2026-2027，展示必须以学期为准
        assertEquals(0, years.stream().filter(y -> y.getId().equals(5L)).findFirst().orElseThrow().getIsCurrent());
        assertEquals(1, years.stream().filter(y -> y.getId().equals(14L)).findFirst().orElseThrow().getIsCurrent());
    }

    @Test
    void summarize_shouldThrowWhenYearMissing() {
        OrgSchoolYearServiceImpl service = newService();
        when(schoolYearMapper.selectById(99L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> service.summarize(99L));
    }

    @Test
    void calcRate_shouldHandleZeroDenominator() {
        assertEquals(96, OrgSchoolYearServiceImpl.calcRate(47, 49));
        assertEquals(0, OrgSchoolYearServiceImpl.calcRate(0, 0));
        assertEquals(100, OrgSchoolYearServiceImpl.calcRate(3, 3));
    }

    private OrgSchoolYear year(Long id, String name) {
        OrgSchoolYear year = new OrgSchoolYear();
        year.setId(id);
        year.setYearName(name);
        return year;
    }

    private OrgTerm term(Long id, String name, String semesterText, Integer status) {
        OrgTerm term = new OrgTerm();
        term.setId(id);
        term.setTermName(name);
        term.setSemesterText(semesterText);
        term.setStatus(status);
        term.setSchoolYearId(5L);
        return term;
    }
}
