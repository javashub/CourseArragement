package com.lyk.coursearrange.resource.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lyk.coursearrange.common.api.PageResponse;
import com.lyk.coursearrange.common.enums.ResultCode;
import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.organization.entity.OrgCampus;
import com.lyk.coursearrange.organization.entity.OrgCollege;
import com.lyk.coursearrange.organization.entity.OrgStage;
import com.lyk.coursearrange.organization.service.OrgCampusService;
import com.lyk.coursearrange.organization.service.OrgCollegeService;
import com.lyk.coursearrange.organization.service.OrgStageService;
import com.lyk.coursearrange.resource.entity.ResCourse;
import com.lyk.coursearrange.resource.entity.ResTeacher;
import com.lyk.coursearrange.resource.entity.ResTeacherCourse;
import com.lyk.coursearrange.resource.mapper.ResTeacherCourseMapper;
import com.lyk.coursearrange.resource.query.TeacherCoursePageQuery;
import com.lyk.coursearrange.resource.request.TeacherCourseSaveRequest;
import com.lyk.coursearrange.resource.service.ResCourseService;
import com.lyk.coursearrange.resource.service.ResTeacherService;
import com.lyk.coursearrange.resource.service.TeacherCourseService;
import com.lyk.coursearrange.resource.vo.TeacherCourseVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 教师授课关系服务实现。
 */
