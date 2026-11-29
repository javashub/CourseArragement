package com.lyk.coursearrange.system.config.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lyk.coursearrange.common.enums.ResultCode;
import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.schedule.entity.SchTask;
import com.lyk.coursearrange.schedule.service.SchTaskService;
import com.lyk.coursearrange.system.config.entity.CfgFeatureToggle;
import com.lyk.coursearrange.system.config.entity.CfgScheduleRule;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlot;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlotGroup;
import com.lyk.coursearrange.system.config.request.CfgFeatureToggleBatchSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgScheduleRuleSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgTimeSlotBatchSaveRequest;
import com.lyk.coursearrange.system.config.request.CfgTimeSlotGroupBatchSaveRequest;
import com.lyk.coursearrange.system.config.service.CfgFeatureToggleService;
import com.lyk.coursearrange.system.config.service.CfgScheduleRuleService;
import com.lyk.coursearrange.system.config.service.CfgTimeSlotGroupService;
import com.lyk.coursearrange.system.config.service.CfgTimeSlotService;
import com.lyk.coursearrange.system.config.service.ConfigWriteService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 配置写服务实现。
 * 步骤说明：
 * 1. 排课规则、功能开关、时间片、时段分组都属于配置中心写操作，统一在这里收口。
 * 2. 开关按「编码 + 作用域」upsert，避免历史重复行再次产生。
 * 3. 时间片批量保存需要事务，保证同一次提交的数据一致性。
 */
@Slf4j
@Service
public class ConfigWriteServiceImpl implements ConfigWriteService {

    private final CfgScheduleRuleService scheduleRuleService;
    private final CfgFeatureToggleService featureToggleService;
    private final CfgTimeSlotService timeSlotService;
    private final CfgTimeSlotGroupService timeSlotGroupService;
    private final SchTaskService schTaskService;

