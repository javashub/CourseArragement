package com.lyk.coursearrange.organization.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 校区实体，映射 org_campus 表。
 * 说明：校区是组织架构与资源配置的最上层维度，学院、年级、班级、教师、教室都挂在校区下；
 * 排课任务、排课规则与时间片通过 campus_id 决定可用的作息与资源范围。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("org_campus")
public class OrgCampus extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 校区编码，业务唯一键，对外引用校区时使用。
     */
    private String campusCode;

    /**
     * 校区名称。
     */
    private String campusName;

    /**
     * 校区类型（如主校区 / 分校区），取值由业务约定。
     */
    private String campusType;

    /**
     * 所属省行政区划代码，关联 org_region_division.region_code。
     */
    private String provinceCode;

    /**
     * 所属市行政区划代码，关联 org_region_division.region_code。
     */
    private String cityCode;

    /**
     * 所属区县行政区划代码，关联 org_region_division.region_code。
     */
    private String districtCode;

    /**
     * 详细地址。
     */
    private String address;

    /**
     * 排序号，列表按升序展示，数值越小越靠前。
     */
    private Integer sortNo;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
