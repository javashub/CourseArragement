package com.lyk.coursearrange.system.rbac.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 权限点实体，映射 sys_permission 表。
 * 说明：permission_code 是后端鉴权与前端按钮控制的唯一标识；
 * permission_type = API 时，resource_path 与 http_method 描述它保护的接口。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_permission")
public class SysPermission extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 权限编码，业务唯一键，是后端鉴权与前端按钮控制的标识。
     */
    private String permissionCode;

    /**
     * 权限名称。
     */
    private String permissionName;

    /**
     * 权限类型：MENU 菜单 / PAGE 页面 / BUTTON 按钮 / API 接口。
     */
    private String permissionType;

    /**
     * 资源路径；permission_type = API 时为受保护的接口路径。
     */
    private String resourcePath;

    /**
     * 接口请求方法（GET / POST / PUT /
     * DELETE），仅 permission_type = API 时使用。
     */
    private String httpMethod;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
