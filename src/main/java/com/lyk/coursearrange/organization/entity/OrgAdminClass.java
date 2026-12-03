package com.lyk.coursearrange.organization.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 行政班实体，映射 org_admin_class 表。
 * 说明：行政班是固定建制的学生班级（class_mode = FIXED），排课任务的 admin_class_id 指向本表；
 * forbidden_time_slots 与教师禁排共同构成班级、教师两个维度的硬约束，命中即判定该时间片不可排。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("org_admin_class")
public class OrgAdminClass extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 行政班编码，业务唯一键。
     */
    private String classCode;

    /**
     * 行政班名称。
     */
    private String className;

    /**
     * 所属年级 ID，关联 org_grade.id。
     */
    private Long gradeId;

    /**
     * 所属校区 ID，关联 org_campus.id。
     */
    private Long campusId;

    /**
     * 所属学院 ID，关联 org_college.id。
     */
    private Long collegeId;

    /**
     * 所属专业 ID，关联 org_major.id。
     */
    private Long majorId;

    /**
     * 所属学段 ID，关联 org_stage.id。
     */
    private Long stageId;

    /**
     * 班主任教师 ID，关联 res_teacher.id。
     */
    private Long headTeacherId;

    /**
     * 班级学生人数，排课时用于教室容量校验。
     */
    private Integer studentCount;

    /**
     * 班级模式：FIXED 固定班 / SHIFT 走班。
     */
    private String classMode;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;

    /**
     * 班级禁排时间片编码，逗号分隔；编码为「星期 + 节次」（如 0103 表示周一第 3 节），
     * 排课命中即判为班级禁排违规。
     */
    private String forbiddenTimeSlots;
}
