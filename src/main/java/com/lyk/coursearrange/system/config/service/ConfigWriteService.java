package com.lyk.coursearrange.system.config.service;

import com.lyk.coursearrange.system.config.entity.CfgFeatureToggle;
import com.lyk.coursearrange.system.config.entity.CfgScheduleRule;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlot;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlotGroup;
import com.lyk.coursearrange.system.config.request.CfgFeatureToggleBatchSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgScheduleRuleSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgTimeSlotBatchSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgTimeSlotGroupBatchSaveRequest;

import java.util.List;

/**
 * 配置写服务。
 */
public interface ConfigWriteService {

    CfgScheduleRule saveScheduleRule(CfgScheduleRuleSaveRequest request);

    List<CfgFeatureToggle> saveFeatureToggles(CfgFeatureToggleBatchSaveRequest request);

    List<CfgTimeSlot> saveTimeSlots(CfgTimeSlotBatchSaveRequest request);

    /**
     * 删除规则档案，并同步清理其时间片与时段分组。
     *
     * @param id 规则 id
     */
    void deleteScheduleRule(Long id);

    /**
     * 保存某条规则的时间片时段分组。
     *
     * @param scheduleRuleId 规则 id
     * @param request        分组列表
     * @return 保存后的分组
     */
    List<CfgTimeSlotGroup> saveTimeSlotGroups(Long scheduleRuleId, CfgTimeSlotGroupBatchSaveRequest request);
}
