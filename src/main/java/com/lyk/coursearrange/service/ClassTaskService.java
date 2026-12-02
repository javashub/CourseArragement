package com.lyk.coursearrange.service;

import com.lyk.coursearrange.common.ServerResponse;
import com.lyk.coursearrange.schedule.vo.ScheduleExecutionDetailVO;
import com.lyk.coursearrange.schedule.vo.ScheduleRunLogVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author lequal
 * @since 2020-04-06
 */
public interface ClassTaskService {

    /**
     * 执行排课。
     *
     * @param termId   学期主键，优先使用；为空时按学期文本解析
     * @param semester 学期文本，兼容旧调用
     * @return 执行结果
     */
    ServerResponse classScheduling(@Param("termId") Long termId, @Param("semester") String semester);

    long countScheduleTasks();

    /**
     * 查询最近的排课执行记录。
     *
     * @param termId   学期主键，为空时按学期文本或当前学期解析
     * @param semester 学期文本，兼容旧调用
     * @param limit    返回条数
     * @return 执行记录
     */
    List<ScheduleRunLogVO> listRecentExecuteLogs(Long termId, String semester, Integer limit);

    ScheduleExecutionDetailVO getExecutionDetail(Long runLogId);

}
