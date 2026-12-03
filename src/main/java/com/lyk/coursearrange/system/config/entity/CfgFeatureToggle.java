package com.lyk.coursearrange.system.config.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 功能开关实体，映射 cfg_feature_toggle 表。
 * 说明：按校区 / 学院 / 学段 / 学期维度覆盖开关取值，toggle_value 统一以字符串保存，
 * 再由 value_type 解释为布尔、数值、字符串或 JSON，避免为每种开关新增列。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cfg_feature_toggle")
public class CfgFeatureToggle extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 开关编码，业务唯一键，代码中按该值读取开关。
     */
    private String toggleCode;

    /**
     * 开关名称。
     */
    private String toggleName;

    /**
     * 作用校区 ID，关联 org_campus.id。
     */
    private Long campusId;

    /**
     * 作用学院 ID，关联 org_college.id。
     */
    private Long collegeId;

    /**
     * 作用学段 ID，关联 org_stage.id。
     */
    private Long stageId;

    /**
     * 作用学期 ID，关联 org_term.id。
     */
    private Long termId;

    /**
     * 开关取值，统一以字符串保存，由 valueType 决定如何解释。
     */
    private String toggleValue;

    /**
     * 值类型：BOOLEAN 布尔 / NUMBER 数值 / STRING 字符串 /
     * JSON 结构化。
     */
    private String valueType;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
