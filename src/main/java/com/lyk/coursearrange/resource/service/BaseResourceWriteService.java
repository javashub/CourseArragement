package com.lyk.coursearrange.resource.service;

import com.lyk.coursearrange.resource.entity.ResCourse;
import com.lyk.coursearrange.resource.entity.ResStudent;
import com.lyk.coursearrange.resource.entity.ResTeacher;
import com.lyk.coursearrange.resource.request.ResourceBuildingSaveRequest;
import com.lyk.coursearrange.resource.request.ResourceClassroomSaveRequest;
import com.lyk.coursearrange.resource.request.ResourceCourseSaveRequest;
import com.lyk.coursearrange.resource.request.ResourceStudentSaveRequest;
import com.lyk.coursearrange.resource.request.ResourceTeacherSaveRequest;
import com.lyk.coursearrange.resource.vo.ResourceClassroomPageVO;

/**
 * 基础资源写服务。
 */
public interface BaseResourceWriteService {

    ResTeacher saveTeacher(ResourceTeacherSaveRequest request);

    void changeTeacherStatus(Long id, Integer status);

    void deleteTeacher(Long id);

    ResStudent saveStudent(ResourceStudentSaveRequest request);

    void changeStudentStatus(Long id, Integer status);

    void deleteStudent(Long id);

    ResCourse saveCourse(ResourceCourseSaveRequest request);

    void changeCourseStatus(Long id, Integer status);

    void deleteCourse(Long id);

    ResourceClassroomPageVO saveClassroom(ResourceClassroomSaveRequest request);

    void deleteClassroom(Long id);

    /**
     * 新增或更新教学楼（按编码唯一）。
     *
     * @param id 主键，null 表示新增
     * @param request 保存请求
     */
    void saveBuilding(Long id, ResourceBuildingSaveRequest request);

    /**
     * 逻辑删除教学楼。
     *
     * @param id 主键
     */
    void deleteBuilding(Long id);
}
