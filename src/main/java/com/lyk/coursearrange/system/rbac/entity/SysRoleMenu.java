package com.lyk.coursearrange.system.rbac.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色菜单关联实体，映射 sys_role_menu 表。
 * 说明：控制角色能看到哪些菜单与页面，改动后需同步前端路由的 meta.permission。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role_menu")
public class SysRoleMenu extends BaseEntity {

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
     * 菜单 ID，关联 sys_menu.id。
     */
    private Long menuId;
}
