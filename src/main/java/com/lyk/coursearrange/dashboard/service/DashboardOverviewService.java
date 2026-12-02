package com.lyk.coursearrange.dashboard.service;

import com.lyk.coursearrange.dashboard.vo.DashboardOverviewVO;

/**
 * 工作台总览服务。
 */
public interface DashboardOverviewService {

    /**
     * 查询工作台总览数据，只读。
     *
     * @param classNo  可选班级编号，用于覆盖今日课表默认班级
     * @param termId   可选学期主键，传入时优先使用
     * @param semester 可选学期文本，兼容旧调用
     * @return 总览视图
     */
    DashboardOverviewVO getOverview(String classNo, Long termId, String semester);
}
