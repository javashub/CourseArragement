package com.lyk.coursearrange.organization.controller;

import com.lyk.coursearrange.common.ServerResponse;
import com.lyk.coursearrange.organization.entity.OrgTerm;
import com.lyk.coursearrange.organization.request.OrgTermSaveRequest;
import com.lyk.coursearrange.organization.service.OrgTermService;
import com.lyk.coursearrange.organization.vo.TermVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 学期控制器。
 */
@RestController
@RequestMapping("/api/organization/terms")
public class OrgTermController {

    private final OrgTermService termService;

    public OrgTermController(OrgTermService termService) {
        this.termService = termService;
    }

    /**
     * 学期列表，按学年与状态过滤。
     */
    @GetMapping
    public ServerResponse<?> list(@RequestParam(required = false) Long schoolYearId,
                                  @RequestParam(required = false) Integer status) {
        return ServerResponse.ofSuccess(termService.listVOs(schoolYearId, status));
    }

    /**
     * 当前学期，未设置时返回 null。
     */
    @GetMapping("/current")
    public ServerResponse<?> current() {
        OrgTerm term = termService.getCurrentTerm();
        if (term == null) {
            return ServerResponse.ofSuccess(null);
        }
        List<TermVO> all = termService.listVOs(term.getSchoolYearId(), null);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", term.getId());
        payload.put("termName", term.getTermName());
        payload.put("semesterText", term.getSemesterText());
        payload.put("schoolYearId", term.getSchoolYearId());
        all.stream()
                .filter(item -> item.getId().equals(term.getId()))
                .findFirst()
                .ifPresent(item -> payload.put("currentWeek", item.getCurrentWeek()));
        return ServerResponse.ofSuccess(payload);
    }

    @PostMapping
    public ServerResponse<?> create(@Validated @RequestBody OrgTermSaveRequest request) {
        return ServerResponse.ofSuccess(termService.saveTerm(request));
    }

    @PutMapping("/{id}")
    public ServerResponse<?> update(@PathVariable("id") Long id,
                                    @Validated @RequestBody OrgTermSaveRequest request) {
        request.setId(id);
        return ServerResponse.ofSuccess(termService.saveTerm(request));
    }

    @DeleteMapping("/{id}")
    public ServerResponse<?> delete(@PathVariable("id") Long id) {
        termService.deleteTerm(id);
        return ServerResponse.ofSuccess(null);
    }

    /**
     * 设为当前学期。
     */
    @PostMapping("/{id}/current")
    public ServerResponse<?> setCurrent(@PathVariable("id") Long id) {
        return ServerResponse.ofSuccess(termService.setCurrent(id));
    }
}
