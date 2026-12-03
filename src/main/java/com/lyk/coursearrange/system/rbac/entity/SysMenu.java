package com.lyk.coursearrange.system.rbac.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 菜单实体，映射 sys_menu 表。
 * 说明：parent_id 自关联构成菜单树（0 表示顶级）；menu_type 区分目录、菜单与按钮；
 * permission_code 与 sys_permission 对应，前端按 route_path / component_path 生成路由，
 * 并用 meta.permission 做按钮级控制。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu")
public class SysMenu extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 菜单编码，业务唯一键。
     */
    private String menuCode;

    /**
     * 父级菜单 ID，关联本表 id；0 表示顶级菜单。
     */
    private Long parentId;

    /**
     * 菜单名称。
     */
    private String menuName;

    /**
     * 菜单类型：CATALOG 目录 / MENU 菜单 / BUTTON 按钮。
     */
    private String menuType;

    /**
     * 前端路由名称（router name），用于生成前端路由。
     */
    private String routeName;

    /**
     * 前端路由路径，前端按该值生成路由表。
     */
    private String routePath;

    /**
     * 前端组件路径，与 routePath 一起决定页面加载哪个组件。
     */
    private String componentPath;

    /**
     * 菜单图标名称。
     */
    private String icon;

    /**
     * 关联权限编码，对应 sys_permission.permission_code；前端路由 meta.permission 取值来源。
     */
    private String permissionCode;

    /**
     * 是否隐藏：1 不在侧边栏展示（仍可通过路由访问），0 正常展示。
     */
    private Integer isHidden;

    /**
     * 是否缓存页面：1 表示用 keep-alive 保留组件状态，0 每次进入重新加载。
     */
    private Integer isKeepAlive;

    /**
     * 排序号，列表按升序展示，数值越小越靠前。
     */
    private Integer sortNo;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