@Service
public class TeacherCourseServiceImpl extends ServiceImpl<ResTeacherCourseMapper, ResTeacherCourse>
        implements TeacherCourseService {

    private final ResTeacherService teacherService;
    private final ResCourseService courseService;
    private final OrgCampusService campusService;
    private final OrgCollegeService collegeService;
    private final OrgStageService stageService;

    public TeacherCourseServiceImpl(ResTeacherService teacherService,
                                    ResCourseService courseService,
                                    OrgCampusService campusService,
                                    OrgCollegeService collegeService,
                                    OrgStageService stageService) {
        this.teacherService = teacherService;
        this.courseService = courseService;
        this.campusService = campusService;
        this.collegeService = collegeService;
        this.stageService = stageService;
    }

    @Override
    public PageResponse<TeacherCourseVO> pageRelations(TeacherCoursePageQuery query) {
        LambdaQueryWrapper<ResTeacherCourse> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ResTeacherCourse::getDeleted, 0)
                .eq(query.getTeacherId() != null, ResTeacherCourse::getTeacherId, query.getTeacherId())
                .eq(query.getCourseId() != null, ResTeacherCourse::getCourseId, query.getCourseId())
                .eq(query.getCampusId() != null, ResTeacherCourse::getCampusId, query.getCampusId())
                .in(!resolveTeacherIdsByKeyword(query.getTeacherKeyword()).isEmpty(),
                        ResTeacherCourse::getTeacherId, resolveTeacherIdsByKeyword(query.getTeacherKeyword()))
                .orderByDesc(ResTeacherCourse::getUpdatedAt)
                .orderByDesc(ResTeacherCourse::getId);

        Page<ResTeacherCourse> page = page(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<TeacherCourseVO> records = toVOs(page.getRecords());
        return PageResponse.<TeacherCourseVO>builder()
                .pageNum(page.getCurrent())
                .pageSize(page.getSize())
                .total(page.getTotal())
                .records(records)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int saveRelations(TeacherCourseSaveRequest request) {
        if (request == null || request.getTeacherId() == null) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "教师不能为空");
        }
        ResTeacher teacher = teacherService.getById(request.getTeacherId());
        if (teacher == null || (teacher.getDeleted() != null && teacher.getDeleted() == 1)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "教师不存在");
        }
        List<Long> courseIds = request.getCourseIds() != null && !request.getCourseIds().isEmpty()
                ? request.getCourseIds().stream().filter(Objects::nonNull).distinct().toList()
                : (request.getCourseId() == null ? List.of() : List.of(request.getCourseId()));
        if (courseIds.isEmpty()) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "至少选择一门课程");
        }
        Set<Long> existing = list(new LambdaQueryWrapper<ResTeacherCourse>()
                .eq(ResTeacherCourse::getDeleted, 0)
                .eq(ResTeacherCourse::getTeacherId, request.getTeacherId())
                .in(ResTeacherCourse::getCourseId, courseIds))
                .stream()
                .map(ResTeacherCourse::getCourseId)
                .collect(Collectors.toSet());
        List<Long> toInsert = courseIds.stream().filter(id -> !existing.contains(id)).toList();
        if (toInsert.isEmpty()) {
            return 0;
        }
        int priority = request.getPriorityLevel() == null ? 1 : request.getPriorityLevel();
        List<ResTeacherCourse> rows = toInsert.stream().map(courseId -> {
            ResTeacherCourse relation = new ResTeacherCourse();
            relation.setTeacherId(request.getTeacherId());
            relation.setCourseId(courseId);
            relation.setCampusId(request.getCampusId());
            relation.setCollegeId(request.getCollegeId());
            relation.setStageId(request.getStageId());
            relation.setPriorityLevel(priority);
            return relation;
        }).toList();
        saveBatch(rows);
        return rows.size();
    }

    @Override
    public void deleteRelation(Long id) {
        ResTeacherCourse relation = getById(id);
        if (relation == null || (relation.getDeleted() != null && relation.getDeleted() == 1)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "授课关系不存在");
        }
        // 逻辑删除统一走 removeById，避免 updateById 绕过 @TableLogic
        removeById(id);
    }

    @Override
    public List<String> listEligibleTeacherCodes(String courseNo) {
        if (!StringUtils.hasText(courseNo)) {
            return List.of();
        }
        ResCourse course = courseService.getOne(new LambdaQueryWrapper<ResCourse>()
                .eq(ResCourse::getDeleted, 0)
                .eq(ResCourse::getCourseCode, courseNo)
                .last("limit 1"), false);
        if (course == null) {
            return List.of();
        }
        List<ResTeacherCourse> relations = list(new LambdaQueryWrapper<ResTeacherCourse>()
                .eq(ResTeacherCourse::getDeleted, 0)
                .eq(ResTeacherCourse::getCourseId, course.getId()));
        if (relations.isEmpty()) {
            return List.of();
        }
        List<Long> teacherIds = relations.stream().map(ResTeacherCourse::getTeacherId).distinct().toList();
        return teacherService.listByIds(teacherIds).stream()
                .map(ResTeacher::getTeacherCode)
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public boolean isCourseMaintained(String courseNo) {
        return !listEligibleTeacherCodes(courseNo).isEmpty();
    }

    /**
     * 按关键字查教师 ID，供分页过滤使用；关键字为空时返回空集合。
     */
    private Set<Long> resolveTeacherIdsByKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return Set.of();
        }
        String trimmed = keyword.trim();
        return teacherService.list(new LambdaQueryWrapper<ResTeacher>()
                        .eq(ResTeacher::getDeleted, 0)
                        .and(w -> w.like(ResTeacher::getTeacherCode, trimmed)
                                .or()
                                .like(ResTeacher::getTeacherName, trimmed)))
                .stream()
                .map(ResTeacher::getId)
                .collect(Collectors.toCollection(HashSet::new));
    }

    /**
     * 批量补全教师、课程、校区、学院、学段名称后的视图对象。
     */
    private List<TeacherCourseVO> toVOs(List<ResTeacherCourse> rows) {
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        Map<Long, ResTeacher> teachers = loadByIds(rows.stream().map(ResTeacherCourse::getTeacherId).toList(),
                ids -> teacherService.listByIds(ids), ResTeacher::getId);
        Map<Long, ResCourse> courses = loadByIds(rows.stream().map(ResTeacherCourse::getCourseId).toList(),
                ids -> courseService.listByIds(ids), ResCourse::getId);
        Map<Long, String> campusNames = loadNames(rows.stream().map(ResTeacherCourse::getCampusId).toList(),
                ids -> campusService.listByIds(ids), OrgCampus::getId, OrgCampus::getCampusName);
        Map<Long, String> collegeNames = loadNames(rows.stream().map(ResTeacherCourse::getCollegeId).toList(),
                ids -> collegeService.listByIds(ids), OrgCollege::getId, OrgCollege::getCollegeName);
        Map<Long, String> stageNames = loadNames(rows.stream().map(ResTeacherCourse::getStageId).toList(),
                ids -> stageService.listByIds(ids), OrgStage::getId, OrgStage::getStageName);
        return rows.stream().map(row -> {
            TeacherCourseVO vo = new TeacherCourseVO();
            vo.setId(row.getId());
            vo.setTeacherId(row.getTeacherId());
            vo.setCourseId(row.getCourseId());
            ResTeacher teacher = teachers.get(row.getTeacherId());
            if (teacher != null) {
                vo.setTeacherCode(teacher.getTeacherCode());
                vo.setTeacherName(teacher.getTeacherName());
            }
            ResCourse course = courses.get(row.getCourseId());
            if (course != null) {
                vo.setCourseCode(course.getCourseCode());
                vo.setCourseName(course.getCourseName());
            }
            vo.setCampusId(row.getCampusId());
            vo.setCampusName(row.getCampusId() == null ? null : campusNames.get(row.getCampusId()));
            vo.setCollegeId(row.getCollegeId());
            vo.setCollegeName(row.getCollegeId() == null ? null : collegeNames.get(row.getCollegeId()));
            vo.setStageId(row.getStageId());
            vo.setStageName(row.getStageId() == null ? null : stageNames.get(row.getStageId()));
            vo.setPriorityLevel(row.getPriorityLevel());
            return vo;
        }).toList();
    }

    private <T> Map<Long, T> loadByIds(Collection<Long> ids,
                                       Function<List<Long>, List<T>> loader,
                                       Function<T, Long> idGetter) {
        List<Long> distinct = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        return loader.apply(distinct).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(idGetter, item -> item, (left, right) -> left));
    }

    private <T> Map<Long, String> loadNames(Collection<Long> ids,
                                            Function<List<Long>, List<T>> loader,
                                            Function<T, Long> idGetter,
                                            Function<T, String> nameGetter) {
        List<Long> distinct = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        return loader.apply(distinct).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(idGetter, nameGetter, (left, right) -> left));
    }
}
