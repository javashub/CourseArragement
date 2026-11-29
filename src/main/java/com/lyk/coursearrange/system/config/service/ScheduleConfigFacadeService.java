package com.lyk.coursearrange.system.config.service;

import com.lyk.coursearrange.system.config.query.ConfigScopeQuery;
import com.lyk.coursearrange.system.config.query.TimeSlotQuery;
import com.lyk.coursearrange.system.config.vo.EffectiveScheduleConfigVO;
import com.lyk.coursearrange.system.config.vo.FeatureToggleVO;
import com.lyk.coursearrange.system.config.vo.ScheduleConfigVO;
import com.lyk.coursearrange.system.config.vo.ScheduleRuleProfileVO;
import com.lyk.coursearrange.system.config.vo.TimeSlotGroupVO;

import java.util.List;

/**
 * 排课配置门面服务。
 * 场景说明：
 * 1. 配置中心页面需要同时读取功能开关、排课规则、时间片。
 * 2. 如果前端分别调用多个 service，职责会分散且组装逻辑会重复。
 * 3. 这里采用 Facade 模式，对上层统一暴露配置聚合入口。
 * 4. 读侧统一返回「继承合并后的生效值」，由 ConfigInheritanceResolver 负责层级解析。
 */
public interface ScheduleConfigFacadeService {

    List<FeatureToggleVO> listFeatureToggles(ConfigScopeQuery query);

    ScheduleConfigVO getScheduleConfig(ConfigScopeQuery query);

    /**
     * 查询合并后的生效配置，含每项来源层级。
     *
     * @param query 作用域查询条件
     * @return 生效规则、时间片与开关
     */
    EffectiveScheduleConfigVO getEffectiveConfig(ConfigScopeQuery query);

    ScheduleConfigVO getScheduleConfigByRuleId(TimeSlotQuery query);

    /**
     * 查询规则档案列表，供配置中心渲染档案卡。
     *
     * @param query 作用域过滤条件，各维度可为空
     * @return 档案列表，按默认标记与编码排序
     */
    List<ScheduleRuleProfileVO> listRuleProfiles(ConfigScopeQuery query);

    /**
     * 查询某条规则的时段分组，供作息网格渲染分区。
     *
     * @param scheduleRuleId 规则 id
     * @return 按 sortNo 升序的分组
     */
    List<TimeSlotGroupVO> listTimeSlotGroups(Long scheduleRuleId);
}
