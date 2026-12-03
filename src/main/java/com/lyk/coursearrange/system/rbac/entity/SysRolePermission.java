package com.lyk.coursearrange.system.rbac.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色权限关联实体，映射 sys_role_permission 表。
 * 说明：角色与权限点的绑定关系，登录时汇总为当前用户的权限编码集合。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role_permission")
public class SysRolePermission extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 角色 ID，关联 sys_role.id。
     */
    private Long roleId;

    /**
     * 权限 ID，关联 sys_permission.id。
     */
    private Long permissionId;
}
