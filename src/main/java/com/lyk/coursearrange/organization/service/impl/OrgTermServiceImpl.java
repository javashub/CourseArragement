package com.lyk.coursearrange.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lyk.coursearrange.common.enums.ResultCode;
import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.organization.entity.OrgSchoolYear;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.mapper.OrgTermMapper;
import com.lyk.coursearrange.organization.mapper.OrgSchoolYearMapper;
import com.lyk.coursearrange.organization.request.OrgTermSaveRequest;
import com.lyk.coursearrange.organization.service.OrgTermService;
import com.lyk.coursearrange.organization.vo.TermVO;
import com.lyk.coursearrange.schedule.entity.SchTask;
import com.lyk.coursearrange.schedule.mapper.SchTaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 学期服务实现。
 * 说明：
 * 1. semesterText 是任务、配置与课表匹配学期的唯一文本口径，必须唯一。
 * 2. 当前学期全局唯一，切换时在事务内先清后设。
 * 3. 当前学期或仍有任务的学期不允许删除；当前学期不允许停用。
 */
@Slf4j
@Service
public class OrgTermServiceImpl extends ServiceImpl<OrgTermMapper, OrgTerm> implements OrgTermService {

    private final OrgSchoolYearMapper schoolYearMapper;
    private final SchTaskMapper schTaskMapper;

    public OrgTermServiceImpl(OrgSchoolYearMapper schoolYearMapper, SchTaskMapper schTaskMapper) {
        this.schoolYearMapper = schoolYearMapper;
        this.schTaskMapper = schTaskMapper;
    }

    @Override
    public List<TermVO> listVOs(Long schoolYearId, Integer status) {
        LambdaQueryWrapper<OrgTerm> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(schoolYearId != null, OrgTerm::getSchoolYearId, schoolYearId);
        wrapper.eq(status != null, OrgTerm::getStatus, status);
        wrapper.orderByDesc(OrgTerm::getIsCurrent)
                .orderByAsc(OrgTerm::getStartDate);
        List<OrgTerm> terms = list(wrapper);
        if (terms.isEmpty()) {
            return List.of();
        }

        Map<Long, String> yearNames = new HashMap<>();
        for (OrgSchoolYear year : schoolYearMapper.selectList(new LambdaQueryWrapper<>())) {
            yearNames.put(year.getId(), year.getYearName());
        }
        Map<Long, Long> taskCounts = countTasksByTerm();

        List<TermVO> result = new ArrayList<>(terms.size());
        for (OrgTerm term : terms) {
            result.add(TermVO.builder()
                    .id(term.getId())
                    .termCode(term.getTermCode())
                    .termName(term.getTermName())
                    .semesterText(term.getSemesterText())
                    .schoolYearId(term.getSchoolYearId())
                    .schoolYearName(yearNames.get(term.getSchoolYearId()))
                    .campusId(term.getCampusId())
                    .startDate(term.getStartDate() == null ? null : term.getStartDate().toLocalDate())
                    .endDate(term.getEndDate() == null ? null : term.getEndDate().toLocalDate())
                    .weekCount(term.getWeekCount())
                    .isCurrent(term.getIsCurrent())
                    .status(term.getStatus())
                    .remark(term.getRemark())
                    .taskCount(taskCounts.getOrDefault(term.getId(), 0L))
                    .currentWeek(resolveCurrentWeek(term))
                    .build());
        }
        return result;
    }

    @Override
    public OrgTerm getCurrentTerm() {
        LambdaQueryWrapper<OrgTerm> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrgTerm::getIsCurrent, 1)
                .orderByDesc(OrgTerm::getUpdatedAt)
                .last("LIMIT 1");
        List<OrgTerm> terms = list(wrapper);
        return terms.isEmpty() ? null : terms.get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgTerm saveTerm(OrgTermSaveRequest request) {
        validateDates(request);
        validateSemesterTextUnique(request.getId(), request.getSemesterText());
        validateTermCodeUnique(request.getId(), request.getTermCode());
        OrgSchoolYear year = schoolYearMapper.selectById(request.getSchoolYearId());
        if (year == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "所属学年不存在");
        }
        OrgTerm entity = request.getId() == null ? new OrgTerm() : getTermOrThrow(request.getId());
        boolean wasCurrent = entity.getIsCurrent() != null && entity.getIsCurrent() == 1;
        int nextStatus = request.getStatus() == null ? 1 : request.getStatus();
        if (wasCurrent && nextStatus != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前学期不能停用，请先把其他学期设为当前");
        }

