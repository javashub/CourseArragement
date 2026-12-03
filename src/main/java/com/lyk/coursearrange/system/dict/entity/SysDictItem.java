package com.lyk.coursearrange.system.dict.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 字典项实体，映射 sys_dict_item 表。
 * 说明：(dict_type_code, item_code) 组合唯一；item_name 用于展示，item_value 用于落库，
 * is_default 标记下拉默认选中项，ext_json 承载额外扩展信息。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_dict_item")
public class SysDictItem extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属字典类型编码，同时参与 (dict_type_code, item_code) 唯一约束。
     */
    private String dictTypeCode;

    /**
     * 字典项编码，同一字典类型内唯一。
     */
    private String itemCode;

    /**
     * 字典项展示名称。
     */
    private String itemName;

    /**
     * 字典项取值，业务落库时可使用该值。
     */
    private String itemValue;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;

    /**
     * 排序号，列表按升序展示，数值越小越靠前。
     */
    private Integer sortNo;

    /**
     * 是否默认项：1 是，0 否。
     */
    private Integer isDefault;

    /**
     * 扩展信息 JSON，用于承载字典项的附加属性。
     */
    private String extJson;
}
