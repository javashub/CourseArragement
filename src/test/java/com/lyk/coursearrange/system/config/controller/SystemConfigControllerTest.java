package com.lyk.coursearrange.system.config.controller;

import com.lyk.coursearrange.common.ServerResponse;
import com.lyk.coursearrange.system.config.entity.CfgScheduleRule;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlotGroup;
import com.lyk.coursearrange.system.config.request.CfgFeatureToggleBatchSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgScheduleRuleSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgTimeSlotBatchSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgTimeSlotGroupBatchSaveRequest;
import com.lyk.coursearrange.system.config.query.ConfigScopeQuery;
import com.lyk.coursearrange.system.config.service.ConfigWriteService;
import com.lyk.coursearrange.system.config.service.ScheduleConfigFacadeService;
import com.lyk.coursearrange.system.config.vo.EffectiveScheduleConfigVO;
import com.lyk.coursearrange.system.config.vo.ScheduleRuleProfileVO;
import com.lyk.coursearrange.system.config.vo.TimeSlotGroupVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemConfigControllerTest {

    @Mock
    private ScheduleConfigFacadeService scheduleConfigFacadeService;
    @Mock
    private ConfigWriteService configWriteService;

    @Test
    void createScheduleRule_shouldDelegateToWriteService() {
        SystemConfigController controller = new SystemConfigController(scheduleConfigFacadeService, configWriteService);
        CfgScheduleRuleSaveRequest request = new CfgScheduleRuleSaveRequest();
        request.setRuleCode("RULE_GLOBAL_DEFAULT");
        CfgScheduleRule entity = new CfgScheduleRule();
        entity.setId(1L);
        when(configWriteService.saveScheduleRule(request)).thenReturn(entity);

        ServerResponse<?> response = controller.createScheduleRule(request);

        assertTrue(response.isSuccess());
        assertEquals(entity, response.getData());
    }

    @Test
    void updateTimeSlots_shouldDelegateToWriteService() {
        SystemConfigController controller = new SystemConfigController(scheduleConfigFacadeService, configWriteService);
        CfgTimeSlotBatchSaveRequest request = new CfgTimeSlotBatchSaveRequest();
        request.setScheduleRuleId(1L);
        when(configWriteService.saveTimeSlots(request)).thenReturn(List.of());

        ServerResponse<?> response = controller.updateTimeSlots(1L, request);

        assertTrue(response.isSuccess());
        assertEquals(List.of(), response.getData());
    }

    @Test
    void updateFeatureToggles_shouldDelegateToWriteService() {
        SystemConfigController controller = new SystemConfigController(scheduleConfigFacadeService, configWriteService);
        CfgFeatureToggleBatchSaveRequest request = new CfgFeatureToggleBatchSaveRequest();
        request.setItems(List.of());
        when(configWriteService.saveFeatureToggles(request)).thenReturn(List.of());

        ServerResponse<?> response = controller.updateFeatureToggles(request);

        assertTrue(response.isSuccess());
        assertEquals(List.of(), response.getData());
    }

    @Test
    void listScheduleRules_shouldDelegateToFacade() {
        SystemConfigController controller = new SystemConfigController(scheduleConfigFacadeService, configWriteService);
        ConfigScopeQuery query = new ConfigScopeQuery();
        query.setStageId(3L);
        ScheduleRuleProfileVO profile = ScheduleRuleProfileVO.builder().id(1L).ruleCode("RULE_1").slotCount(40L).build();
        when(scheduleConfigFacadeService.listRuleProfiles(query)).thenReturn(List.of(profile));

        ServerResponse<?> response = controller.listScheduleRules(query);

        assertTrue(response.isSuccess());
        assertEquals(List.of(profile), response.getData());
    }

    @Test
    void getEffectiveConfig_shouldDelegateToFacade() {
        SystemConfigController controller = new SystemConfigController(scheduleConfigFacadeService, configWriteService);
        ConfigScopeQuery query = new ConfigScopeQuery();
        query.setTermId(9L);
        EffectiveScheduleConfigVO effective = EffectiveScheduleConfigVO.builder().resolvedScope("TERM").build();
        when(scheduleConfigFacadeService.getEffectiveConfig(query)).thenReturn(effective);

        ServerResponse<?> response = controller.getEffectiveConfig(query);

        assertEquals(effective, response.getData());
    }

    @Test
    void deleteScheduleRule_shouldDelegateToWriteService() {
        SystemConfigController controller = new SystemConfigController(scheduleConfigFacadeService, configWriteService);

        ServerResponse<?> response = controller.deleteScheduleRule(2L);

        assertTrue(response.isSuccess());
        org.mockito.Mockito.verify(configWriteService).deleteScheduleRule(2L);
    }

    @Test
    void listTimeSlotGroups_shouldDelegateToFacade() {
        SystemConfigController controller = new SystemConfigController(scheduleConfigFacadeService, configWriteService);
        TimeSlotGroupVO group = TimeSlotGroupVO.builder().id(11L).groupCode("MORNING").groupName("上午").build();
        when(scheduleConfigFacadeService.listTimeSlotGroups(1L)).thenReturn(List.of(group));

        ServerResponse<?> response = controller.listTimeSlotGroups(1L);

        assertEquals(List.of(group), response.getData());
    }

    @Test
    void updateTimeSlotGroups_shouldDelegateToWriteService() {
        SystemConfigController controller = new SystemConfigController(scheduleConfigFacadeService, configWriteService);
        CfgTimeSlotGroupBatchSaveRequest request = new CfgTimeSlotGroupBatchSaveRequest();
        request.setItems(List.of());
        List<CfgTimeSlotGroup> saved = List.of();
        when(configWriteService.saveTimeSlotGroups(1L, request)).thenReturn(saved);

        ServerResponse<?> response = controller.updateTimeSlotGroups(1L, request);

        assertEquals(saved, response.getData());
    }
}
