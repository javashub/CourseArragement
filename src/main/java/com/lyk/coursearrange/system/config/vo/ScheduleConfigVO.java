package com.lyk.coursearrange.system.config.vo;

import com.lyk.coursearrange.system.config.entity.CfgScheduleRule;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlot;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 排课配置聚合视图对象。
 * 说明：scheduleRule 为继承合并后的生效规则，resolvedScope 标注它来自哪一层。
 */
@Data
@Builder
public class ScheduleConfigVO {

    private CfgScheduleRule scheduleRule;

    private String resolvedScope;

    private List<CfgTimeSlot> timeSlots;

    private List<FeatureToggleVO> featureToggles;
}
