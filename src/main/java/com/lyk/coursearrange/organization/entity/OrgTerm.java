package com.lyk.coursearrange.organization.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 学期实体。
 * 说明：semesterText 是对外稳定的学期标识（如 2025-2026-1），任务、配置与课表都用它匹配学期。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("org_term")
public class OrgTerm extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String termCode;

    private String termName;

    private String semesterText;

    private Long schoolYearId;

    private Long campusId;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    private Integer weekCount;

    private Integer isCurrent;

    private Integer status;
}
