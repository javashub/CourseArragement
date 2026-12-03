package com.lyk.coursearrange.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 课程实体，映射 res_course 表。
 * 说明：课程定义课时与连堂、专用教室要求，是生成排课任务的模板；
 * need_continuous、continuous_size、room_type 会被写入 sch_task 的对应字段，成为算法约束来源。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("res_course")
public class ResCourse extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 课程编码，业务唯一键。
     */
    private String courseCode;

    /**
     * 课程名称。
     */
    private String courseName;

    /**
     * 课程简称，用于课表等窄栏位展示。
     */
    private String courseShortName;

    /**
     * 课程类型：REQUIRED 必修 / ELECTIVE 选修 /
     * PUBLIC 公共 / LAB 实验 / SPORT 体育。
     */
    private String courseType;

    /**
     * 适用学段 ID，关联 org_stage.id。
     */
    private Long stageId;

    /**
     * 适用学院 ID，关联 org_college.id。
     */
    private Long collegeId;

    /**
     * 总课时，课程在整个学期的课时总量。
     */
    private Integer totalHours;

    /**
     * 周课时，每周需要安排的节数，是排课任务 week_hours 的来源。
     */
    private Integer weekHours;

    /**
     * 是否需要连堂：1 是，0 否。
     */
    private Integer needContinuous;

    /**
     * 连堂节数，仅 need_continuous = 1 时生效，且受排课规则 default_continuous_limit 限制。
     */
    private Integer continuousSize;

    /**
     * 是否需要专用教室：1 是，0 否。
     */
    private Integer needSpecialRoom;

    /**
     * 要求的教室类型，取值见字典 classroom_type；need_special_room = 1 或本字段非空时，
     * 算法按类型精确匹配教室。
     */
    private String roomType;

    /**
     * 是否核心课程：1 是，0 否。
     */
    private Integer isCoreCourse;

    /**
     * 是否允许跨天分布：1 允许同一课程的各节次分散在不同日期，0 不允许。
     */
    private Integer allowCrossDay;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
