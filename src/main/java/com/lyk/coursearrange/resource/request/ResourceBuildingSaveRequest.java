package com.lyk.coursearrange.resource.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 教学楼保存请求。
 */
@Data
public class ResourceBuildingSaveRequest {

    /**
     * 教学楼编码，业务唯一键。
     */
    @NotBlank(message = "教学楼编码不能为空")
    private String buildingCode;

    /**
     * 教学楼名称。
     */
    @NotBlank(message = "教学楼名称不能为空")
    private String buildingName;

    /**
     * 所属校区 ID。
     */
    private Long campusId;

    /**
     * 所属学院 ID。
     */
    private Long collegeId;

    /**
     * 教学楼类型。
     */
    private String buildingType;

    /**
     * 楼层数。
     */
    private Integer floorCount;

    /**
     * 状态：1 启用、0 停用。
     */
    private Integer status;

    /**
     * 备注。
     */
    private String remark;
}
