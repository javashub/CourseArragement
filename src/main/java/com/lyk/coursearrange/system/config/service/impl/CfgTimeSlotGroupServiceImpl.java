package com.lyk.coursearrange.system.config.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlotGroup;
import com.lyk.coursearrange.system.config.mapper.CfgTimeSlotGroupMapper;
import com.lyk.coursearrange.system.config.service.CfgTimeSlotGroupService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 时间片时段分组服务实现。
 */
@Service
public class CfgTimeSlotGroupServiceImpl extends ServiceImpl<CfgTimeSlotGroupMapper, CfgTimeSlotGroup>
        implements CfgTimeSlotGroupService {

    @Override
    public List<CfgTimeSlotGroup> listByRuleId(Long scheduleRuleId) {
        if (scheduleRuleId == null) {
            return List.of();
        }
        LambdaQueryWrapper<CfgTimeSlotGroup> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CfgTimeSlotGroup::getScheduleRuleId, scheduleRuleId)
                .eq(CfgTimeSlotGroup::getDeleted, 0)
                .orderByAsc(CfgTimeSlotGroup::getSortNo)
                .orderByAsc(CfgTimeSlotGroup::getId);
        return list(wrapper);
    }
}
