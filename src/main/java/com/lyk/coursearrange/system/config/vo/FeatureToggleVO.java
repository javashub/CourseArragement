package com.lyk.coursearrange.system.config.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 功能开关视图对象。
 * 说明：source / inherited 由继承解析补充，用于界面标注「继承 / 覆盖」。
 */
@Data
@Builder
public class FeatureToggleVO {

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
