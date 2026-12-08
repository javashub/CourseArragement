package com.lyk.coursearrange.resource.vo;

import lombok.Data;

/**
 * 教师授课关系视图对象。
 */
@Data
public class TeacherCourseVO {

    private Long id;

    private Long teacherId;

    private String teacherCode;

    private String teacherName;

    private Long courseId;

    private String courseCode;

    private String courseName;

    private Long campusId;

    private String campusName;

    private Long collegeId;

    private String collegeName;

    private Long stageId;

    private String stageName;

    private Integer priorityLevel;
}