    public ConfigWriteServiceImpl(CfgScheduleRuleService scheduleRuleService,
                                  CfgFeatureToggleService featureToggleService,
                                  CfgTimeSlotService timeSlotService,
                                  CfgTimeSlotGroupService timeSlotGroupService,
                                  SchTaskService schTaskService) {
        this.scheduleRuleService = scheduleRuleService;
        this.featureToggleService = featureToggleService;
        this.timeSlotService = timeSlotService;
        this.timeSlotGroupService = timeSlotGroupService;
        this.schTaskService = schTaskService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CfgScheduleRule saveScheduleRule(CfgScheduleRuleSaveRequest request) {
        validateScheduleRuleStructure(request);
        validateScheduleRuleCodeUnique(request.getId(), request.getRuleCode());
        CfgScheduleRule entity = request.getId() == null ? new CfgScheduleRule() : getScheduleRuleOrThrow(request.getId());
        BeanUtils.copyProperties(request, entity);
        scheduleRuleService.saveOrUpdate(entity);
        if (safeInt(request.getIsDefault()) == 1) {
            clearDefaultInSameScope(entity);
        }
        log.info("保存排课规则成功，ruleCode={}, id={}, isDefault={}",
                entity.getRuleCode(), entity.getId(), entity.getIsDefault());
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<CfgFeatureToggle> saveFeatureToggles(CfgFeatureToggleBatchSaveRequest request) {
        List<CfgFeatureToggle> result = new ArrayList<>();
        for (CfgFeatureToggleBatchSaveRequest.Item item : request.getItems()) {
            // 按「编码 + 作用域」定位既有行：命中则更新，未命中才插入，忽略前端传入的 id。
            CfgFeatureToggle entity = findToggle(item.getToggleCode(), item.getCampusId(), item.getCollegeId(),
                    item.getStageId(), item.getTermId());
            if (entity == null) {
                entity = new CfgFeatureToggle();
            }
            BeanUtils.copyProperties(item, entity, "id");
            entity.setCampusId(item.getCampusId());
            entity.setCollegeId(item.getCollegeId());
            entity.setStageId(item.getStageId());
            entity.setTermId(item.getTermId());
            featureToggleService.saveOrUpdate(entity);
            result.add(entity);
        }
        log.info("批量保存功能开关成功，count={}", result.size());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<CfgTimeSlot> saveTimeSlots(CfgTimeSlotBatchSaveRequest request) {
        CfgScheduleRule scheduleRule = scheduleRuleService.getById(request.getScheduleRuleId());
        if (scheduleRule == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "排课规则不存在");
        }
        validateTimeSlotItems(scheduleRule, request);
        validateTimeSlotGroups(request);
        LambdaQueryWrapper<CfgTimeSlot> existingWrapper = new LambdaQueryWrapper<>();
        existingWrapper.eq(CfgTimeSlot::getScheduleRuleId, request.getScheduleRuleId())
                .eq(CfgTimeSlot::getDeleted, 0);
        List<CfgTimeSlot> existingSlots = timeSlotService.list(existingWrapper);
        Map<String, CfgTimeSlot> existingSlotMap = existingSlots.stream()
                .collect(Collectors.toMap(
                        item -> buildSlotKey(item.getWeekdayNo(), item.getPeriodNo()),
                        item -> item,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));
        Set<Long> keepIds = request.getItems().stream()
                .map(CfgTimeSlotBatchSaveRequest.Item::getId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        for (CfgTimeSlotBatchSaveRequest.Item item : request.getItems()) {
            if (item.getId() != null) {
                continue;
            }
            CfgTimeSlot existingSlot = existingSlotMap.get(buildSlotKey(item.getWeekdayNo(), item.getPeriodNo()));
            if (existingSlot != null) {
                item.setId(existingSlot.getId());
                keepIds.add(existingSlot.getId());
            }
        }
        List<CfgTimeSlot> deleteSlots = existingSlots.stream()
                .filter(item -> !keepIds.contains(item.getId()))
                .toList();
        if (!deleteSlots.isEmpty()) {
            List<Long> deleteIds = deleteSlots.stream()
                    .map(CfgTimeSlot::getId)
                    .toList();
            timeSlotService.removePhysicallyByIds(deleteIds);
            log.info("移除旧时间片成功，scheduleRuleId={}, deleteCount={}", request.getScheduleRuleId(), deleteIds.size());
        }
        List<CfgTimeSlot> result = new ArrayList<>();
        for (CfgTimeSlotBatchSaveRequest.Item item : request.getItems()) {
            CfgTimeSlot entity = item.getId() == null ? new CfgTimeSlot() : getTimeSlotOrThrow(item.getId());
            BeanUtils.copyProperties(item, entity);
            entity.setScheduleRuleId(request.getScheduleRuleId());
            entity.setSortNo(item.getSortNo() == null ? item.getPeriodNo() : item.getSortNo());
            timeSlotService.saveOrUpdate(entity);
            result.add(entity);
        }
        log.info("批量保存时间片成功，scheduleRuleId={}, count={}", request.getScheduleRuleId(), result.size());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteScheduleRule(Long id) {
        CfgScheduleRule rule = getScheduleRuleOrThrow(id);
        if (safeInt(rule.getIsDefault()) == 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "默认规则不能直接删除，请先把其他规则设为默认");
        }
        if (countScopedTasks(rule) > 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该作用域下仍存在排课任务，不能删除规则档案");
        }
        LambdaQueryWrapper<CfgTimeSlot> slotWrapper = new LambdaQueryWrapper<>();
        slotWrapper.eq(CfgTimeSlot::getScheduleRuleId, id);
        List<CfgTimeSlot> slots = timeSlotService.list(slotWrapper);
        if (!slots.isEmpty()) {
            timeSlotService.removePhysicallyByIds(slots.stream().map(CfgTimeSlot::getId).toList());
        }
        LambdaQueryWrapper<CfgTimeSlotGroup> groupWrapper = new LambdaQueryWrapper<>();
        groupWrapper.eq(CfgTimeSlotGroup::getScheduleRuleId, id);
        timeSlotGroupService.remove(groupWrapper);
        scheduleRuleService.removeById(id);
        log.info("删除规则档案成功，ruleCode={}, id={}, slotCount={}", rule.getRuleCode(), id, slots.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<CfgTimeSlotGroup> saveTimeSlotGroups(Long scheduleRuleId, CfgTimeSlotGroupBatchSaveRequest request) {
        CfgScheduleRule scheduleRule = getScheduleRuleOrThrow(scheduleRuleId);
        Set<String> codes = new HashSet<>();
        for (CfgTimeSlotGroupBatchSaveRequest.Item item : request.getItems()) {
            if (!codes.add(item.getGroupCode())) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "同一规则下的分组编码不能重复");
            }
        }
        List<CfgTimeSlotGroup> existing = timeSlotGroupService.listByRuleId(scheduleRuleId);
        Map<String, CfgTimeSlotGroup> existingByCode = existing.stream()
                .collect(Collectors.toMap(CfgTimeSlotGroup::getGroupCode, item -> item, (left, right) -> left));
        Set<Long> keepIds = new LinkedHashSet<>();
        int index = 1;
        for (CfgTimeSlotGroupBatchSaveRequest.Item item : request.getItems()) {
            CfgTimeSlotGroup entity = existingByCode.get(item.getGroupCode());
            if (entity == null) {
                entity = new CfgTimeSlotGroup();
            }
            entity.setScheduleRuleId(scheduleRuleId);
            entity.setGroupCode(item.getGroupCode());
            entity.setGroupName(item.getGroupName());
            entity.setSortNo(item.getSortNo() == null ? index : item.getSortNo());
            entity.setStartTimeText(item.getStartTimeText());
            entity.setEndTimeText(item.getEndTimeText());
            timeSlotGroupService.saveOrUpdate(entity);
            keepIds.add(entity.getId());
            index++;
        }
        List<Long> removeIds = existing.stream()
                .map(CfgTimeSlotGroup::getId)
                .filter(groupId -> !keepIds.contains(groupId))
                .toList();
        if (!removeIds.isEmpty()) {
            timeSlotGroupService.removeByIds(removeIds);
        }
        log.info("保存时段分组成功，ruleCode={}, groupCount={}", scheduleRule.getRuleCode(), keepIds.size());
        return timeSlotGroupService.listByRuleId(scheduleRuleId);
    }

    private String buildSlotKey(Integer weekdayNo, Integer periodNo) {
        return weekdayNo + "-" + periodNo;
    }

    /**
     * 校验时间片引用的分组必须已存在于该规则的分组表。
     * 历史规则首次保存时分组表为空，此时按本次提交的来源自动补建，避免升级后无法保存。
     */
    private void validateTimeSlotGroups(CfgTimeSlotBatchSaveRequest request) {
        List<CfgTimeSlotGroup> groups = timeSlotGroupService.listByRuleId(request.getScheduleRuleId());
        if (groups.isEmpty()) {
            bootstrapTimeSlotGroups(request);
            return;
        }
        Set<String> codes = groups.stream()
                .map(CfgTimeSlotGroup::getGroupCode)
                .collect(Collectors.toSet());
        for (CfgTimeSlotBatchSaveRequest.Item item : request.getItems()) {
            if (!codes.contains(item.getTimeGroup())) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR,
                        "时间片引用了未定义的时段分组：" + item.getTimeGroup());
            }
        }
    }

    /**
     * 按提交的时间片自动补建缺失的分组，名称沿用「上午 / 下午 / 晚间」约定。
     */
    private void bootstrapTimeSlotGroups(CfgTimeSlotBatchSaveRequest request) {
        Map<String, Integer> orderedCodes = new LinkedHashMap<>();
        for (CfgTimeSlotBatchSaveRequest.Item item : request.getItems()) {
            orderedCodes.putIfAbsent(item.getTimeGroup(), orderedCodes.size() + 1);
        }
        for (Map.Entry<String, Integer> entry : orderedCodes.entrySet()) {
            CfgTimeSlotGroup group = new CfgTimeSlotGroup();
            group.setScheduleRuleId(request.getScheduleRuleId());
            group.setGroupCode(entry.getKey());
            group.setGroupName(defaultGroupName(entry.getKey()));
            group.setSortNo(entry.getValue());
            timeSlotGroupService.save(group);
        }
        log.info("按时间片补建时段分组成功，scheduleRuleId={}, groupCount={}",
                request.getScheduleRuleId(), orderedCodes.size());
    }

    private String defaultGroupName(String groupCode) {
        return switch (groupCode) {
            case "MORNING" -> "上午";
            case "AFTERNOON" -> "下午";
            case "NIGHT", "EVENING" -> "晚间";
            default -> groupCode;
        };
    }

    /**
     * 统计某个规则作用域下仍存在的排课任务，用于删除前的引用校验。
     * 作用域按规则上挂的维度做精确匹配，全局规则会匹配全部任务（因此不允许直接删除）。
     */
    private long countScopedTasks(CfgScheduleRule rule) {
        LambdaQueryWrapper<SchTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.isNull(rule.getCampusId() == null, SchTask::getCampusId)
                .eq(rule.getCampusId() != null, SchTask::getCampusId, rule.getCampusId())
                .isNull(rule.getCollegeId() == null, SchTask::getCollegeId)
                .eq(rule.getCollegeId() != null, SchTask::getCollegeId, rule.getCollegeId())
                .isNull(rule.getStageId() == null, SchTask::getStageId)
                .eq(rule.getStageId() != null, SchTask::getStageId, rule.getStageId())
                .isNull(rule.getTermId() == null, SchTask::getTermId)
                .eq(rule.getTermId() != null, SchTask::getTermId, rule.getTermId());
        return schTaskService.count(wrapper);
    }

    /**
     * 同一作用域只允许一条默认规则：把其他默认行改回非默认。
     */
    private void clearDefaultInSameScope(CfgScheduleRule rule) {
        LambdaQueryWrapper<CfgScheduleRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.ne(CfgScheduleRule::getId, rule.getId())
                .eq(CfgScheduleRule::getIsDefault, 1);
        wrapper.isNull(rule.getCampusId() == null, CfgScheduleRule::getCampusId)
                .eq(rule.getCampusId() != null, CfgScheduleRule::getCampusId, rule.getCampusId())
                .isNull(rule.getCollegeId() == null, CfgScheduleRule::getCollegeId)
                .eq(rule.getCollegeId() != null, CfgScheduleRule::getCollegeId, rule.getCollegeId())
                .isNull(rule.getStageId() == null, CfgScheduleRule::getStageId)
                .eq(rule.getStageId() != null, CfgScheduleRule::getStageId, rule.getStageId())
                .isNull(rule.getTermId() == null, CfgScheduleRule::getTermId)
                .eq(rule.getTermId() != null, CfgScheduleRule::getTermId, rule.getTermId());
        List<CfgScheduleRule> others = scheduleRuleService.list(wrapper);
        for (CfgScheduleRule other : others) {
            other.setIsDefault(0);
            scheduleRuleService.updateById(other);
        }
    }

    private CfgFeatureToggle findToggle(String toggleCode, Long campusId, Long collegeId, Long stageId, Long termId) {
        LambdaQueryWrapper<CfgFeatureToggle> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CfgFeatureToggle::getToggleCode, toggleCode);
        wrapper.isNull(campusId == null, CfgFeatureToggle::getCampusId)
                .eq(campusId != null, CfgFeatureToggle::getCampusId, campusId)
                .isNull(collegeId == null, CfgFeatureToggle::getCollegeId)
                .eq(collegeId != null, CfgFeatureToggle::getCollegeId, collegeId)
                .isNull(stageId == null, CfgFeatureToggle::getStageId)
                .eq(stageId != null, CfgFeatureToggle::getStageId, stageId)
                .isNull(termId == null, CfgFeatureToggle::getTermId)
                .eq(termId != null, CfgFeatureToggle::getTermId, termId);
        List<CfgFeatureToggle> list = featureToggleService.list(wrapper);
        return list.isEmpty() ? null : list.get(0);
    }

