package com.lyk.coursearrange.system.config.vo;

import com.lyk.coursearrange.system.config.entity.CfgScheduleRule;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 规则档案卡片视图对象。
 * 说明：scopeType 表示档案所属作用域层级，前端据此拼装「校区 / 学院 / 学段」展示名。
 */
@Data
@Builder
public class ScheduleRuleProfileVO {

    private Long id;

    private String ruleCode;

    private String ruleName;

    private Long campusId;

    private Long collegeId;

    private Long stageId;

    private Long termId;

    /**
     * 作用域层级：GLOBAL / CAMPUS / COLLEGE / STAGE / TERM。
     */
    private String scopeType;

    private Integer weekDays;

    private Integer dayPeriods;

    private Integer morningPeriods;

    private Integer afternoonPeriods;

    private Integer nightPeriods;

    private Integer allowWeekend;

    private Integer defaultContinuousLimit;

    private Integer status;

    private Integer isDefault;

    private Long slotCount;

    private LocalDateTime updatedAt;

    private String remark;

    /**
     * 由实体与时间片数量组装档案卡数据。
     *
     * @param rule      规则实体
     * @param slotCount 该规则的时间片数量
     * @return 档案卡视图
     */
    public static ScheduleRuleProfileVO from(CfgScheduleRule rule, long slotCount) {
        return ScheduleRuleProfileVO.builder()
                .id(rule.getId())
                .ruleCode(rule.getRuleCode())
                .ruleName(rule.getRuleName())
                .campusId(rule.getCampusId())
                .collegeId(rule.getCollegeId())
                .stageId(rule.getStageId())
                .termId(rule.getTermId())
                .scopeType(resolveScopeType(rule))
                .weekDays(rule.getWeekDays())
                .dayPeriods(rule.getDayPeriods())
                .morningPeriods(rule.getMorningPeriods())
                .afternoonPeriods(rule.getAfternoonPeriods())
                .nightPeriods(rule.getNightPeriods())
                .allowWeekend(rule.getAllowWeekend())
                .defaultContinuousLimit(rule.getDefaultContinuousLimit())
                .status(rule.getStatus())
                .isDefault(rule.getIsDefault())
                .slotCount(slotCount)
                .updatedAt(rule.getUpdatedAt())
                .remark(rule.getRemark())
                .build();
    }

    private static String resolveScopeType(CfgScheduleRule rule) {
        if (rule.getTermId() != null) {
            return "TERM";
        }
        if (rule.getStageId() != null) {
            return "STAGE";
        }
        if (rule.getCollegeId() != null) {
            return "COLLEGE";
        }
        if (rule.getCampusId() != null) {
            return "CAMPUS";
        }
        return "GLOBAL";
    }
}
