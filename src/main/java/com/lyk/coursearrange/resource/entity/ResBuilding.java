package com.lyk.coursearrange.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教学楼实体，映射 res_building 表。
 * 说明：教学楼挂在校区下，college_id 为空表示公共教学楼；教室的 building_id 指向本表，
 * 排课时按教学楼归属判断教室是否属于任务所在校区或学院。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("res_building")
public class ResBuilding extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 教学楼编码，业务唯一键。
     */
    private String buildingCode;

    /**
     * 教学楼名称。
     */
    private String buildingName;

    /**
     * 所属校区 ID，关联 org_campus.id。
     */
    private Long campusId;

    /**
     * 所属学院 ID，关联 org_college.id；为空表示公共教学楼。
     */
    private Long collegeId;

    /**
     * 教学楼类型（如教学楼 / 实验楼），取值由业务约定。
     */
    private String buildingType;

    /**
     * 楼层数，即该教学楼的总楼层。
     */
    private Integer floorCount;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
