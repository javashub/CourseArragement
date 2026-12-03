package com.lyk.coursearrange.common.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 业务实体公共基类。
 * 说明：统一收敛审计字段（创建人、更新人、创建时间、更新时间）、逻辑删除字段 deleted 与备注，
 * 由 MyBatis-Plus 负责自动填充与逻辑删除过滤；业务实体继承后只声明自有列即可。
 * deleted 约定：0 正常，1 已删除；删除只能走 removeById / remove，不能用 updateById 直接置 1。
 */
@Data
public abstract class BaseEntity implements Serializable {

    /**
     * 创建人。
     */
    @TableField(fill = FieldFill.INSERT)
    private Long createdBy;

    /**
     * 更新人。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedBy;

    /**
     * 创建时间。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除标记。
     */
    @TableLogic
    private Integer deleted;

    /**
     * 备注。
     */
    private String remark;
}
