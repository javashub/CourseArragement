package com.lyk.coursearrange.organization.service.impl;

import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.organization.entity.OrgSchoolYear;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.mapper.OrgSchoolYearMapper;
import com.lyk.coursearrange.organization.mapper.OrgTermMapper;
import com.lyk.coursearrange.organization.request.OrgTermSaveRequest;
import com.lyk.coursearrange.schedule.mapper.SchTaskMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 学期服务测试。
 * 说明：ServiceImpl 的基类方法依赖 baseMapper，这里用 ReflectionTestUtils 注入 mock 的 Mapper，
 * 以便在不启动 Spring 的情况下覆盖日期校验、文本唯一、当前学期切换与删除保护。
 */
@ExtendWith(MockitoExtension.class)
class OrgTermServiceImplTest {

    @Mock
    private OrgTermMapper termMapper;
    @Mock
    private OrgSchoolYearMapper schoolYearMapper;
    @Mock
    private SchTaskMapper schTaskMapper;

    private OrgTermServiceImpl newService() {
        OrgTermServiceImpl service = new OrgTermServiceImpl(schoolYearMapper, schTaskMapper);
        ReflectionTestUtils.setField(service, "baseMapper", termMapper);
        return service;
    }

    /**
     * 结束日期早于开始日期时必须拒绝。
     */
    @Test
    void saveTerm_shouldRejectEndDateBeforeStartDate() {
        OrgTermServiceImpl service = newService();
        OrgTermSaveRequest request = buildRequest();
        request.setEndDate(LocalDate.of(2025, 8, 1));

        BusinessException exception = assertThrows(BusinessException.class, () -> service.saveTerm(request));

        assertEquals("学期结束日期必须晚于开始日期", exception.getMessage());
        verify(termMapper, never()).insert(any(OrgTerm.class));
    }

    /**
     * 学期文本重复时必须拒绝并指出标识。
     */
    @Test
    void saveTerm_shouldRejectDuplicateSemesterText() {
        OrgTermServiceImpl service = newService();
        OrgTermSaveRequest request = buildRequest();
        when(termMapper.selectCount(any())).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.saveTerm(request));

