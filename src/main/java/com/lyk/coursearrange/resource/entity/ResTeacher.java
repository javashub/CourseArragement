package com.lyk.coursearrange.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教师实体，映射 res_teacher 表。
 * 说明：teacher_code 是排课任务与课表结果中的教师标识；
 * max_week_hours / max_day_hours / forbidden_time_slots 是教师维度的硬约束，
 * allow_cross_campus / allow_cross_college 决定其可授课的校区与学院范围。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("res_teacher")
public class ResTeacher extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 教师工号，业务唯一键；排课任务与课表结果按该编码识别教师。
     */
    private String teacherCode;

    /**
     * 教师姓名。
     */
    private String teacherName;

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
     * 教师职称，取值见字典 teacher_title。
     */
    private String titleName;

    /**
     * 默认所属校区 ID，关联 org_campus.id。
     */
    private Long campusId;

    /**
     * 默认所属学院 ID，关联 org_college.id。
     */
    private Long collegeId;

    /**
     * 默认所属学段 ID，关联 org_stage.id。
     */
    private Long stageId;

    /**
     * 是否允许跨校区授课：1 允许，0 只在本校区排课。
     */
    private Integer allowCrossCampus;

    /**
     * 是否允许跨学院授课：1 允许，0 只在本学院排课。
     */
    private Integer allowCrossCollege;

    /**
     * 每周最大课时，超出即判为违反教师周负担约束。
     */
    private Integer maxWeekHours;

    /**
     * 每日最大课时，超出即判为违反教师日负担约束。
     */
    private Integer maxDayHours;

    /**
     * 教师禁排时间片编码，逗号分隔；编码为「星期 + 节次」（如 0103 表示周一第 3 节），
     * 排课命中即判为教师禁排违规。
     */
    private String forbiddenTimeSlots;

    /**
     * 任职状态，默认 ACTIVE（在职），如离职需改为其它取值以停止排课选用。
     */
    private String hireStatus;

    /**
     * 关联的系统用户 ID，关联 sys_user.id；由资源档案同步逻辑与登录账号绑定。
     */
    private Long userId;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
