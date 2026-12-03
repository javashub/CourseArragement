package com.lyk.coursearrange.schedule.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 排课结果实体，映射 sch_schedule_result 表。
 * 说明：一行代表某个任务被排到「星期 weekday_no + 第 period_no 节」（可带教室）的一次占位；
 * run_log_id 指向产生本次结果的执行批次，week_range_type 描述周次范围，
 * is_locked 表示人工锁定后算法不得改动，source_type 区分自动、手工与拖拽来源。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sch_schedule_result")
public class SchScheduleResult extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属执行批次 ID，关联 sch_schedule_run_log.id。
     */
    private Long runLogId;

    /**
     * 排课任务 ID，关联 sch_task.id。
     */
    private Long taskId;

    /**
     * 学年 ID，关联 org_school_year.id。
     */
    private Long schoolYearId;

    /**
     * 学期 ID，关联 org_term.id。
     */
    private Long termId;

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
     * 年级 ID，关联 org_grade.id。
     */
    private Long gradeId;

    /**
     * 行政班 ID，关联 org_admin_class.id。
     */
    private Long adminClassId;

    /**
     * 教学班 ID，关联 org_teaching_class.id。
     */
    private Long teachingClassId;

    /**
     * 课程 ID，关联 res_course.id。
     */
    private Long courseId;

    /**
     * 教师 ID，关联 res_teacher.id。
     */
    private Long teacherId;

    /**
     * 教室 ID，关联 res_classroom.id。
     */
    private Long classroomId;

    /**
     * 星期序号，1 表示周一 … 7 表示周日。
     */
    private Integer weekdayNo;

    /**
     * 节次序号，与 cfg_time_slot.period_no 对应。
     */
    private Integer periodNo;

    /**
     * 周次类型：ALL 全周 / ODD 单周 / EVEN 双周 / CUSTOM 自定义。
     */
    private String weekRangeType;

    /**
     * 自定义周次描述，仅 week_range_type = CUSTOM 时有效，如「1-8,10-16」。
     */
    private String weekRangeText;

    /**
     * 是否锁定：1 表示人工锁定该结果，算法重排时不得改动。
     */
    private Integer isLocked;

    /**
     * 结果来源：AUTO 算法排入 / MANUAL 手工指定 / DRAG 拖拽调整。
     */
    private String sourceType;

    /**
     * 冲突标记：1 表示该结果与他人存在时间或教室冲突，需人工处理。
     */
    private Integer conflictFlag;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
