package com.lyk.coursearrange.resource.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 教师授课关系实体，映射 res_teacher_course 表。
 * 说明：以教师与课程的组合表达「可授课程」，并携带适用范围（校区/学院/学段）与优先级；
 * 排课时用于校验任务教师是否具备该课程资格。
 *
 * <p>该表没有 remark 列，因此不继承 {@link com.lyk.coursearrange.common.entity.BaseEntity}，
 * 只声明实际存在的审计字段，避免 MyBatis 生成带 remark 的 SQL。</p>
 */
@Data
@TableName("res_teacher_course")
public class ResTeacherCourse implements Serializable {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 教师 ID。
     */
    private Long teacherId;

    /**
     * 课程 ID。
     */
    private Long courseId;

    /**
     * 允许授课校区 ID。
     */
    private Long campusId;

    /**
     * 允许授课学院 ID。
     */
    private Long collegeId;

    /**
     * 允许授课学段 ID。
     */
    private Long stageId;

    /**
     * 优先级，数值越小越优先。
     */
    private Integer priorityLevel;

    /**
     * 创建人。
     */
    @TableField(fill = FieldFill.INSERT)
    private Long createdBy;

    /**
     * 更新人。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedBy;

    /**
     * 创建时间。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除标记：0 正常、1 删除。
     */
    @TableLogic
    private Integer deleted;
}
