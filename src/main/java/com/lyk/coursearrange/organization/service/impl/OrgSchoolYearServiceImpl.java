package com.lyk.coursearrange.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lyk.coursearrange.common.enums.ResultCode;
import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.organization.entity.OrgSchoolYear;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.mapper.OrgSchoolYearMapper;
import com.lyk.coursearrange.organization.mapper.OrgTermMapper;
import com.lyk.coursearrange.organization.request.OrgSchoolYearSaveRequest;
import com.lyk.coursearrange.organization.service.OrgSchoolYearService;
import com.lyk.coursearrange.organization.vo.SchoolYearVO;
import com.lyk.coursearrange.schedule.entity.SchTask;
import com.lyk.coursearrange.schedule.mapper.SchTaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 学年服务实现。
 * 说明：学年本身只描述区间，学期数与任务数由关联学期汇总而来。
 */
@Slf4j
@Service
public class OrgSchoolYearServiceImpl extends ServiceImpl<OrgSchoolYearMapper, OrgSchoolYear>
        implements OrgSchoolYearService {

    private final OrgTermMapper termMapper;
    private final SchTaskMapper schTaskMapper;

    public OrgSchoolYearServiceImpl(OrgTermMapper termMapper, SchTaskMapper schTaskMapper) {
        this.termMapper = termMapper;
        this.schTaskMapper = schTaskMapper;
    }

    @Override
    public List<SchoolYearVO> listVOs() {
        LambdaQueryWrapper<OrgSchoolYear> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(OrgSchoolYear::getStartDate);
        List<OrgSchoolYear> years = list(wrapper);
        if (years.isEmpty()) {
            return List.of();
        }

        List<OrgTerm> terms = termMapper.selectList(new LambdaQueryWrapper<OrgTerm>());
        Map<Long, Long> termCountByYear = new HashMap<>();
        Map<Long, Long> taskCountByTerm = countTasksByTerm();
        Map<Long, Long> taskCountByYear = new HashMap<>();
        for (OrgTerm term : terms) {
            termCountByYear.merge(term.getSchoolYearId(), 1L, Long::sum);
            taskCountByYear.merge(term.getSchoolYearId(),
                    taskCountByTerm.getOrDefault(term.getId(), 0L), Long::sum);
        }

        List<SchoolYearVO> result = new ArrayList<>(years.size());
        for (OrgSchoolYear year : years) {
            result.add(SchoolYearVO.builder()
                    .id(year.getId())
                    .yearCode(year.getYearCode())
                    .yearName(year.getYearName())
                    .startDate(year.getStartDate() == null ? null : year.getStartDate().toLocalDate())
                    .endDate(year.getEndDate() == null ? null : year.getEndDate().toLocalDate())
                    .isCurrent(year.getIsCurrent())
                    .status(year.getStatus())
                    .remark(year.getRemark())
                    .termCount(termCountByYear.getOrDefault(year.getId(), 0L))
                    .taskCount(taskCountByYear.getOrDefault(year.getId(), 0L))
                    .build());
        }
        return result;
    }

    @Override
    public OrgSchoolYear saveYear(OrgSchoolYearSaveRequest request) {
        validateDates(request);
        validateYearCodeUnique(request.getId(), request.getYearCode());
        OrgSchoolYear entity = request.getId() == null ? new OrgSchoolYear() : getYearOrThrow(request.getId());
        BeanUtils.copyProperties(request, entity, "startDate", "endDate");
        entity.setStartDate(request.getStartDate().atStartOfDay());
        entity.setEndDate(request.getEndDate().atTime(LocalTime.MAX));
        entity.setIsCurrent(request.getIsCurrent() == null ? 0 : request.getIsCurrent());
        entity.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        saveOrUpdate(entity);
        if (entity.getIsCurrent() != null && entity.getIsCurrent() == 1) {
            clearOtherCurrent(entity.getId());
        }
        log.info("保存学年成功，yearCode={}, id={}", entity.getYearCode(), entity.getId());
        return entity;
    }

    @Override
    public void deleteYear(Long id) {
        OrgSchoolYear year = getYearOrThrow(id);
        long termCount = termMapper.selectCount(new LambdaQueryWrapper<OrgTerm>()
                .eq(OrgTerm::getSchoolYearId, id));
        if (termCount > 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR,
                    "该学年下仍有 " + termCount + " 个学期，请先删除或转移到其他学年");
        }
        removeById(id);
        log.info("删除学年成功，yearCode={}, id={}", year.getYearCode(), id);
    }

    /**
     * 统计每个学期的任务数量，供学年与学期列表复用。
     */
    private Map<Long, Long> countTasksByTerm() {
        List<Map<String, Object>> rows = schTaskMapper.selectMaps(new QueryWrapper<SchTask>()
                .select("term_id", "COUNT(*) AS task_count")
                .groupBy("term_id"));
        Map<Long, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object termId = row.get("term_id");
            Object count = row.get("task_count");
            if (termId != null && count != null) {
                result.put(Long.valueOf(termId.toString()), Long.valueOf(count.toString()));
            }
        }
        return result;
    }

    /**
     * 同一时刻只允许一个当前学年。
     */
    private void clearOtherCurrent(Long id) {
        LambdaQueryWrapper<OrgSchoolYear> wrapper = new LambdaQueryWrapper<>();
        wrapper.ne(OrgSchoolYear::getId, id).eq(OrgSchoolYear::getIsCurrent, 1);
        for (OrgSchoolYear other : list(wrapper)) {
            other.setIsCurrent(0);
            updateById(other);
        }
    }

    private void validateDates(OrgSchoolYearSaveRequest request) {
        if (request.getEndDate() == null || request.getStartDate() == null) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "学年起止日期不能为空");
        }
        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "学年结束日期必须晚于开始日期");
        }
    }

    private void validateYearCodeUnique(Long id, String yearCode) {
        LambdaQueryWrapper<OrgSchoolYear> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrgSchoolYear::getYearCode, yearCode)
                .ne(id != null, OrgSchoolYear::getId, id);
        if (count(wrapper) > 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "学年编码已存在");
        }
    }

    private OrgSchoolYear getYearOrThrow(Long id) {
        OrgSchoolYear year = getById(id);
        if (year == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学年不存在");
        }
        return year;
    }
}
