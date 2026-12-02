package com.lyk.coursearrange.schedule.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lyk.coursearrange.common.enums.ResultCode;
import com.lyk.coursearrange.common.exception.BusinessException;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.service.OrgTermService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 学年学期解析器。
 * 说明：
 * 1. 全系统统一用学期主键定位学期，学期文本只在接口边界上作为兼容写法。
 * 2. 解析顺序：termId → semesterText → 当前学期；显式传入却查不到时直接报错，避免静默查空。
 */
@Slf4j
@Component
public class AcademicPeriodResolver {

    private final OrgTermService orgTermService;

    public AcademicPeriodResolver(OrgTermService orgTermService) {
        this.orgTermService = orgTermService;
    }

    /**
     * 解析显式传入的学期。
     *
     * @param termId       学期主键，可为空
     * @param semesterText 学期文本（如 2025-2026-1），可为空
     * @return 学期；两者都未传时返回 null
     */
    public OrgTerm resolve(Long termId, String semesterText) {
        if (termId != null && termId > 0) {
            OrgTerm term = orgTermService.getById(termId);
            if (term == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "学期不存在：termId=" + termId);
            }
            return term;
        }
        if (StringUtils.isNotBlank(semesterText)) {
            OrgTerm term = orgTermService.getOne(new LambdaQueryWrapper<OrgTerm>()
                    .eq(OrgTerm::getSemesterText, semesterText.trim())
                    .last("LIMIT 1"), false);
            if (term == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "学期不存在：" + semesterText.trim());
            }
            return term;
        }
        return null;
    }

    /**
     * 解析查询用学期：显式优先，未传时取当前学期。
     *
     * @param termId       学期主键，可为空
     * @param semesterText 学期文本，可为空
     * @return 学期；既未传又没有当前学期时返回 null
     */
    public OrgTerm resolveForQuery(Long termId, String semesterText) {
        OrgTerm term = resolve(termId, semesterText);
        if (term != null) {
            return term;
        }
        OrgTerm current = orgTermService.getCurrentTerm();
        if (current != null) {
            log.debug("查询未指定学期，使用当前学期 {}", current.getSemesterText());
        }
        return current;
    }

    /**
     * 必须解析出学期，否则抛出业务异常。
     *
     * @param termId       学期主键，可为空
     * @param semesterText 学期文本，可为空
     * @param scene        业务场景描述，用于错误提示
     * @return 学期
     */
    public OrgTerm require(Long termId, String semesterText, String scene) {
        OrgTerm term = resolveForQuery(termId, semesterText);
        if (term == null) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR,
                    scene + "缺少可用学期，请先在「学年学期」中设置当前学期");
        }
        return term;
    }

    /**
     * 当前学期，未设置时返回 null。
     *
     * @return 当前学期
     */
    public OrgTerm current() {
        return orgTermService.getCurrentTerm();
    }
}
