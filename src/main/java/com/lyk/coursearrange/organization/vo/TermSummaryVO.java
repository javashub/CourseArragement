package com.lyk.coursearrange.organization.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 学期汇总视图对象。
 * 说明：供学年学期页的学期表展示完成率，口径与学年汇总一致（按任务数）。
 */
@Data
@Builder
public class TermSummaryVO {

    private Long termId;

    private String termName;

    private String semesterText;

    /** 学期状态：1 启用 / 0 停用。 */
    private Integer status;

    /** 该学期任务数。 */
    private Long taskCount;

    /** 该学期计划课时。 */
    private Long totalHours;

    /** 该学期已排课任务数。 */
    private Long scheduledTaskCount;

    /** 该学期排课率，0~100 的整数百分比，无任务时为 0。 */
    private Integer scheduleRate;
}
