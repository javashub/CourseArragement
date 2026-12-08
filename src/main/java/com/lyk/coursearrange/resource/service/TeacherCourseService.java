package com.lyk.coursearrange.resource.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lyk.coursearrange.common.api.PageResponse;
import com.lyk.coursearrange.resource.entity.ResTeacherCourse;
import com.lyk.coursearrange.resource.query.TeacherCoursePageQuery;
import com.lyk.coursearrange.resource.request.TeacherCourseSaveRequest;
import com.lyk.coursearrange.resource.vo.TeacherCourseVO;

import java.util.List;

/**
 * 教师授课关系服务。
 */
public interface TeacherCourseService extends IService<ResTeacherCourse> {

    /**
     * 分页查询授课关系。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    PageResponse<TeacherCourseVO> pageRelations(TeacherCoursePageQuery query);

    /**
     * 新增或批量新增授课关系，已存在的关系跳过。
     *
     * @param request 保存请求
     * @return 实际新增条数
     */
    int saveRelations(TeacherCourseSaveRequest request);

    /**
     * 删除一条授课关系。
     *
     * @param id 关系主键
     */
    void deleteRelation(Long id);

    /**
     * 查询某门课程具备授课资格的教师工号。
     *
     * @param courseNo 课程编码
     * @return 教师工号列表；课程未维护时返回空列表
     */
    List<String> listEligibleTeacherCodes(String courseNo);

    /**
     * 查询某门课程是否已维护授课关系。
     *
     * @param courseNo 课程编码
     * @return 是否已维护
     */
    boolean isCourseMaintained(String courseNo);
}
