package com.lyk.coursearrange.schedule.service;

import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.schedule.engine.model.SchedulingAssignment;
import com.lyk.coursearrange.schedule.vo.SchedulingTaskInput;

import java.util.List;

/**
 * 标准课表结果写服务。
 */
public interface ScheduleResultWriteService {

    /**
     * 用本次排课结果替换指定学期的旧结果。
     *
     * @param term           本次排课的学期，用于清理旧结果与兜底学年学期
     * @param semesterText   学期文本，仅用于备注与兜底查询
     * @param runLogId       排课执行日志 id
     * @param schedulingTasks 本次参与排课的任务
     * @param assignments    算法分配结果
     */
    void replaceScheduleResults(OrgTerm term,
                                String semesterText,
                                Long runLogId,
                                List<SchedulingTaskInput> schedulingTasks,
                                List<SchedulingAssignment> assignments);
}

