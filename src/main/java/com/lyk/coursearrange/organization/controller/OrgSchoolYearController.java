package com.lyk.coursearrange.organization.controller;

import com.lyk.coursearrange.common.ServerResponse;
import com.lyk.coursearrange.organization.request.OrgSchoolYearSaveRequest;
import com.lyk.coursearrange.organization.service.OrgSchoolYearService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学年控制器。
 */
@RestController
@RequestMapping("/api/organization/school-years")
public class OrgSchoolYearController {

    private final OrgSchoolYearService schoolYearService;

    public OrgSchoolYearController(OrgSchoolYearService schoolYearService) {
        this.schoolYearService = schoolYearService;
    }

    /**
     * 学年列表，附带学期数与任务数。
     */
    @GetMapping
    public ServerResponse<?> list() {
        return ServerResponse.ofSuccess(schoolYearService.listVOs());
    }

    /**
     * 学年汇总：按该学年全部学期聚合，排课率以任务数为分母。
     */
    @GetMapping("/{id}/summary")
    public ServerResponse<?> summary(@PathVariable("id") Long id) {
        return ServerResponse.ofSuccess(schoolYearService.summarize(id));
    }

    @PostMapping
    public ServerResponse<?> create(@Validated @RequestBody OrgSchoolYearSaveRequest request) {
        return ServerResponse.ofSuccess(schoolYearService.saveYear(request));
    }

    @PutMapping("/{id}")
    public ServerResponse<?> update(@PathVariable("id") Long id,
                                    @Validated @RequestBody OrgSchoolYearSaveRequest request) {
        request.setId(id);
        return ServerResponse.ofSuccess(schoolYearService.saveYear(request));
    }

    @DeleteMapping("/{id}")
    public ServerResponse<?> delete(@PathVariable("id") Long id) {
        schoolYearService.deleteYear(id);
        return ServerResponse.ofSuccess(null);
    }
}
