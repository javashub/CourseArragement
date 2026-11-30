package com.lyk.coursearrange.organization.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

/**
 * 学年视图对象。
 */
@Data
@Builder
public class SchoolYearVO {

    private Long id;

    private String yearCode;

    private String yearName;

    private LocalDate startDate;

    private LocalDate endDate;

    private Integer isCurrent;

    private Integer status;

    private String remark;

    /** 该学年下的学期数量。 */
    private Long termCount;

    /** 该学年下学期的任务总数。 */
    private Long taskCount;
}
