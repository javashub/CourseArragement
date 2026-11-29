package com.lyk.coursearrange.system.config.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 合并后的功能开关视图对象。
 * 说明：source 表示该取值来自哪一层（GLOBAL / CAMPUS / COLLEGE / STAGE / TERM / BUILTIN），
 * inherited 表示是否来自比当前查询更粗的层级，界面据此显示「继承 / 覆盖」徽标。
 */
@Data
@Builder
public class EffectiveFeatureToggleVO {

    private String toggleCode;

    private String toggleName;

    private String toggleValue;

    private String valueType;

    private String source;

    private Boolean inherited;

    private Long campusId;

    private Long collegeId;

    private Long stageId;

    private Long termId;

    private Integer status;
}
