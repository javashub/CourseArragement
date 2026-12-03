package com.lyk.coursearrange.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学生实体，映射 res_student 表。
 * 说明：学生挂在行政班下，user_id 关联登录账号；
 * 排课按行政班统计人数（student_count），学生个体不直接进入排课约束。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("res_student")
public class ResStudent extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 学号，业务唯一键。
     */
    private String studentCode;

    /**
     * 学生姓名。
     */
    private String studentName;

    /**
     * 性别，取值见字典 gender：MALE / FEMALE / UNKNOWN。
     */
    private String gender;

    /**
     * 手机号。
     */
    private String mobile;

    /**
     * 邮箱。
     */
    private String email;

    /**
     * 所属校区 ID，关联 org_campus.id。
     */
    private Long campusId;

    /**
     * 所属学院 ID，关联 org_college.id。
     */
    private Long collegeId;

    /**
     * 所属学段 ID，关联 org_stage.id。
     */
    private Long stageId;

    /**
     * 所属年级 ID，关联 org_grade.id。
     */
    private Long gradeId;

    /**
     * 所属专业 ID，关联 org_major.id。
     */
    private Long majorId;

    /**
     * 所属行政班 ID，关联 org_admin_class.id。
     */
    private Long adminClassId;

    /**
     * 入学年份，如 2024。
     */
    private Integer entryYear;

    /**
     * 关联的系统用户 ID，关联 sys_user.id；由资源档案同步逻辑与登录账号绑定。
     */
    private Long userId;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
