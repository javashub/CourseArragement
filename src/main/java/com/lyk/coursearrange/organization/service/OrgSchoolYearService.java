package com.lyk.coursearrange.organization.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lyk.coursearrange.organization.entity.OrgSchoolYear;
import com.lyk.coursearrange.organization.request.OrgSchoolYearSaveRequest;
import com.lyk.coursearrange.organization.vo.SchoolYearSummaryVO;
import com.lyk.coursearrange.organization.vo.SchoolYearVO;

import java.util.List;

/**
 * 学年服务。
 */
public interface OrgSchoolYearService extends IService<OrgSchoolYear> {

    /**
     * 查询学年列表，附带学期数与任务数。
     *
     * @return 按开始日期倒序的学年
     */
    List<SchoolYearVO> listVOs();

    /**
     * 保存学年（新增或更新）。
     *
     * @param request 学年请求
     * @return 保存后的实体
     */
    OrgSchoolYear saveYear(OrgSchoolYearSaveRequest request);

    /**
     * 学年汇总：按该学年全部学期聚合任务、课时、排课完成度与日志次数。
     *
     * @param yearId 学年 id
     * @return 学年汇总，含学期拆解
     */
    SchoolYearSummaryVO summarize(Long yearId);

    /**
     * 删除学年，仍挂有学期时拒绝。
     *
     * @param id 学年 id
     */
    void deleteYear(Long id);
}
