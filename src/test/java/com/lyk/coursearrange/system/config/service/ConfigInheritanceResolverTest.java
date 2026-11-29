package com.lyk.coursearrange.system.config.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.lyk.coursearrange.system.config.entity.CfgFeatureToggle;
import com.lyk.coursearrange.system.config.entity.CfgScheduleRule;
import com.lyk.coursearrange.system.config.query.ConfigScopeQuery;
import com.lyk.coursearrange.system.config.vo.EffectiveFeatureToggleVO;
import com.lyk.coursearrange.system.config.vo.EffectiveScheduleConfigVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 配置继承解析测试。
 * 说明：通过 wrapper 的 SQL 片段判断当前查询命中的是哪一层作用域，
 * 覆盖「只有全局」「学段覆盖规则」「学段未覆盖开关」「学期覆盖规则」四类场景。
 */
@ExtendWith(MockitoExtension.class)
class ConfigInheritanceResolverTest {

    @Mock
    private CfgScheduleRuleService scheduleRuleService;
    @Mock
    private CfgTimeSlotService timeSlotService;
    @Mock
    private CfgFeatureToggleService featureToggleService;

    /**
     * 单元测试没有经过 MyBatis 启动，需要手动初始化表元数据，
     * 否则解析 wrapper 的 SQL 片段时读不到 lambda 列缓存。
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, CfgScheduleRule.class);
        TableInfoHelper.initTableInfo(assistant, CfgFeatureToggle.class);
    }

    private ConfigInheritanceResolver resolver() {
        return new ConfigInheritanceResolver(scheduleRuleService, timeSlotService, featureToggleService);
    }

    /**
     * 没有任何分作用域配置时，回退到全局默认规则。
     */
    @Test
    void resolve_shouldFallbackToGlobalRule() {
        ConfigInheritanceResolver resolver = resolver();
        CfgScheduleRule global = buildRule(1L, null, null, null, null);
        when(scheduleRuleService.list(any(Wrapper.class))).thenReturn(List.of(global));

        EffectiveScheduleConfigVO result = resolver.resolve(new ConfigScopeQuery());

        assertEquals(1L, result.getResolvedRule().getId());
        assertEquals("GLOBAL", result.getResolvedScope());
        assertEquals(7, result.getFeatureToggles().size());
        assertTrue(result.getFeatureToggles().stream().allMatch(item -> "BUILTIN".equals(item.getSource())));
    }

    /**
     * 学段层配置规则时，学段规则覆盖全局规则。
     */
    @Test
    void resolve_shouldUseStageRuleOverGlobal() {
        ConfigInheritanceResolver resolver = resolver();
        CfgScheduleRule global = buildRule(1L, null, null, null, null);
        CfgScheduleRule stage = buildRule(2L, null, null, 3L, null);
        when(scheduleRuleService.list(any(Wrapper.class))).thenAnswer(invocation -> {
            String sql = invocation.<Wrapper<CfgScheduleRule>>getArgument(0).getSqlSegment();
            return sql.contains("stage_id = ") ? List.of(stage) : List.of(global);
        });

        ConfigScopeQuery query = new ConfigScopeQuery();
        query.setStageId(3L);

        EffectiveScheduleConfigVO result = resolver.resolve(query);

        assertEquals(2L, result.getResolvedRule().getId());
        assertEquals("STAGE", result.getResolvedScope());
    }

