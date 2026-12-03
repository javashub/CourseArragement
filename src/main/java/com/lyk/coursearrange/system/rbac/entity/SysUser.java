package com.lyk.coursearrange.system.rbac.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户实体，映射 sys_user 表。
 * 说明：username 为登录账号，password_hash 保存 BCrypt 哈希（password_salt 为历史预留，BCrypt 下为空）；
 * source_type + source_id 描述账号是否由教师 / 学生档案导入生成，用于反查档案与幂等同步。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户编码，业务唯一键。
     */
    private String userCode;

    /**
     * 登录账号，全局唯一，登录时按该值查找用户。
     */
    private String username;

    /**
     * 密码哈希，使用 BCrypt 保存，不可逆。
     */
    private String passwordHash;

    /**
     * 历史预留的盐值字段；BCrypt 自带盐值，本列留空。
     */
    private String passwordSalt;

    /**
     * 真实姓名，用于右上角展示、审批与日志留痕。
     */
    private String realName;

    /**
     * 显示昵称，可为空；展示时优先取昵称，为空回落真实姓名。
     */
    private String displayName;

    /**
     * 手机号。
     */
    private String mobile;

    /**
     * 邮箱。
     */
    private String email;

    /**
     * 用户类型：admin 管理员 / teacher 教师 / student 学生 /
     * parent 家长。
     */
    private String userType;

    /**
     * 账号来源：LOCAL 本地创建 / IMPORT 档案导入 /
     * THIRD_PARTY 第三方同步。
     */
    private String sourceType;

    /**
     * 来源业务主键，如教师 ID 或学生 ID；指向哪张表由 sourceType 决定，因此不是固定外键。
     */
    private Long sourceId;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;

    /**
     * 最后登录时间，登录成功后刷新。
     */
    private LocalDateTime lastLoginAt;

    /**
     * 最后登录 IP，登录成功后刷新，用于安全审计。
     */
    private String lastLoginIp;

    /**
     * 界面主题偏好：daylight / deep-teal / top-nav。
     */
    private String uiTheme;
}