        assertTrue(exception.getMessage().contains("学期文本标识已存在"));
        verify(termMapper, never()).insert(any(OrgTerm.class));
    }

    /**
     * 当前学期不允许被停用。
     */
    @Test
    void saveTerm_shouldRejectDeactivatingCurrentTerm() {
        OrgTermServiceImpl service = newService();
        OrgTermSaveRequest request = buildRequest();
        request.setId(10L);
        request.setStatus(0);
        when(termMapper.selectCount(any())).thenReturn(0L);
        OrgSchoolYear year = new OrgSchoolYear();
        year.setId(5L);
        when(schoolYearMapper.selectById(5L)).thenReturn(year);
        OrgTerm existing = new OrgTerm();
        existing.setId(10L);
        existing.setIsCurrent(1);
        when(termMapper.selectById(10L)).thenReturn(existing);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.saveTerm(request));

        assertTrue(exception.getMessage().contains("当前学期不能停用"));
        verify(termMapper, never()).updateById(any(OrgTerm.class));
    }

    /**
     * 结束日期必须落在当天 23:59:59，避免 MySQL DATETIME(0) 把纳秒进位到次日零点。
     */
    @Test
    void saveTerm_shouldStoreEndOfDayInsteadOfNextMidnight() {
        OrgTermServiceImpl service = newService();
        OrgTermSaveRequest request = buildRequest();
        when(termMapper.selectCount(any())).thenReturn(0L);
        OrgSchoolYear year = new OrgSchoolYear();
        year.setId(5L);
        when(schoolYearMapper.selectById(5L)).thenReturn(year);
        // MyBatis-Plus 3.5.7 的 saveOrUpdate 走 insertOrUpdate
        when(termMapper.insertOrUpdate(any(OrgTerm.class))).thenReturn(true);

        service.saveTerm(request);

        ArgumentCaptor<OrgTerm> captor = ArgumentCaptor.forClass(OrgTerm.class);
        verify(termMapper).insertOrUpdate(captor.capture());
        OrgTerm saved = captor.getValue();
        assertEquals(LocalDate.of(2026, 1, 17), saved.getEndDate().toLocalDate());
        assertEquals(LocalTime.of(23, 59, 59), saved.getEndDate().toLocalTime());
        assertEquals(LocalTime.MIDNIGHT, saved.getStartDate().toLocalTime());
    }

    /**
     * 切换当前学期：先把其他学期清掉，再把目标设为当前。
     */
    @Test
    void setCurrent_shouldClearOtherCurrentTerms() {
        OrgTermServiceImpl service = newService();
        OrgTerm target = new OrgTerm();
        target.setId(10L);
        target.setStatus(1);
        target.setIsCurrent(0);
        when(termMapper.selectById(10L)).thenReturn(target);
        OrgTerm other = new OrgTerm();
        other.setId(11L);
        other.setIsCurrent(1);
        when(termMapper.selectList(any())).thenReturn(List.of(other));

        service.setCurrent(10L);

        ArgumentCaptor<OrgTerm> captor = ArgumentCaptor.forClass(OrgTerm.class);
        verify(termMapper, times(2)).updateById(captor.capture());
        assertEquals(0, captor.getAllValues().get(0).getIsCurrent());
        assertEquals(1, captor.getAllValues().get(1).getIsCurrent());
    }

    /**
     * 切换当前学期时必须同步学年标记：清旧学年、置新学年为当前。
     */
    @Test
    void setCurrent_shouldMarkSchoolYearCurrent() {
        OrgTermServiceImpl service = newService();
        OrgTerm target = new OrgTerm();
        target.setId(43L);
        target.setSchoolYearId(14L);
        target.setStatus(1);
        target.setIsCurrent(0);
        when(termMapper.selectById(43L)).thenReturn(target);
        when(termMapper.selectList(any())).thenReturn(List.of());
        OrgSchoolYear oldYear = new OrgSchoolYear();
        oldYear.setId(5L);
        oldYear.setIsCurrent(1);
        when(schoolYearMapper.selectList(any())).thenReturn(List.of(oldYear));
        OrgSchoolYear newYear = new OrgSchoolYear();
        newYear.setId(14L);
        newYear.setIsCurrent(0);
        when(schoolYearMapper.selectById(14L)).thenReturn(newYear);

        service.setCurrent(43L);

        ArgumentCaptor<OrgSchoolYear> captor = ArgumentCaptor.forClass(OrgSchoolYear.class);
        verify(schoolYearMapper, times(2)).updateById(captor.capture());
        assertEquals(0, captor.getAllValues().get(0).getIsCurrent());
        assertEquals(1, captor.getAllValues().get(1).getIsCurrent());
        assertEquals(14L, captor.getAllValues().get(1).getId());
    }

    /**
     * 学期下仍有任务时不允许删除。
     */
    @Test
    void deleteTerm_shouldRejectWhenTasksExist() {
        OrgTermServiceImpl service = newService();
        OrgTerm term = new OrgTerm();
        term.setId(11L);
        term.setIsCurrent(0);
        term.setSemesterText("2025-2026-2");
        when(termMapper.selectById(11L)).thenReturn(term);
        when(schTaskMapper.selectCount(any())).thenReturn(3L);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.deleteTerm(11L));

        assertTrue(exception.getMessage().contains("仍有 3 条排课任务"));
        verify(termMapper, never()).deleteById(org.mockito.ArgumentMatchers.<java.io.Serializable>any());
    }

    private OrgTermSaveRequest buildRequest() {
        OrgTermSaveRequest request = new OrgTermSaveRequest();
        request.setTermCode("SE26T253");
        request.setTermName("2025-2026学年第一学期");
        request.setSemesterText("2025-2026-1");
        request.setSchoolYearId(5L);
        request.setStartDate(LocalDate.of(2025, 9, 1));
        request.setEndDate(LocalDate.of(2026, 1, 17));
        request.setWeekCount(20);
        request.setStatus(1);
        request.setIsCurrent(0);
        return request;
    }
}