    /**
     * 学段没有维护开关时，应显示全局层的值与来源，而不是内置默认值。
     */
    @Test
    void resolve_shouldInheritFeatureFromGlobalWhenStageNotConfigured() {
        ConfigInheritanceResolver resolver = resolver();
        CfgScheduleRule global = buildRule(1L, null, null, null, null);
        when(scheduleRuleService.list(any(Wrapper.class))).thenReturn(List.of(global));
        CfgFeatureToggle globalToggle = buildToggle("ENABLE_MULTI_STAGE", "true");
        when(featureToggleService.list(any(Wrapper.class))).thenAnswer(invocation -> {
            String sql = invocation.<Wrapper<CfgFeatureToggle>>getArgument(0).getSqlSegment();
            return sql.contains("stage_id = ") ? List.of() : List.of(globalToggle);
        });

        ConfigScopeQuery query = new ConfigScopeQuery();
        query.setStageId(3L);

        EffectiveScheduleConfigVO result = resolver.resolve(query);
        EffectiveFeatureToggleVO toggle = findToggle(result, "ENABLE_MULTI_STAGE");

        assertEquals("true", toggle.getToggleValue());
        assertEquals("GLOBAL", toggle.getSource());
        assertTrue(toggle.getInherited());
    }

    /**
     * 学段覆盖开关时，取学段值且不再标记为继承。
     */
    @Test
    void resolve_shouldOverrideFeatureAtStage() {
        ConfigInheritanceResolver resolver = resolver();
        CfgScheduleRule global = buildRule(1L, null, null, null, null);
        when(scheduleRuleService.list(any(Wrapper.class))).thenReturn(List.of(global));
        CfgFeatureToggle globalToggle = buildToggle("ENABLE_SHIFT_CLASS", "false");
        CfgFeatureToggle stageToggle = buildToggle("ENABLE_SHIFT_CLASS", "true");
        when(featureToggleService.list(any(Wrapper.class))).thenAnswer(invocation -> {
            String sql = invocation.<Wrapper<CfgFeatureToggle>>getArgument(0).getSqlSegment();
            return sql.contains("stage_id = ") ? List.of(stageToggle) : List.of(globalToggle);
        });

        ConfigScopeQuery query = new ConfigScopeQuery();
        query.setStageId(3L);

        EffectiveScheduleConfigVO result = resolver.resolve(query);
        EffectiveFeatureToggleVO toggle = findToggle(result, "ENABLE_SHIFT_CLASS");

        assertEquals("true", toggle.getToggleValue());
        assertEquals("STAGE", toggle.getSource());
        assertFalse(toggle.getInherited());
    }

    /**
     * 学期层配置规则时，学期规则覆盖学段规则，验证 termId 参与继承。
     */
    @Test
    void resolve_shouldUseTermRuleOverStage() {
        ConfigInheritanceResolver resolver = resolver();
        CfgScheduleRule global = buildRule(1L, null, null, null, null);
        CfgScheduleRule stage = buildRule(2L, null, null, 3L, null);
        CfgScheduleRule term = buildRule(4L, null, null, 3L, 9L);
        term.setWeekDays(4);
        when(scheduleRuleService.list(any(Wrapper.class))).thenAnswer(invocation -> {
            String sql = invocation.<Wrapper<CfgScheduleRule>>getArgument(0).getSqlSegment();
            if (sql.contains("term_id = ")) {
                return List.of(term);
            }
            if (sql.contains("stage_id = ")) {
                return List.of(stage);
            }
            return List.of(global);
        });

        ConfigScopeQuery query = new ConfigScopeQuery();
        query.setStageId(3L);
        query.setTermId(9L);

        EffectiveScheduleConfigVO result = resolver.resolve(query);

        assertEquals(4L, result.getResolvedRule().getId());
        assertEquals("TERM", result.getResolvedScope());
        assertEquals(4, result.getResolvedRule().getWeekDays());
    }

    private EffectiveFeatureToggleVO findToggle(EffectiveScheduleConfigVO result, String code) {
        return result.getFeatureToggles().stream()
                .filter(item -> code.equals(item.getToggleCode()))
                .findFirst()
                .orElseThrow();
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
        rule.setIsDefault(1);
        return rule;
    }

    private CfgFeatureToggle buildToggle(String code, String value) {
        CfgFeatureToggle toggle = new CfgFeatureToggle();
        toggle.setToggleCode(code);
        toggle.setToggleName(code);
        toggle.setToggleValue(value);
        toggle.setValueType("BOOLEAN");
        toggle.setStatus(1);
        return toggle;
    }
}
