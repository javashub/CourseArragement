package com.lyk.coursearrange.resource.vo;

import lombok.Data;

/**
 * 教室选项视图对象：供排课任务固定教室等下拉选择使用。
 */
@Data
public class ResourceClassroomOptionVO {

    private Long id;

    private String classroomCode;

    private String classroomName;

    private String roomType;

    private Integer seatCount;
}
