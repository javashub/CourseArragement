package com.lyk.coursearrange.schedule.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 排课执行批次日志实体，映射 sch_schedule_run_log 表。
 * 说明：一次算法执行（自动 / 手工 / 重建）记一行，run_status 记录整体结果，
 * task_total / task_success / task_failed 记录成功与失败数量；失败任务明细见 sch_schedule_run_detail。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sch_schedule_run_log")
public class SchScheduleRunLog extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 执行批次编码，业务唯一键。
     */
    private String runCode;

    /**
     * 学期 ID，关联 org_term.id。
     */
    private Long termId;

    /**
     * 所属学年 ID，关联 org_school_year.id。
     */
    private Long schoolYearId;

    /**
     * 校区 ID，关联 org_campus.id。
     */
    private Long campusId;

    /**
     * 学院 ID，关联 org_college.id。
     */
    private Long collegeId;

    /**
     * 学段 ID，关联 org_stage.id。
     */
    private Long stageId;

    /**
     * 执行类型：AUTO 自动排课 / MANUAL 手工触发 / REBUILD 全量重建。
     */
    private String runType;

    /**
     * 执行时使用的算法类型标识（如遗传算法），便于对比不同算法的结果。
     */
    private String algorithmType;

    /**
     * 本次执行参与排课的任务总数。
     */
    private Integer taskTotal;

    /**
     * 本次执行成功排入的任务数量。
     */
    private Integer taskSuccess;

    /**
     * 本次执行失败的任务数量，明细见 sch_schedule_run_detail。
     */
    private Integer taskFailed;

    /**
     * 执行状态：RUNNING 执行中 / SUCCESS 全部成功 /
     * FAILED 全部失败 / PARTIAL 部分成功。
     */
    private String runStatus;

    /**
     * 执行级失败原因说明；具体到任务的失败原因记在 sch_schedule_run_detail。
     */
    private String failureReason;

    /**
     * 本次执行开始时间。
     */
    private LocalDateTime startedAt;

    /**
     * 本次执行结束时间；仍在执行时为空。
     */
    private LocalDateTime finishedAt;

    /**
     * 操作人用户 ID，关联 sys_user.id。
     */
    private Long operatorUserId;
}
