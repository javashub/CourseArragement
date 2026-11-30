package com.lyk.coursearrange.organization.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.request.OrgTermSaveRequest;
import com.lyk.coursearrange.organization.vo.TermVO;

import java.util.List;

/**
 * 学期服务。
 */
public interface OrgTermService extends IService<OrgTerm> {

    /**
     * 查询学期列表。
     *
     * @param schoolYearId 学年过滤，可为空
     * @param status       状态过滤，可为空
     * @return 当前学期优先、再按开始日期倒序
     */
    List<TermVO> listVOs(Long schoolYearId, Integer status);

    /**
     * 查询当前学期。
     *
     * @return 当前学期，未设置时为 null
     */
    OrgTerm getCurrentTerm();

    /**
     * 保存学期（新增或更新）。
     *
     * @param request 学期请求
     * @return 保存后的实体
     */
    OrgTerm saveTerm(OrgTermSaveRequest request);

    /**
     * 删除学期，当前学期或仍有任务时拒绝。
     *
     * @param id 学期 id
     */
    void deleteTerm(Long id);

    /**
     * 设为当前学期，同时清除其他学期的当前标记。
     *
     * @param id 学期 id
     * @return 设置后的学期
     */
    OrgTerm setCurrent(Long id);
}
