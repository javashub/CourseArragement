package com.lyk.coursearrange.resource.request;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 教师授课关系保存请求：单条与批量共用。
 */
@Data
public class TeacherCourseSaveRequest {

    /**
     * 教师 ID。
     */
    @NotNull(message = "教师不能为空")
    private Long teacherId;

    /**
     * 课程 ID，单条新增时使用。
     */
    private Long courseId;

    /**
     * 课程 ID 列表，批量新增时使用。
     */
    private List<Long> courseIds;

    /**
     * 允许授课校区 ID。
     */
    private Long campusId;

    /**
     * 允许授课学院 ID。
     */
    private Long collegeId;

    /**
     * 允许授课学段 ID。
     */
    private Long stageId;

    /**
     * 优先级，数值越小越优先，默认 1。
     */
    private Integer priorityLevel;
}
