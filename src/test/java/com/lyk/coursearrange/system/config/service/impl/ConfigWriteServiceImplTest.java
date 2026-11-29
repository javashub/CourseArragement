package com.lyk.coursearrange.system.config.service.impl;

import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.system.config.entity.CfgScheduleRule;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlot;
import com.lyk.coursearrange.system.config.request.CfgScheduleRuleSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgTimeSlotBatchSaveRequest;
import com.lyk.coursearrange.schedule.service.SchTaskService;
import com.lyk.coursearrange.system.config.entity.CfgFeatureToggle;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlotGroup;
import com.lyk.coursearrange.system.config.request.CfgFeatureToggleBatchSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgTimeSlotGroupBatchSaveRequest;
import com.lyk.coursearrange.system.config.service.CfgFeatureToggleService;
import com.lyk.coursearrange.system.config.service.CfgScheduleRuleService;
import com.lyk.coursearrange.system.config.service.CfgTimeSlotGroupService;
import com.lyk.coursearrange.system.config.service.CfgTimeSlotService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

@ExtendWith(MockitoExtension.class)
class ConfigWriteServiceImplTest {

    @Mock
    private CfgScheduleRuleService scheduleRuleService;
    @Mock
    private CfgFeatureToggleService featureToggleService;
    @Mock
    private CfgTimeSlotService timeSlotService;
    @Mock
    private CfgTimeSlotGroupService timeSlotGroupService;
    @Mock
    private SchTaskService schTaskService;

    private ConfigWriteServiceImpl newService() {
        return new ConfigWriteServiceImpl(scheduleRuleService, featureToggleService,
                timeSlotService, timeSlotGroupService, schTaskService);
    }

    @Test
    void saveScheduleRule_shouldRejectWhenWeekendDisabledButWeekdaysExceedFive() {
        ConfigWriteServiceImpl service = newService();
        CfgScheduleRuleSaveRequest request = new CfgScheduleRuleSaveRequest();
        request.setRuleCode("RULE_GLOBAL_DEFAULT");
        request.setRuleName("全局默认规则");
        request.setWeekDays(6);
        request.setDayPeriods(8);
        request.setMorningPeriods(4);
        request.setAfternoonPeriods(4);
        request.setNightPeriods(0);
        request.setAllowWeekend(0);
        request.setDefaultContinuousLimit(2);
        request.setStatus(1);
        request.setIsDefault(1);

        assertThrows(BusinessException.class, () -> service.saveScheduleRule(request));
        verify(scheduleRuleService, never()).saveOrUpdate(any());
    }

    @Test
    void saveTimeSlots_shouldRejectDuplicateWeekdayAndPeriod() {
        ConfigWriteServiceImpl service = newService();
        CfgScheduleRule scheduleRule = new CfgScheduleRule();
        scheduleRule.setId(1L);
        scheduleRule.setWeekDays(5);
        scheduleRule.setDayPeriods(8);
        scheduleRule.setAllowWeekend(0);
        when(scheduleRuleService.getById(1L)).thenReturn(scheduleRule);

        CfgTimeSlotBatchSaveRequest request = new CfgTimeSlotBatchSaveRequest();
        request.setScheduleRuleId(1L);
        request.setItems(List.of(buildItem(1, 1, 1, 0), buildItem(1, 1, 1, 0)));

        assertThrows(BusinessException.class, () -> service.saveTimeSlots(request));
        verify(timeSlotService, never()).saveOrUpdate(any());
    }

    @Test
    void saveTimeSlots_shouldRejectTeachingBreakSlot() {
        ConfigWriteServiceImpl service = newService();
        CfgScheduleRule scheduleRule = new CfgScheduleRule();
        scheduleRule.setId(1L);
        scheduleRule.setWeekDays(5);
        scheduleRule.setDayPeriods(8);
        scheduleRule.setAllowWeekend(0);
        when(scheduleRuleService.getById(1L)).thenReturn(scheduleRule);

        CfgTimeSlotBatchSaveRequest request = new CfgTimeSlotBatchSaveRequest();
        request.setScheduleRuleId(1L);
        request.setItems(List.of(buildItem(1, 2, 1, 1)));

        assertThrows(BusinessException.class, () -> service.saveTimeSlots(request));
        verify(timeSlotService, never()).saveOrUpdate(any());
    }