        BeanUtils.copyProperties(request, entity, "startDate", "endDate");
        entity.setStartDate(request.getStartDate().atStartOfDay());
        // 结束日期取当天最后一秒：LocalTime.MAX 的纳秒会被 MySQL DATETIME(0) 进位到次日零点
        entity.setEndDate(request.getEndDate().atTime(LocalTime.of(23, 59, 59)));
        entity.setStatus(nextStatus);
        entity.setIsCurrent(request.getIsCurrent() == null ? 0 : request.getIsCurrent());
        saveOrUpdate(entity);
        if (entity.getIsCurrent() == 1) {
            clearOtherCurrent(entity.getId());
            syncSchoolYearCurrent(entity);
        }
        log.info("保存学期成功，semesterText={}, id={}, isCurrent={}",
                entity.getSemesterText(), entity.getId(), entity.getIsCurrent());
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTerm(Long id) {
        OrgTerm term = getTermOrThrow(id);
        if (term.getIsCurrent() != null && term.getIsCurrent() == 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前学期不能删除，请先把其他学期设为当前");
        }
        long taskCount = countTasks(id);
        if (taskCount > 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR,
                    "该学期下仍有 " + taskCount + " 条排课任务，不能删除");
        }
        removeById(id);
        log.info("删除学期成功，semesterText={}, id={}", term.getSemesterText(), id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgTerm setCurrent(Long id) {
        OrgTerm term = getTermOrThrow(id);
        if (term.getStatus() != null && term.getStatus() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "停用的学期不能设为当前学期");
        }
        clearOtherCurrent(id);
        term.setIsCurrent(1);
        updateById(term);
        syncSchoolYearCurrent(term);
        log.info("切换当前学期成功，semesterText={}, id={}", term.getSemesterText(), id);
        return term;
    }

    /**
     * 按今日推算当前教学周：未开学或已结束返回 null。
     */
    private Integer resolveCurrentWeek(OrgTerm term) {
        if (term.getStartDate() == null || term.getEndDate() == null) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(term.getStartDate()) || now.isAfter(term.getEndDate())) {
            return null;
        }
        long days = Duration.between(term.getStartDate(), now).toDays();
        int week = (int) (days / 7) + 1;
        int total = term.getWeekCount() == null ? week : term.getWeekCount();
        return Math.min(week, total);
    }

    private long countTasks(Long termId) {
        return schTaskMapper.selectCount(new LambdaQueryWrapper<SchTask>().eq(SchTask::getTermId, termId));
    }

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
     * 当前学期变化时同步学年的当前标记：清其他学年，置本学年为当前。
     * 说明：学年当前以学期为准，避免学年表残留旧值导致列表标识错位。
     *
     * @param term 当前学期
     */
    private void syncSchoolYearCurrent(OrgTerm term) {
        if (term == null || term.getSchoolYearId() == null || term.getSchoolYearId() <= 0) {
            return;
        }
        List<OrgSchoolYear> others = schoolYearMapper.selectList(new LambdaQueryWrapper<OrgSchoolYear>()
                .eq(OrgSchoolYear::getIsCurrent, 1)
                .ne(OrgSchoolYear::getId, term.getSchoolYearId()));
        for (OrgSchoolYear other : others) {
            other.setIsCurrent(0);
            schoolYearMapper.updateById(other);
        }
        OrgSchoolYear year = schoolYearMapper.selectById(term.getSchoolYearId());
        if (year != null && (year.getIsCurrent() == null || year.getIsCurrent() != 1)) {
            year.setIsCurrent(1);
            schoolYearMapper.updateById(year);
        }
    }

    /**
     * 同一时刻只允许一个当前学期。
     */
    private void clearOtherCurrent(Long keepId) {
        LambdaQueryWrapper<OrgTerm> wrapper = new LambdaQueryWrapper<>();
        wrapper.ne(OrgTerm::getId, keepId).eq(OrgTerm::getIsCurrent, 1);
        for (OrgTerm other : list(wrapper)) {
            other.setIsCurrent(0);
            updateById(other);
        }
    }

    private void validateDates(OrgTermSaveRequest request) {
        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "学期起止日期不能为空");
        }
        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "学期结束日期必须晚于开始日期");
        }
    }

    private void validateSemesterTextUnique(Long id, String semesterText) {
        LambdaQueryWrapper<OrgTerm> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrgTerm::getSemesterText, semesterText)
                .ne(id != null, OrgTerm::getId, id);
        if (count(wrapper) > 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "学期文本标识已存在：" + semesterText);
        }
    }

    private void validateTermCodeUnique(Long id, String termCode) {
        LambdaQueryWrapper<OrgTerm> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrgTerm::getTermCode, termCode)
                .ne(id != null, OrgTerm::getId, id);
        if (count(wrapper) > 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "学期编码已存在");
        }
    }

    private OrgTerm getTermOrThrow(Long id) {
        OrgTerm term = getById(id);
        if (term == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学期不存在");
        }
        return term;
    }

    /**
     * 学期文本为空时的兜底：用学年与学期顺序生成，仅供内部实际调用方使用。
     */
    static String fallbackSemesterText(String yearName, String termName) {
        if (yearName == null || termName == null) {
            return null;
        }
        String prefix = yearName.replace("学年", "").trim();
        String suffix = termName.contains("第一学期") ? "1"
                : termName.contains("第二学期") ? "2"
                : termName.contains("暑期") ? "S" : null;
        return suffix == null ? null : prefix + "-" + suffix;
    }

    /**
     * 当前日期所在学期的文本，供任务回退使用。
     */
    LocalDate today() {
        return LocalDate.now();
    }
}
