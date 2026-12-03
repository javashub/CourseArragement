package com.lyk.coursearrange.organization.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学段实体，映射 org_stage 表。
 * 说明：小学、初中、高中等学段，stage_level 用于排序与层级比较；
 * 排课规则、时间片、课程都按学段区分，不同学段可以配置完全不同的作息。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("org_stage")
public class OrgStage extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 学段编码，业务唯一键。
     */
    private String stageCode;

    /**
     * 学段名称，如小学、初中、高中、大学。
     */
    private String stageName;

    /**
     * 学段层级值，数值越小表示学段越低，用于排序与层级比较。
     */
    private Integer stageLevel;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