    @Test
    void saveTimeSlots_shouldReuseExistingSlotIdsWhenTemplateIsRegenerated() {
        ConfigWriteServiceImpl service = newService();
        CfgScheduleRule scheduleRule = new CfgScheduleRule();
        scheduleRule.setId(1L);
        scheduleRule.setWeekDays(5);
        scheduleRule.setDayPeriods(8);
        scheduleRule.setAllowWeekend(0);
        when(scheduleRuleService.getById(1L)).thenReturn(scheduleRule);

        CfgTimeSlot existingSlot1 = new CfgTimeSlot();
        existingSlot1.setId(101L);
        existingSlot1.setScheduleRuleId(1L);
        existingSlot1.setWeekdayNo(1);
        existingSlot1.setPeriodNo(1);
        CfgTimeSlot existingSlot2 = new CfgTimeSlot();
        existingSlot2.setId(102L);
        existingSlot2.setScheduleRuleId(1L);
        existingSlot2.setWeekdayNo(1);
        existingSlot2.setPeriodNo(2);
        when(timeSlotService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of(existingSlot1, existingSlot2));
        when(timeSlotService.getById(101L)).thenReturn(existingSlot1);
        when(timeSlotService.getById(102L)).thenReturn(existingSlot2);

        when(timeSlotGroupService.listByRuleId(1L)).thenReturn(List.of());
        CfgTimeSlotBatchSaveRequest request = new CfgTimeSlotBatchSaveRequest();
        request.setScheduleRuleId(1L);
        request.setItems(List.of(buildItem(1, 1, 1, 0), buildItem(1, 2, 1, 0)));

        service.saveTimeSlots(request);

        ArgumentCaptor<CfgTimeSlot> captor = ArgumentCaptor.forClass(CfgTimeSlot.class);
        verify(timeSlotService, times(2)).saveOrUpdate(captor.capture());
        List<CfgTimeSlot> captured = captor.getAllValues();
        assertEquals(101L, captured.get(0).getId());
        assertEquals(102L, captured.get(1).getId());
        verify(timeSlotService, never()).removePhysicallyByIds(anyList());
    }

