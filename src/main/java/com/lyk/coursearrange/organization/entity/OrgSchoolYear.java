package com.lyk.coursearrange.organization.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 学年实体，映射 org_school_year 表。
 * 说明：学年是学期的父级，只描述起止时间与「当前学年」标记，本身不直接参与排课；
 * is_current 全局至多一条为 1，供前端默认学年与学年汇总使用。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("org_school_year")
public class OrgSchoolYear extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 学年编码，如 2025-2026，业务唯一键。
     */
    private String yearCode;

    /**
     * 学年名称。
     */
    private String yearName;

    /**
     * 学年开始时间（含当日 00:00:00）。
     */
    private LocalDateTime startDate;

    /**
     * 学年结束时间；业务写入当天 23:59:59，避免纳秒被 MySQL DATETIME(0) 进位到次日。
     */
    private LocalDateTime endDate;

    /**
     * 是否当前学年：1 是，0 否；全局至多一条为 1。
     */
    private Integer isCurrent;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
