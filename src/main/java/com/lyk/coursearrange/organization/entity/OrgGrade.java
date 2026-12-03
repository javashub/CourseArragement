package com.lyk.coursearrange.organization.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 年级实体，映射 org_grade 表。
 * 说明：年级挂在学段与学年下，entry_year / graduate_year 描述入学与毕业年份；
 * 行政班与排课任务按年级归档，grade_id 是排课结果按年级统计的维度。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("org_grade")
public class OrgGrade extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 年级编码，业务唯一键。
     */
    private String gradeCode;

    /**
     * 年级名称。
     */
    private String gradeName;

    /**
     * 学段 ID，关联 org_stage.id。
     */
    private Long stageId;

    /**
     * 所属学年 ID，关联 org_school_year.id。
     */
    private Long schoolYearId;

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
     * 入学年份，如 2024。
     */
    private Integer entryYear;

    /**
     * 毕业年份，如 2027。
     */
    private Integer graduateYear;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
