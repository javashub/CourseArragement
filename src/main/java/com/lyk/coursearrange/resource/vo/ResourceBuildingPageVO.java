package com.lyk.coursearrange.resource.vo;

import lombok.Data;

/**
 * 教学楼列表视图对象。
 */
@Data
public class ResourceBuildingPageVO {

    private Long id;

    private String buildingCode;

    private String buildingName;

    private Long campusId;

    private String campusName;

    private Long collegeId;

    private String buildingType;

    private Integer floorCount;

    private Integer status;

    private String remark;
}
