package com.lyk.coursearrange.resource.controller;

import com.lyk.coursearrange.common.ServerResponse;
import com.lyk.coursearrange.resource.query.TeacherCoursePageQuery;
import com.lyk.coursearrange.resource.request.TeacherCourseSaveRequest;
import com.lyk.coursearrange.resource.service.TeacherCourseService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 教师授课关系控制器：维护教师可授课程，供排课资格校验与任务表单联动。
 */
@RestController
@RequestMapping("/api/resources/teacher-courses")
public class TeacherCourseController {

    private final TeacherCourseService teacherCourseService;

    public TeacherCourseController(TeacherCourseService teacherCourseService) {
        this.teacherCourseService = teacherCourseService;
    }

    @GetMapping("/page")
    public ServerResponse<?> page(@Validated @ModelAttribute TeacherCoursePageQuery query) {
        return ServerResponse.ofSuccess(teacherCourseService.pageRelations(query));
    }

    /**
     * 新增授课关系：单条传 courseId，批量传 courseIds，已存在的关系会被跳过。
     */
    @PostMapping
    public ServerResponse<?> save(@Validated @RequestBody TeacherCourseSaveRequest request) {
        int created = teacherCourseService.saveRelations(request);
        return ServerResponse.ofSuccess(created > 0 ? "授课关系保存成功" : "授课关系已存在，未新增");
    }

    @DeleteMapping("/{id}")
    public ServerResponse<?> delete(@PathVariable("id") Long id) {
        teacherCourseService.deleteRelation(id);
        return ServerResponse.ofSuccess("授课关系删除成功");
    }

    /**
     * 查询某门课程的授课教师工号，供排课任务表单优先展示。
     */
    @GetMapping("/teachers")
    public ServerResponse<?> eligibleTeachers(@RequestParam("courseNo") String courseNo) {
        return ServerResponse.ofSuccess(teacherCourseService.listEligibleTeacherCodes(courseNo));
    }
}
