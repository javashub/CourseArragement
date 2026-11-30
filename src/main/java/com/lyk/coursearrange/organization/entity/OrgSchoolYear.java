package com.lyk.coursearrange.organization.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 学年实体。
 * 说明：学年是学期的父级，只描述起止范围与当前标记，不直接参与排课。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("org_school_year")
public class OrgSchoolYear extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String yearCode;

    private String yearName;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    private Integer isCurrent;

    private Integer status;
}
