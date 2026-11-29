package com.lyk.coursearrange.system.config.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 时间片时段分组视图对象。
 */
@Data
@Builder
public class TimeSlotGroupVO {

    private Long id;

    private Long scheduleRuleId;

    private String groupCode;

    private String groupName;

    private Integer sortNo;

    private String startTimeText;

    private String endTimeText;
}