    /**
     * 同一作用域重复保存同一开关时，必须更新既有行而不是再插一条。
     */
    @Test
    void saveFeatureToggles_shouldUpdateExistingRowInsteadOfInsertingDuplicate() {
        ConfigWriteServiceImpl service = newService();
        CfgFeatureToggle existing = new CfgFeatureToggle();
        existing.setId(8L);
        existing.setToggleCode("ENABLE_MULTI_CAMPUS");
        existing.setToggleValue("true");
        when(featureToggleService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class)))
                .thenReturn(List.of(existing));

        CfgFeatureToggleBatchSaveRequest request = new CfgFeatureToggleBatchSaveRequest();
        CfgFeatureToggleBatchSaveRequest.Item item = new CfgFeatureToggleBatchSaveRequest.Item();
        item.setToggleCode("ENABLE_MULTI_CAMPUS");
        item.setToggleName("是否启用多校区模式");
        item.setToggleValue("false");
        item.setValueType("BOOLEAN");
        item.setStatus(1);
        request.setItems(List.of(item));

        service.saveFeatureToggles(request);

        ArgumentCaptor<CfgFeatureToggle> captor = ArgumentCaptor.forClass(CfgFeatureToggle.class);
        verify(featureToggleService).saveOrUpdate(captor.capture());
        assertEquals(8L, captor.getValue().getId());
        assertEquals("false", captor.getValue().getToggleValue());
    }

    /**
     * 设为默认时必须把同作用域内的其他默认行清掉，保证默认唯一。
     */
    @Test
    void saveScheduleRule_shouldClearOtherDefaultInSameScope() {
        ConfigWriteServiceImpl service = newService();
        CfgScheduleRule current = buildRule(5L, null, null, null, null);
        when(scheduleRuleService.getById(5L)).thenReturn(current);
        CfgScheduleRule other = buildRule(6L, null, null, null, null);
        other.setIsDefault(1);
        when(scheduleRuleService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class)))
                .thenReturn(List.of(other));

        service.saveScheduleRule(buildSaveRequest(5L));

        ArgumentCaptor<CfgScheduleRule> captor = ArgumentCaptor.forClass(CfgScheduleRule.class);
        verify(scheduleRuleService).updateById(captor.capture());
        assertEquals(6L, captor.getValue().getId());
        assertEquals(0, captor.getValue().getIsDefault());
    }

    /**
     * 默认档案不允许直接删除，必须先切换默认。
     */
    @Test
    void deleteScheduleRule_shouldRejectDefaultRule() {
        ConfigWriteServiceImpl service = newService();
        CfgScheduleRule rule = buildRule(1L, null, null, null, null);
        rule.setIsDefault(1);
        when(scheduleRuleService.getById(1L)).thenReturn(rule);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.deleteScheduleRule(1L));

        assertEquals("默认规则不能直接删除，请先把其他规则设为默认", exception.getMessage());
        verify(scheduleRuleService, never()).removeById(any(Long.class));
    }

    /**
     * 作用域下仍有任务时不允许删除档案，避免任务失去配置来源。
     */
    @Test
    void deleteScheduleRule_shouldRejectWhenTasksExist() {
        ConfigWriteServiceImpl service = newService();
        CfgScheduleRule rule = buildRule(2L, null, null, 3L, null);
        rule.setIsDefault(0);
        when(scheduleRuleService.getById(2L)).thenReturn(rule);
        when(schTaskService.count(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(4L);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.deleteScheduleRule(2L));

        assertTrue(exception.getMessage().contains("仍存在排课任务"));
        verify(scheduleRuleService, never()).removeById(any(Long.class));
    }

    /**
     * 删除成功时必须同时清理时间片与分组，并逻辑删除规则本身。
     */
    @Test
    void deleteScheduleRule_shouldCleanSlotsGroupsAndRule() {
        ConfigWriteServiceImpl service = newService();
        CfgScheduleRule rule = buildRule(3L, null, null, 3L, null);
        rule.setIsDefault(0);
        when(scheduleRuleService.getById(3L)).thenReturn(rule);
        when(schTaskService.count(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(0L);
        CfgTimeSlot slot = new CfgTimeSlot();
        slot.setId(77L);
        when(timeSlotService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of(slot));

        service.deleteScheduleRule(3L);

        verify(timeSlotService).removePhysicallyByIds(List.of(77L));
        verify(timeSlotGroupService).remove(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class));
        verify(scheduleRuleService).removeById(3L);
    }

    /**
     * 时间片引用了未定义的时段分组时必须拒绝保存。
     */
    @Test
    void saveTimeSlots_shouldRejectUnknownTimeGroup() {
        ConfigWriteServiceImpl service = newService();
        CfgScheduleRule rule = buildRule(1L, null, null, null, null);
        when(scheduleRuleService.getById(1L)).thenReturn(rule);
        CfgTimeSlotGroup morning = new CfgTimeSlotGroup();
        morning.setGroupCode("MORNING");
        when(timeSlotGroupService.listByRuleId(1L)).thenReturn(List.of(morning));

        CfgTimeSlotBatchSaveRequest request = new CfgTimeSlotBatchSaveRequest();
        request.setScheduleRuleId(1L);
        CfgTimeSlotBatchSaveRequest.Item item = buildItem(1, 1, 1, 0);
        item.setTimeGroup("NIGHT");
        request.setItems(List.of(item));

        BusinessException exception = assertThrows(BusinessException.class, () -> service.saveTimeSlots(request));

        assertTrue(exception.getMessage().contains("未定义的时段分组"));
        verify(timeSlotService, never()).saveOrUpdate(any());
    }

    /**
     * 分组保存按编码 upsert，并移除本次未提交的旧分组。
     */
    @Test
    void saveTimeSlotGroups_shouldUpsertByCodeAndRemoveMissing() {
        ConfigWriteServiceImpl service = newService();
        CfgScheduleRule rule = buildRule(1L, null, null, null, null);
        when(scheduleRuleService.getById(1L)).thenReturn(rule);
        CfgTimeSlotGroup morning = new CfgTimeSlotGroup();
        morning.setId(11L);
        morning.setGroupCode("MORNING");
        CfgTimeSlotGroup night = new CfgTimeSlotGroup();
        night.setId(13L);
        night.setGroupCode("NIGHT");
        when(timeSlotGroupService.listByRuleId(1L)).thenReturn(List.of(morning, night));

        CfgTimeSlotGroupBatchSaveRequest request = new CfgTimeSlotGroupBatchSaveRequest();
        CfgTimeSlotGroupBatchSaveRequest.Item keep = new CfgTimeSlotGroupBatchSaveRequest.Item();
        keep.setGroupCode("MORNING");
        keep.setGroupName("上午");
        CfgTimeSlotGroupBatchSaveRequest.Item added = new CfgTimeSlotGroupBatchSaveRequest.Item();
        added.setGroupCode("AFTERNOON");
        added.setGroupName("下午");
        request.setItems(List.of(keep, added));

        service.saveTimeSlotGroups(1L, request);

        ArgumentCaptor<CfgTimeSlotGroup> captor = ArgumentCaptor.forClass(CfgTimeSlotGroup.class);
        verify(timeSlotGroupService, times(2)).saveOrUpdate(captor.capture());
        assertEquals(11L, captor.getAllValues().get(0).getId());
        verify(timeSlotGroupService).removeByIds(List.of(13L));
    }

    private CfgScheduleRule buildRule(Long id, Long campusId, Long collegeId, Long stageId, Long termId) {
        CfgScheduleRule rule = new CfgScheduleRule();
        rule.setId(id);
        rule.setRuleCode("RULE_" + id);
        rule.setRuleName("规则" + id);
        rule.setCampusId(campusId);
        rule.setCollegeId(collegeId);
        rule.setStageId(stageId);
        rule.setTermId(termId);
        rule.setWeekDays(5);
        rule.setDayPeriods(8);
        rule.setMorningPeriods(5);
        rule.setAfternoonPeriods(3);
        rule.setNightPeriods(0);
        rule.setAllowWeekend(0);
        rule.setDefaultContinuousLimit(2);
        rule.setStatus(1);
        rule.setIsDefault(0);
        return rule;
    }

    private CfgScheduleRuleSaveRequest buildSaveRequest(Long id) {
        CfgScheduleRuleSaveRequest request = new CfgScheduleRuleSaveRequest();
        request.setId(id);
        request.setRuleCode("RULE_" + id);
        request.setRuleName("规则" + id);
        request.setWeekDays(5);
        request.setDayPeriods(8);
        request.setMorningPeriods(5);
        request.setAfternoonPeriods(3);
        request.setNightPeriods(0);
        request.setAllowWeekend(0);
        request.setDefaultContinuousLimit(2);
        request.setStatus(1);
        request.setIsDefault(1);
        return request;
    }

    private CfgTimeSlotBatchSaveRequest.Item buildItem(int weekdayNo, int periodNo, int isTeaching, int isFixedBreak) {
        CfgTimeSlotBatchSaveRequest.Item item = new CfgTimeSlotBatchSaveRequest.Item();
        item.setWeekdayNo(weekdayNo);
        item.setPeriodNo(periodNo);
        item.setPeriodName("第" + periodNo + "节");
        item.setTimeGroup("MORNING");
        item.setStartTimeText("08:00");
        item.setEndTimeText("08:45");
        item.setIsTeaching(isTeaching);
        item.setIsFixedBreak(isFixedBreak);
        item.setSortNo(periodNo);
        return item;
    }
}
