package com.lyk.coursearrange.system.config.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 排课规则实体，映射 cfg_schedule_rule 表。
 * 说明：一条规则描述某校区 / 学院 / 学段 / 学期的作息框架（每周上课天数、每天节数、
 * 上午下午晚间划分、默认连堂上限）；时间片与时段分组都按 schedule_rule_id 归属本表。
 * 算法侧通过 is_default 选出当前生效规则，约束不允许在引擎内硬编码。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cfg_schedule_rule")
public class CfgScheduleRule extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 规则编码，业务唯一键。
     */
    private String ruleCode;

    /**
     * 规则名称，用于配置中心展示。
     */
    private String ruleName;

    /**
     * 作用校区 ID，关联 org_campus.id。
     */
    private Long campusId;

    /**
     * 作用学院 ID，关联 org_college.id。
     */
    private Long collegeId;

    /**
     * 作用学段 ID，关联 org_stage.id。
     */
    private Long stageId;

    /**
     * 作用学期 ID，关联 org_term.id。
     */
    private Long termId;

    /**
     * 每周上课天数，如 5 表示周一至周五。
     */
    private Integer weekDays;

    /**
     * 每天总节数，是时间片 period_no 的上限。
     */
    private Integer dayPeriods;

    /**
     * 上午节数，上午时段包含的节次数量。
     */
    private Integer morningPeriods;

    /**
     * 下午节数，下午时段包含的节次数量。
     */
    private Integer afternoonPeriods;

    /**
     * 晚间节数，晚间时段包含的节次数量。
     */
    private Integer nightPeriods;

    /**
     * 是否允许周末排课：1 允许，0 不允许。
     */
    private Integer allowWeekend;

    /**
     * 默认最大连堂节数；任务的 continuous_size 超过该值时拒绝保存。
     */
    private Integer defaultContinuousLimit;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;

    /**
     * 是否默认规则：1 是，0 否；算法按当前作用域取默认规则作为作息来源。
     */
    private Integer isDefault;
}
