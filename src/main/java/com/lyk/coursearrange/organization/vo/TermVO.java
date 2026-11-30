package com.lyk.coursearrange.organization.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

/**
 * 学期视图对象。
 */
@Data
@Builder
public class TermVO {

    private Long id;

    private String termCode;

    private String termName;

    private String semesterText;

    private Long schoolYearId;

    private String schoolYearName;

    private Long campusId;

    private LocalDate startDate;

    private LocalDate endDate;

    private Integer weekCount;

    private Integer isCurrent;

    private Integer status;

    private String remark;

    /** 该学期下的任务数量。 */
    private Long taskCount;

    /** 按今日推算的当前教学周，未开学或已结束为 null。 */
    private Integer currentWeek;
}
