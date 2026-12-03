package com.lyk.coursearrange.schedule.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 调课日志实体，映射 sch_schedule_adjust_log 表。
 * 说明：记录一次调课（MOVE 移动 / SWAP 交换 / CANCEL 取消）前后的星期、节次与教室；
 * source_result_id 为被调整的课表结果，target_result_id 仅在交换调课时使用。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sch_schedule_adjust_log")
public class SchScheduleAdjustLog extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 调课流水编码，业务唯一键。
     */
    private String adjustCode;

    /**
     * 学期 ID，关联 org_term.id。
     */
    private Long termId;

    /**
     * 所属学年 ID，关联 org_school_year.id。
     */
    private Long schoolYearId;

    /**
     * 原课表结果 ID，关联 sch_schedule_result.id，是被调整的那一条。
     */
    private Long sourceResultId;

    /**
     * 目标课表结果 ID，关联 sch_schedule_result.id；仅 SWAP 交换调课时使用。
     */
    private Long targetResultId;

    /**
     * 调课类型：MOVE 移动 / SWAP 交换 / CANCEL 取消。
     */
    private String adjustType;

    /**
     * 调整前星期序号（1-7）。
     */
    private Integer beforeWeekdayNo;

    /**
     * 调整前节次序号。
     */
    private Integer beforePeriodNo;

    /**
     * 调整前教室 ID，关联 res_classroom.id。
     */
    private Long beforeClassroomId;

    /**
     * 调整后星期序号（1-7）。
     */
    private Integer afterWeekdayNo;

    /**
     * 调整后节次序号。
     */
    private Integer afterPeriodNo;

    /**
     * 调整后教室 ID，关联 res_classroom.id。
     */
    private Long afterClassroomId;

    /**
     * 调课原因说明，用于审计追溯。
     */
    private String adjustReason;

    /**
     * 操作人用户 ID，关联 sys_user.id。
     */
    private Long operatorUserId;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
