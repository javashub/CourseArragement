package com.lyk.coursearrange.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lyk.coursearrange.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教室实体，映射 res_classroom 表。
 * 说明：教室是最小排课资源单位，seat_count 与 room_type 参与容量和专用教室校验，
 * is_shared 表示跨学院共用；同一教室同一时间片只能承载一节课。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("res_classroom")
public class ResClassroom extends BaseEntity {

    /**
     * 主键 ID，数据库自增。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 教室编码，业务唯一键。
     */
    private String classroomCode;

    /**
     * 教室名称。
     */
    private String classroomName;

    /**
     * 所属校区 ID，关联 org_campus.id。
     */
    private Long campusId;

    /**
     * 所属学院 ID，关联 org_college.id。
     */
    private Long collegeId;

    /**
     * 所属教学楼 ID，关联 res_building.id。
     */
    private Long buildingId;

    /**
     * 所在楼层，用于课表与教室选择时展示。
     */
    private Integer floorNo;

    /**
     * 教室类型，取值见字典 classroom_type：NORMAL 普通 / MULTIMEDIA 多媒体 /
     * COMPUTER 机房 / LAB 实验室 / SPORT 体育场馆 / SPECIAL 专用教室。
     */
    private String roomType;

    /**
     * 座位数，排课时用于教室容量校验。
     */
    private Integer seatCount;

    /**
     * 是否共享教室：1 表示跨学院共用，0 表示仅归属学院使用。
     */
    private Integer isShared;

    /**
     * 状态：1 启用，0 停用。
     */
    private Integer status;
}
