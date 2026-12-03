package com.lyk.coursearrange.system.rbac.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色实体，映射 sys_role 表。
 * 说明：role_type 区分系统内置角色与自定义角色；data_scope_type 决定该角色可见的数据范围，
 * 是「全部 / 本校区 / 本学院 / 仅本人 / 自定义」数据权限的判定依据。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class SysRole extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 角色编码，业务唯一键，鉴权时按编码识别角色。
     */
    private String roleCode;

    /**
     * 角色名称。
     */
    private String roleName;

    /**
     * 角色类型：SYSTEM 系统内置 / CUSTOM 自定义。
     */
    private String roleType;

    /**
     * 数据范围：ALL 全部 / CAMPUS 本校区 / COLLEGE 本学院 /
     * SELF 仅本人 / CUSTOM 自定义。
     */
    private String dataScopeType;

    /**
     * 排序号，列表按升序展示，数值越小越靠前。
     */
    private Integer sortNo;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
