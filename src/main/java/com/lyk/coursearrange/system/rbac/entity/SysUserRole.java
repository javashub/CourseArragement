package com.lyk.coursearrange.system.rbac.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户角色关联实体，映射 sys_user_role 表。
 * 说明：一个用户可挂多个角色，权限取并集；本表只负责关联，不承载授权逻辑。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user_role")
public class SysUserRole extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户 ID，关联 sys_user.id。
     */
    private Long userId;

    /**
     * 角色 ID，关联 sys_role.id。
     */
    private Long roleId;
}
