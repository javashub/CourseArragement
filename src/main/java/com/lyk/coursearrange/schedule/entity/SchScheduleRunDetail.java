package com.lyk.coursearrange.schedule.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 排课执行失败任务明细实体，映射 sch_schedule_run_detail 表。
 * 说明：按失败的任务逐条记录原因编码与说明，用于执行结果下钻；
 * class_no / course_no / teacher_no 为执行时快照的业务编码，任务被改动后仍能还原当时上下文。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sch_schedule_run_detail")
public class SchScheduleRunDetail extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 执行日志 ID，关联 sch_schedule_run_log.id。
     */
    private Long runLogId;

    /**
     * 任务 ID，关联 sch_task.id。
     */
    private Long taskId;

    /**
     * 失败任务的编码快照，任务被改动或删除后仍可追溯。
     */
    private String taskCode;

    /**
     * 执行时的班级编号快照，便于失败原因定位到具体班级。
     */
    private String classNo;

    /**
     * 执行时的课程编号快照，便于失败原因定位到具体课程。
     */
    private String courseNo;

    /**
     * 执行时的教师编号快照，便于失败原因定位到具体教师。
     */
    private String teacherNo;

    /**
     * 失败原因编码，对应算法侧的失败类型（如 TEACHER_CONFLICT 教师冲突）。
     */
    private String reasonCode;

    /**
     * 失败原因说明，可读文本，直接展示给用户。
     */
    private String reasonMessage;
}
