package com.lyk.coursearrange.system.config.vo;

import com.lyk.coursearrange.system.config.entity.CfgScheduleRule;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlot;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 合并后的生效配置视图对象。
 * 说明：resolvedRule 与 timeSlots 来自同一层规则；features 中每一项单独标注来源。
 */
@Data
@Builder
public class EffectiveScheduleConfigVO {

    private CfgScheduleRule resolvedRule;

    /**
     * 生效规则所在的层级：GLOBAL / CAMPUS / COLLEGE / STAGE / TERM。
     */
    private String resolvedScope;

    private List<CfgTimeSlot> timeSlots;

    private List<EffectiveFeatureToggleVO> featureToggles;
}
