package com.lyk.coursearrange.system.config.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lyk.coursearrange.system.config.entity.CfgFeatureToggle;
import com.lyk.coursearrange.system.config.entity.CfgScheduleRule;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlot;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlotGroup;
import com.lyk.coursearrange.system.config.query.ConfigScopeQuery;
import com.lyk.coursearrange.system.config.service.CfgFeatureToggleService;
import com.lyk.coursearrange.system.config.service.CfgScheduleRuleService;
import com.lyk.coursearrange.system.config.service.CfgTimeSlotGroupService;
import com.lyk.coursearrange.system.config.service.CfgTimeSlotService;
import com.lyk.coursearrange.system.config.service.ConfigInheritanceResolver;
import com.lyk.coursearrange.system.config.service.ScheduleConfigFacadeService;
import com.lyk.coursearrange.system.config.query.TimeSlotQuery;
import com.lyk.coursearrange.system.config.vo.EffectiveFeatureToggleVO;
import com.lyk.coursearrange.system.config.vo.EffectiveScheduleConfigVO;
import com.lyk.coursearrange.system.config.vo.FeatureToggleVO;
import com.lyk.coursearrange.system.config.vo.ScheduleConfigVO;
import com.lyk.coursearrange.system.config.vo.ScheduleRuleProfileVO;
import com.lyk.coursearrange.system.config.vo.TimeSlotGroupVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 排课配置门面服务实现。
 * 步骤说明：
 * 1. 读侧统一走 ConfigInheritanceResolver，返回「合并后的生效值 + 来源」而不是数据库原始行。
 * 2. 规则档案列表按作用域过滤，供配置中心渲染档案卡。
 * 3. 按规则 id 查询保留原始语义，供时间片编辑与分组维护使用。
 */
@Slf4j
@Service
public class ScheduleConfigFacadeServiceImpl implements ScheduleConfigFacadeService {

    private final CfgScheduleRuleService scheduleRuleService;
    private final CfgTimeSlotService timeSlotService;
    private final CfgFeatureToggleService featureToggleService;
    private final CfgTimeSlotGroupService timeSlotGroupService;
    private final ConfigInheritanceResolver inheritanceResolver;

    public ScheduleConfigFacadeServiceImpl(CfgScheduleRuleService scheduleRuleService,
                                           CfgTimeSlotService timeSlotService,
                                           CfgFeatureToggleService featureToggleService,
                                           CfgTimeSlotGroupService timeSlotGroupService,
                                           ConfigInheritanceResolver inheritanceResolver) {
        this.scheduleRuleService = scheduleRuleService;
        this.timeSlotService = timeSlotService;
        this.featureToggleService = featureToggleService;
        this.timeSlotGroupService = timeSlotGroupService;
        this.inheritanceResolver = inheritanceResolver;
    }

    @Override
    public List<FeatureToggleVO> listFeatureToggles(ConfigScopeQuery query) {
        List<EffectiveFeatureToggleVO> effective = inheritanceResolver.resolve(query).getFeatureToggles();
        List<FeatureToggleVO> result = new ArrayList<>(effective.size());
        for (EffectiveFeatureToggleVO item : effective) {
            result.add(FeatureToggleVO.builder()
                    .toggleCode(item.getToggleCode())
                    .toggleName(item.getToggleName())
                    .toggleValue(item.getToggleValue())
                    .valueType(item.getValueType())
                    .source(item.getSource())
                    .inherited(item.getInherited())
                    .campusId(item.getCampusId())
                    .collegeId(item.getCollegeId())
                    .stageId(item.getStageId())
                    .termId(item.getTermId())
                    .status(item.getStatus())
                    .build());
        }
        log.info("查询功能开关成功，campusId={}, collegeId={}, stageId={}, termId={}, count={}",
                query.getCampusId(), query.getCollegeId(), query.getStageId(), query.getTermId(), result.size());
        return result;
    }

    @Override
    public ScheduleConfigVO getScheduleConfig(ConfigScopeQuery query) {
        EffectiveScheduleConfigVO effective = inheritanceResolver.resolve(query);
        List<FeatureToggleVO> toggles = mapToggles(effective.getFeatureToggles());
        return ScheduleConfigVO.builder()
                .scheduleRule(effective.getResolvedRule())
                .resolvedScope(effective.getResolvedScope())
                .timeSlots(effective.getTimeSlots())
                .featureToggles(toggles)
                .build();
    }

    @Override
    public EffectiveScheduleConfigVO getEffectiveConfig(ConfigScopeQuery query) {
        return inheritanceResolver.resolve(query);
    }

