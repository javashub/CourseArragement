package com.lyk.coursearrange.system.config.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lyk.coursearrange.common.constants.SystemConstants;
import com.lyk.coursearrange.system.config.entity.CfgFeatureToggle;
import com.lyk.coursearrange.system.config.entity.CfgScheduleRule;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlot;
import com.lyk.coursearrange.system.config.enums.ConfigScopeLevel;
import com.lyk.coursearrange.system.config.model.ConfigScopeTarget;
import com.lyk.coursearrange.system.config.query.ConfigScopeQuery;
import com.lyk.coursearrange.system.config.vo.EffectiveFeatureToggleVO;
import com.lyk.coursearrange.system.config.vo.EffectiveScheduleConfigVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * 配置继承解析器。
 * 规则说明：
 * 1. 作用域由粗到细为「全局 → 校区 → 学院 → 学段 → 学期」，后一层覆盖前一层。
 * 2. 规则以「整条取最细」的方式继承，时间片跟随命中规则，不做字段级合并。
 * 3. 功能开关按编码逐项继承，每个编码单独记录来源层级，便于界面标注「继承 / 覆盖」。
 * 4. 未命中任何数据库记录时回退到内置默认值，并标记来源为 BUILTIN。
 */
@Slf4j
@Service
public class ConfigInheritanceResolver {

    private final CfgScheduleRuleService scheduleRuleService;
    private final CfgTimeSlotService timeSlotService;
    private final CfgFeatureToggleService featureToggleService;

    public ConfigInheritanceResolver(CfgScheduleRuleService scheduleRuleService,
                                     CfgTimeSlotService timeSlotService,
                                     CfgFeatureToggleService featureToggleService) {
        this.scheduleRuleService = scheduleRuleService;
        this.timeSlotService = timeSlotService;
        this.featureToggleService = featureToggleService;
    }

    /**
     * 解析指定作用域下的生效配置。
     *
     * @param query 作用域查询条件，各维度可为空
     * @return 生效规则、时间片与逐项标注来源的开关
     */
    public EffectiveScheduleConfigVO resolve(ConfigScopeQuery query) {
        List<ConfigScopeTarget> targets = buildTargets(query);
        CfgScheduleRule resolvedRule = null;
        String resolvedScope = ConfigScopeLevel.GLOBAL.name();
        for (ConfigScopeTarget target : targets) {
            CfgScheduleRule rule = findRule(target);
            if (rule != null) {
                resolvedRule = rule;
                resolvedScope = target.getLevel().name();
            }
        }
        List<CfgTimeSlot> timeSlots = resolvedRule == null ? new ArrayList<>() : listTimeSlots(resolvedRule.getId());
        List<EffectiveFeatureToggleVO> features = mergeFeatures(targets);
        log.debug("解析生效配置完成，scope={}, ruleId={}, featureCount={}",
                resolvedScope, resolvedRule == null ? null : resolvedRule.getId(), features.size());
        return EffectiveScheduleConfigVO.builder()
                .resolvedRule(resolvedRule)
                .resolvedScope(resolvedScope)
                .timeSlots(timeSlots)
                .featureToggles(features)
                .build();
    }

    /**
     * 把查询条件展开为逐级作用域目标。
     * 只把请求中给出的维度纳入继承链，未给出的维度保持 null，
     * 这样「只挂在学段」的配置不会被「校区 + 学段」查询误命中。
     *
     * @param query 作用域查询条件
     * @return 由粗到细的作用域目标列表，至少包含全局层
     */
    public List<ConfigScopeTarget> buildTargets(ConfigScopeQuery query) {
        List<ConfigScopeTarget> targets = new ArrayList<>();
        targets.add(new ConfigScopeTarget(ConfigScopeLevel.GLOBAL, null, null, null, null));
        if (query.getCampusId() != null) {
            targets.add(new ConfigScopeTarget(ConfigScopeLevel.CAMPUS,
                    query.getCampusId(), null, null, null));
        }
        if (query.getCollegeId() != null) {
            targets.add(new ConfigScopeTarget(ConfigScopeLevel.COLLEGE,
                    query.getCampusId(), query.getCollegeId(), null, null));
        }
        if (query.getStageId() != null) {
            targets.add(new ConfigScopeTarget(ConfigScopeLevel.STAGE,
                    query.getCampusId(), query.getCollegeId(), query.getStageId(), null));
        }
        if (query.getTermId() != null) {
            targets.add(new ConfigScopeTarget(ConfigScopeLevel.TERM,
                    query.getCampusId(), query.getCollegeId(), query.getStageId(), query.getTermId()));
        }
        return targets;
    }

