package com.lyk.coursearrange.schedule.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 标准排课任务实体，映射 sch_task 表。
 * 说明：一行代表「某学期某教师要给某班级上某门课」的排课需求，是排课算法的输入单元；
 * week_hours / total_hours 描述课时，need_continuous / continuous_size、need_fixed_room / fixed_room_id、
 * need_fixed_time / fixed_weekday_no / fixed_period_no、priority_level、allow_conflict 共同构成约束与目标权重。
 * 排课主链以本表与 sch_schedule_result 为唯一事实源，禁止恢复 legacy tb_* 表的运行时依赖。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sch_task")
public class SchTask extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 排课任务编码，业务唯一键。
     */
    private String taskCode;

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
     * 专业 ID，关联 org_major.id。
     */
    private Long majorId;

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
     * 上课学生人数，用于筛选满足容量的教室。
     */
    private Integer studentCount;

    /**
     * 周课时，即每周需要安排的节数，算法按该值展开时间片。
     */
    private Integer weekHours;

    /**
     * 总课时，整个学期需要安排的课时总量。
     */
    private Integer totalHours;

    /**
     * 是否连堂：1 是，0 否。
     */
    private Integer needContinuous;

    /**
     * 连堂节数，need_continuous = 1 时生效，且不得超过排课规则的 default_continuous_limit。
     */
    private Integer continuousSize;

    /**
     * 是否固定教室：1 是，0 否。
     */
    private Integer needFixedRoom;

    /**
     * 固定教室 ID，关联 res_classroom.id；need_fixed_room = 1 时算法只允许使用该教室。
     */
    private Long fixedRoomId;

    /**
     * 是否固定时间：1 是，0 否。
     */
    private Integer needFixedTime;

    /**
     * 固定星期序号（1-7），need_fixed_time = 1 时生效。
     */
    private Integer fixedWeekdayNo;

    /**
     * 固定节次序号，need_fixed_time = 1 时生效，与 fixed_weekday_no 共同锁定时间片。
     */
    private Integer fixedPeriodNo;

    /**
     * 优先级，数值越小越优先；无法全部满足时算法优先保留高优先级任务。
     */
    private Integer priorityLevel;

    /**
     * 是否允许冲突排课：1 允许，0 不允许；生产数据一般为 0。
     */
    private Integer allowConflict;

    /**
     * 任务状态：PENDING 待排 / SCHEDULED 已排 /
     * FAILED 排课失败 / DISABLED 停用。
     */
    private String taskStatus;

    /**
     * 任务来源：MANUAL 手工创建 / IMPORT 批量导入。
     */
    private String sourceType;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
