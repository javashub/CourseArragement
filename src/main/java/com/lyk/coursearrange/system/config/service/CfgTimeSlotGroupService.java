package com.lyk.coursearrange.system.config.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lyk.coursearrange.system.config.entity.CfgTimeSlotGroup;

import java.util.List;

/**
 * 时间片时段分组服务。
 */
public interface CfgTimeSlotGroupService extends IService<CfgTimeSlotGroup> {

    /**
     * 查询指定规则下的分组，按 sortNo 升序。
     *
     * @param scheduleRuleId 排课规则 id
     * @return 分组列表，规则未维护分组时返回空列表
     */
    List<CfgTimeSlotGroup> listByRuleId(Long scheduleRuleId);
}
