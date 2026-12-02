package com.lyk.coursearrange.schedule.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 学年学期回显对象。
 * 说明：接口返回当前生效的学期，前端顶栏与页面标题直接使用，避免各自拼字符串。
 */
@Data
@Builder
public class AcademicPeriodVO {

    /** 学期主键。 */
    private Long termId;

    /** 学期名称。 */
    private String termName;

    /** 学期文本标识，如 2025-2026-1。 */
    private String semesterText;

    /** 所属学年主键。 */
    private Long schoolYearId;

    /** 所属学年名称。 */
    private String schoolYearName;

    /** 学期总周数。 */
    private Integer weekCount;

    /** 当前教学周，未开学或已结束为 null。 */
    private Integer currentWeek;
}
