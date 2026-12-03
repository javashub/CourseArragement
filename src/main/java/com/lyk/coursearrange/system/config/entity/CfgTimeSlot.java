package com.lyk.coursearrange.system.config.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 时间片实体，映射 cfg_time_slot 表。
 * 说明：weekday_no + period_no 构成排课的最小时间格，编码规则为 "%02d%02d"（如 0103 表示周一第 3 节）；
 * 算法只读 is_teaching（是否可排）与 is_fixed_break（固定休息），
 * period_name / start_time_text / end_time_text / time_group 仅用于展示与分组。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cfg_time_slot")
public class CfgTimeSlot extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 排课规则 ID，关联 cfg_schedule_rule.id。
     */
    private Long scheduleRuleId;

    /**
     * 星期序号，1 表示周一 … 7 表示周日。
     */
    private Integer weekdayNo;

    /**
     * 当天节次序号，从 1 开始，上限为所属规则的 day_periods。
     */
    private Integer periodNo;

    /**
     * 节次展示名称，如「第1节」。
     */
    private String periodName;

    /**
     * 时间分组编码，引用 cfg_time_slot_group.group_code：MORNING / AFTERNOON / NIGHT 或自定义。
     */
    private String timeGroup;

    /**
     * 开始时间，格式 HH:mm 的文本。
     */
    private String startTimeText;

    /**
     * 结束时间，格式 HH:mm 的文本。
     */
    private String endTimeText;

    /**
     * 是否可排课：1 可排，0 不可排（如午休、课间操）。
     */
    private Integer isTeaching;

    /**
     * 是否固定休息时间：1 表示该时间片恒为休息，排课与调课都不可占用。
     */
    private Integer isFixedBreak;

    /**
     * 排序号，列表按升序展示，数值越小越靠前。
     */
    private Integer sortNo;
}