    /**
     * 查询某个作用域目标下生效的排课规则。
     * 同一作用域优先取默认规则，其次取最近更新的一条。
     *
     * @param target 作用域目标
     * @return 命中的规则，未命中返回 null
     */
    public CfgScheduleRule findRule(ConfigScopeTarget target) {
        LambdaQueryWrapper<CfgScheduleRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CfgScheduleRule::getStatus, SystemConstants.Status.ENABLED);
        applyScope(wrapper, target,
                CfgScheduleRule::getCampusId,
                CfgScheduleRule::getCollegeId,
                CfgScheduleRule::getStageId,
                CfgScheduleRule::getTermId);
        wrapper.orderByDesc(CfgScheduleRule::getIsDefault)
                .orderByDesc(CfgScheduleRule::getUpdatedAt)
                .orderByDesc(CfgScheduleRule::getId)
                .last("LIMIT 1");
        List<CfgScheduleRule> rules = scheduleRuleService.list(wrapper);
        return rules.isEmpty() ? null : rules.get(0);
    }

    /**
     * 按层级合并功能开关，每个编码取最细一层。
     *
     * @param targets 由粗到细的作用域目标
     * @return 排序后的开关列表
     */
    private List<EffectiveFeatureToggleVO> mergeFeatures(List<ConfigScopeTarget> targets) {
        int deepestIndex = targets.size() - 1;
        Map<String, CfgFeatureToggle> found = new HashMap<>();
        Map<String, Integer> foundIndex = new HashMap<>();
        for (int index = 0; index < targets.size(); index++) {
            for (CfgFeatureToggle item : listToggles(targets.get(index))) {
                // 由粗到细遍历，后写入的自然覆盖前一层，最终保留最细一层的取值。
                found.put(item.getToggleCode(), item);
                foundIndex.put(item.getToggleCode(), index);
            }
        }

        TreeSet<String> codes = new TreeSet<>(builtinToggles().keySet());
        codes.addAll(found.keySet());
        List<EffectiveFeatureToggleVO> result = new ArrayList<>();
        for (String code : codes) {
            CfgFeatureToggle toggle = found.get(code);
            if (toggle != null) {
                int index = foundIndex.getOrDefault(code, deepestIndex);
                result.add(EffectiveFeatureToggleVO.builder()
                        .toggleCode(code)
                        .toggleName(toggle.getToggleName())
                        .toggleValue(toggle.getToggleValue())
                        .valueType(toggle.getValueType())
                        .source(targets.get(index).getLevel().name())
                        .inherited(index < deepestIndex)
                        .campusId(toggle.getCampusId())
                        .collegeId(toggle.getCollegeId())
                        .stageId(toggle.getStageId())
                        .termId(toggle.getTermId())
                        .status(toggle.getStatus())
                        .build());
                continue;
            }
            BuiltinToggle builtin = builtinToggles().get(code);
            result.add(EffectiveFeatureToggleVO.builder()
                    .toggleCode(code)
                    .toggleName(builtin.name)
                    .toggleValue(builtin.defaultValue)
                    .valueType("BOOLEAN")
                    .source("BUILTIN")
                    .inherited(false)
                    .status(SystemConstants.Status.ENABLED)
                    .build());
        }
        return result;
    }

    private List<CfgFeatureToggle> listToggles(ConfigScopeTarget target) {
        LambdaQueryWrapper<CfgFeatureToggle> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CfgFeatureToggle::getStatus, SystemConstants.Status.ENABLED);
        applyScope(wrapper, target,
                CfgFeatureToggle::getCampusId,
                CfgFeatureToggle::getCollegeId,
                CfgFeatureToggle::getStageId,
                CfgFeatureToggle::getTermId);
        return featureToggleService.list(wrapper);
    }

    private List<CfgTimeSlot> listTimeSlots(Long ruleId) {
        LambdaQueryWrapper<CfgTimeSlot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CfgTimeSlot::getScheduleRuleId, ruleId)
                .orderByAsc(CfgTimeSlot::getWeekdayNo)
                .orderByAsc(CfgTimeSlot::getPeriodNo);
        return timeSlotService.list(wrapper);
    }

    private <T> void applyScope(LambdaQueryWrapper<T> wrapper,
                                ConfigScopeTarget target,
                                com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, ?> campusColumn,
                                com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, ?> collegeColumn,
                                com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, ?> stageColumn,
                                com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, ?> termColumn) {
        // 未参与的维度用 IS NULL 精确匹配，避免把更粗或更细的配置误当成当前层。
        if (target.getCampusId() == null) {
            wrapper.isNull(campusColumn);
        } else {
            wrapper.eq(campusColumn, target.getCampusId());
        }
        if (target.getCollegeId() == null) {
            wrapper.isNull(collegeColumn);
        } else {
            wrapper.eq(collegeColumn, target.getCollegeId());
        }
        if (target.getStageId() == null) {
            wrapper.isNull(stageColumn);
        } else {
            wrapper.eq(stageColumn, target.getStageId());
        }
        if (target.getTermId() == null) {
            wrapper.isNull(termColumn);
        } else {
            wrapper.eq(termColumn, target.getTermId());
        }
    }

    private Map<String, BuiltinToggle> builtinToggles() {
        Map<String, BuiltinToggle> map = new LinkedHashMap<>();
        map.put(SystemConstants.FeatureToggleCode.ENABLE_MULTI_CAMPUS,
                new BuiltinToggle(SystemConstants.FeatureToggleName.ENABLE_MULTI_CAMPUS,
                        SystemConstants.FeatureToggleDefaultValue.TRUE));
        map.put(SystemConstants.FeatureToggleCode.ENABLE_MULTI_COLLEGE,
                new BuiltinToggle(SystemConstants.FeatureToggleName.ENABLE_MULTI_COLLEGE,
                        SystemConstants.FeatureToggleDefaultValue.TRUE));
        map.put(SystemConstants.FeatureToggleCode.ENABLE_MULTI_STAGE,
                new BuiltinToggle(SystemConstants.FeatureToggleName.ENABLE_MULTI_STAGE,
                        SystemConstants.FeatureToggleDefaultValue.TRUE));
        map.put(SystemConstants.FeatureToggleCode.ENABLE_SHIFT_CLASS,
                new BuiltinToggle(SystemConstants.FeatureToggleName.ENABLE_SHIFT_CLASS,
                        SystemConstants.FeatureToggleDefaultValue.FALSE));
        map.put(SystemConstants.FeatureToggleCode.ALLOW_TEACHER_CROSS_CAMPUS,
                new BuiltinToggle(SystemConstants.FeatureToggleName.ALLOW_TEACHER_CROSS_CAMPUS,
                        SystemConstants.FeatureToggleDefaultValue.FALSE));
        map.put(SystemConstants.FeatureToggleCode.ALLOW_TEACHER_CROSS_COLLEGE,
                new BuiltinToggle(SystemConstants.FeatureToggleName.ALLOW_TEACHER_CROSS_COLLEGE,
                        SystemConstants.FeatureToggleDefaultValue.FALSE));
        map.put(SystemConstants.FeatureToggleCode.ENABLE_TIMETABLE_DRAG,
                new BuiltinToggle(SystemConstants.FeatureToggleName.ENABLE_TIMETABLE_DRAG,
                        SystemConstants.FeatureToggleDefaultValue.TRUE));
        return map;
    }

    /**
     * 内置开关定义，数据库未配置时用于兜底展示与取值。
     */
    private record BuiltinToggle(String name, String defaultValue) {
    }
}
