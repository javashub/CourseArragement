package com.lyk.coursearrange.resource.query;

import com.lyk.coursearrange.common.model.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教师授课关系分页查询对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TeacherCoursePageQuery extends PageQuery {

    /**
     * 教师 ID。
     */
    private Long teacherId;

    /**
     * 课程 ID。
     */
    private Long courseId;

    /**
     * 校区 ID。
     */
    private Long campusId;

    /**
     * 教师工号或姓名关键字。
     */
    private String teacherKeyword;
}
