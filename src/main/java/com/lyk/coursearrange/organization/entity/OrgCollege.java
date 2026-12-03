package com.lyk.coursearrange.organization.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学院实体，映射 org_college 表。
 * 说明：学院隶属某个校区，既是教学楼、教室的归属方（归属为空表示公共资源），
 * 也是按学院隔离数据权限（sys_role.data_scope_type = COLLEGE）时的过滤依据。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("org_college")
public class OrgCollege extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 学院编码，业务唯一键。
     */
    private String collegeCode;

    /**
     * 学院名称。
     */
    private String collegeName;

    /**
     * 所属校区 ID，关联 org_campus.id。
     */
    private Long campusId;

    /**
     * 学院负责人用户 ID，关联 sys_user.id。
     */
    private Long deanUserId;

    /**
     * 排序号，列表按升序展示，数值越小越靠前。
     */
    private Integer sortNo;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
