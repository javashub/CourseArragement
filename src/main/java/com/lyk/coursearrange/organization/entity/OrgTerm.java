package com.lyk.coursearrange.organization.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 学期实体，映射 org_term 表。
 * 说明：学期是排课任务的直接作用域，is_current 决定顶栏切换器与各业务页面的默认学期；
 * semesterText 是对外稳定的学期标识（如 2025-2026-1），任务、配置与课表都用它匹配学期。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("org_term")
public class OrgTerm extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 学期编码，业务唯一键，如 T2627-1。
     */
    private String termCode;

    /**
     * 学期展示名称，如 2026-2027 学年第一学期。
     */
    private String termName;

    /**
     * 学期文本标识，如 2025-2026-1；排课任务、配置与课表按该值匹配学期，对外稳定不变。
     */
    private String semesterText;

    /**
     * 所属学年 ID，关联 org_school_year.id。
     */
    private Long schoolYearId;

    /**
     * 所属校区 ID，关联 org_campus.id；org_term 允许按校区独立配置学期。
     */
    private Long campusId;

    /**
     * 学期开始时间（含当日 00:00:00）。
     */
    private LocalDateTime startDate;

    /**
     * 学期结束时间；业务写入当天 23:59:59，避免纳秒被 MySQL DATETIME(0) 进位到次日。
     */
    private LocalDateTime endDate;

    /**
     * 学期总周数，用于生成教学周次与周次区间校验。
     */
    private Integer weekCount;

    /**
     * 是否当前学期：1 是，0 否；全局至多一条为 1，决定顶栏切换器与各页面默认学期。
     */
    private Integer isCurrent;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