    private void validateScheduleRuleStructure(CfgScheduleRuleSaveRequest request) {
        int segmentSum = safeInt(request.getMorningPeriods()) + safeInt(request.getAfternoonPeriods()) + safeInt(request.getNightPeriods());
        if (segmentSum != safeInt(request.getDayPeriods())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "上午、下午、晚间节次数之和必须等于每天总节数");
        }
        if (safeInt(request.getAllowWeekend()) == 0 && safeInt(request.getWeekDays()) > 5) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "未开启周末排课时，每周上课天数不能超过 5 天");
        }
        if (safeInt(request.getDefaultContinuousLimit()) > safeInt(request.getDayPeriods())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "默认连堂上限不能大于每天总节数");
        }
    }

    private void validateTimeSlotItems(CfgScheduleRule scheduleRule, CfgTimeSlotBatchSaveRequest request) {
        Set<String> slotKeys = new HashSet<>();
        for (CfgTimeSlotBatchSaveRequest.Item item : request.getItems()) {
            if (item.getWeekdayNo() < 1 || item.getWeekdayNo() > 7) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "时间片星期范围必须在 1 到 7 之间");
            }
            if (item.getWeekdayNo() > safeInt(scheduleRule.getWeekDays())) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "时间片星期超出了当前排课规则的每周上课天数");
            }
            if (safeInt(scheduleRule.getAllowWeekend()) == 0 && item.getWeekdayNo() > 5) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前排课规则未开启周末排课，不能保存周末时间片");
            }
            if (item.getPeriodNo() < 1 || item.getPeriodNo() > safeInt(scheduleRule.getDayPeriods())) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "时间片节次超出了当前排课规则的每天总节数");
            }
            if (item.getIsTeaching() != null && item.getIsTeaching() == 1
                    && item.getIsFixedBreak() != null && item.getIsFixedBreak() == 1) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "固定休息时间片不能同时标记为可上课");
            }
            String slotKey = item.getWeekdayNo() + "-" + item.getPeriodNo();
            if (!slotKeys.add(slotKey)) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "同一星期和节次不能重复保存时间片");
            }
        }
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    private void validateScheduleRuleCodeUnique(Long id, String ruleCode) {
        LambdaQueryWrapper<CfgScheduleRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CfgScheduleRule::getRuleCode, ruleCode)
                .eq(CfgScheduleRule::getDeleted, 0)
                .ne(id != null, CfgScheduleRule::getId, id);
        if (scheduleRuleService.count(wrapper) > 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "排课规则编码已存在");
        }
    }

    private CfgScheduleRule getScheduleRuleOrThrow(Long id) {
        CfgScheduleRule entity = scheduleRuleService.getById(id);
        if (entity == null || entity.getDeleted() != null && entity.getDeleted() == 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "排课规则不存在");
        }
        return entity;
    }

    private CfgTimeSlot getTimeSlotOrThrow(Long id) {
        CfgTimeSlot entity = timeSlotService.getById(id);
        if (entity == null || entity.getDeleted() != null && entity.getDeleted() == 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "时间片不存在");
        }
        return entity;
    }
}