    @Override
    public ScheduleConfigVO getScheduleConfigByRuleId(TimeSlotQuery query) {
        CfgScheduleRule scheduleRule = scheduleRuleService.getById(query.getScheduleRuleId());
        ConfigScopeQuery scopeQuery = new ConfigScopeQuery();
        if (scheduleRule != null) {
            scopeQuery.setCampusId(scheduleRule.getCampusId());
            scopeQuery.setCollegeId(scheduleRule.getCollegeId());
            scopeQuery.setStageId(scheduleRule.getStageId());
            scopeQuery.setTermId(scheduleRule.getTermId());
        }
        List<FeatureToggleVO> toggles = listFeatureToggles(scopeQuery);
        return ScheduleConfigVO.builder()
                .scheduleRule(scheduleRule)
                // 按规则 id 查询不涉及继承解析，这里不伪造层级，交给调用方按需处理。
                .resolvedScope(null)
                .timeSlots(listTimeSlots(query.getScheduleRuleId()))
                .featureToggles(toggles)
                .build();
    }

    @Override
    public List<ScheduleRuleProfileVO> listRuleProfiles(ConfigScopeQuery query) {
        LambdaQueryWrapper<CfgScheduleRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(query.getCampusId() != null, CfgScheduleRule::getCampusId, query.getCampusId());
        wrapper.eq(query.getCollegeId() != null, CfgScheduleRule::getCollegeId, query.getCollegeId());
        wrapper.eq(query.getStageId() != null, CfgScheduleRule::getStageId, query.getStageId());
        wrapper.eq(query.getTermId() != null, CfgScheduleRule::getTermId, query.getTermId());
        wrapper.orderByDesc(CfgScheduleRule::getIsDefault)
                .orderByAsc(CfgScheduleRule::getRuleCode);
        List<CfgScheduleRule> rules = scheduleRuleService.list(wrapper);
        Map<Long, Long> slotCounts = countSlots(rules);
        List<ScheduleRuleProfileVO> result = new ArrayList<>(rules.size());
        for (CfgScheduleRule rule : rules) {
            result.add(ScheduleRuleProfileVO.from(rule, slotCounts.getOrDefault(rule.getId(), 0L)));
        }
        log.info("查询规则档案成功，count={}", result.size());
        return result;
    }

    @Override
    public List<TimeSlotGroupVO> listTimeSlotGroups(Long scheduleRuleId) {
        List<CfgTimeSlotGroup> groups = timeSlotGroupService.listByRuleId(scheduleRuleId);
        List<TimeSlotGroupVO> result = new ArrayList<>(groups.size());
        for (CfgTimeSlotGroup group : groups) {
            result.add(TimeSlotGroupVO.builder()
                    .id(group.getId())
                    .scheduleRuleId(group.getScheduleRuleId())
                    .groupCode(group.getGroupCode())
                    .groupName(group.getGroupName())
                    .sortNo(group.getSortNo())
                    .startTimeText(group.getStartTimeText())
                    .endTimeText(group.getEndTimeText())
                    .build());
        }
        return result;
    }

    /**
     * 批量统计各规则的时间片数量。
     * 说明：一次查询后在内存分组，避免为每张档案卡单独发起一次 count。
     */
    private Map<Long, Long> countSlots(List<CfgScheduleRule> rules) {
        Map<Long, Long> counts = new HashMap<>();
        if (rules.isEmpty()) {
            return counts;
        }
        List<Long> ruleIds = rules.stream().map(CfgScheduleRule::getId).toList();
        LambdaQueryWrapper<CfgTimeSlot> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(CfgTimeSlot::getScheduleRuleId, ruleIds);
        for (CfgTimeSlot slot : timeSlotService.list(wrapper)) {
            counts.merge(slot.getScheduleRuleId(), 1L, Long::sum);
        }
        return counts;
    }

    private List<CfgTimeSlot> listTimeSlots(Long ruleId) {
        if (ruleId == null) {
            return new ArrayList<>();
        }
        LambdaQueryWrapper<CfgTimeSlot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CfgTimeSlot::getScheduleRuleId, ruleId)
                .orderByAsc(CfgTimeSlot::getWeekdayNo)
                .orderByAsc(CfgTimeSlot::getPeriodNo);
        return timeSlotService.list(wrapper);
    }

    private List<FeatureToggleVO> mapToggles(List<EffectiveFeatureToggleVO> effective) {
        List<FeatureToggleVO> result = new ArrayList<>(effective.size());
        for (EffectiveFeatureToggleVO item : effective) {
            result.add(FeatureToggleVO.builder()
                    .toggleCode(item.getToggleCode())
                    .toggleName(item.getToggleName())
                    .toggleValue(item.getToggleValue())
                    .valueType(item.getValueType())
                    .source(item.getSource())
                    .inherited(item.getInherited())
                    .campusId(item.getCampusId())
                    .collegeId(item.getCollegeId())
                    .stageId(item.getStageId())
                    .termId(item.getTermId())
                    .status(item.getStatus())
                    .build());
        }
        return result;
    }
}
