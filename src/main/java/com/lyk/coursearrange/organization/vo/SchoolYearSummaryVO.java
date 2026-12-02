package com.lyk.coursearrange.organization.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 学年汇总视图对象。
 * 说明：
 * 1. 统计范围为该学年下全部学期（含停用），口径与排课主链的 term_id 一致。
 * 2. 排课率 = 已排课任务数 / 任务总数，无任务时为 0。
 */
@Data
@Builder
public class SchoolYearSummaryVO {

    private Long yearId;

    private String yearName;

    /** 该学年学期数（含停用）。 */
    private Integer termCount;

    /** 其中停用学期数。 */
    private Integer inactiveTermCount;

    /** 该学年任务总数。 */
    private Long taskCount;

    /** 该学年计划课时合计。 */
    private Long totalHours;

    /** 该学年已排课任务数（按结果去重）。 */
    private Long scheduledTaskCount;

    /** 该学年排课率，0~100 的整数百分比。 */
    private Integer scheduleRate;

    /** 该学年排课执行次数。 */
    private Long runCount;

    /** 该学年调课次数。 */
    private Long adjustCount;

    /** 按学期拆解。 */
    private List<TermSummaryVO> terms;
}
