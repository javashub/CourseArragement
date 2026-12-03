package com.lyk.coursearrange.system.config.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 时间片时段分组实体，映射 cfg_time_slot_group 表。
 * 说明：一条排课规则下可维护「上午 / 下午 / 晚间」等多个分组，
 * cfg_time_slot.time_group 通过 group_code 引用本表；算法仍只读 is_teaching / is_fixed_break，
 * 分组只影响配置中心的展示、排序与校验。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cfg_time_slot_group")
public class CfgTimeSlotGroup extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属排课规则 ID，关联 cfg_schedule_rule.id；分组按规则维度维护，
     * 保证不同学段作息可以不同。
     */
    private Long scheduleRuleId;

    /**
     * 分组编码，例如 MORNING / AFTERNOON / NIGHT，时间片 time_group 引用该值。
     */
    private String groupCode;

    /**
     * 分组展示名称，例如 上午 / 下午 / 晚间。
     */
    private String groupName;

    /**
     * 分组展示顺序，按升序排列。
     */
    private Integer sortNo;

    /**
     * 该分组内最早的开始时间，格式 HH:mm。
     */
    private String startTimeText;

    /**
     * 该分组内最晚的结束时间，格式 HH:mm。
     */
    private String endTimeText;
}
