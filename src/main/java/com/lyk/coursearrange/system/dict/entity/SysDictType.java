package com.lyk.coursearrange.system.dict.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 字典类型实体，映射 sys_dict_type 表。
 * 说明：dict_type_code 是前端字典请求的业务键（如 gender、course_type），字典项按该编码归类。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_dict_type")
public class SysDictType extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 字典类型编码，业务唯一键，前端按该值请求字典项。
     */
    private String dictTypeCode;

    /**
     * 字典类型名称。
     */
    private String dictTypeName;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;

    /**
     * 排序号，列表按升序展示，数值越小越靠前。
     */
    private Integer sortNo;
}
