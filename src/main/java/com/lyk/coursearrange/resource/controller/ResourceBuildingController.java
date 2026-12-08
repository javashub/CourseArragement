package com.lyk.coursearrange.resource.controller;

import com.lyk.coursearrange.common.ServerResponse;
import com.lyk.coursearrange.resource.query.ResourceBuildingPageQuery;
import com.lyk.coursearrange.resource.request.ResourceBuildingSaveRequest;
import com.lyk.coursearrange.resource.service.BaseResourceReadService;
import com.lyk.coursearrange.resource.service.BaseResourceWriteService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 教学楼资源控制器：提供选项、分页与维护能力。
 */
@RestController
@RequestMapping("/api/resources/buildings")
public class ResourceBuildingController {

    private final BaseResourceReadService readService;
    private final BaseResourceWriteService writeService;

    public ResourceBuildingController(BaseResourceReadService readService,
                                      BaseResourceWriteService writeService) {
        this.readService = readService;
        this.writeService = writeService;
    }

    @GetMapping("/options")
    public ServerResponse<?> listOptions() {
        return ServerResponse.ofSuccess(readService.listBuildingOptions());
    }

    @GetMapping("/page")
    public ServerResponse<?> page(@Validated @ModelAttribute ResourceBuildingPageQuery query) {
        return ServerResponse.ofSuccess(readService.pageBuildings(query));
    }

    @PostMapping
    public ServerResponse<?> save(@Validated @RequestBody ResourceBuildingSaveRequest request) {
        writeService.saveBuilding(null, request);
        return ServerResponse.ofSuccess("教学楼新增成功");
    }

    @PutMapping("/{id}")
    public ServerResponse<?> update(@PathVariable("id") Long id,
                                    @Validated @RequestBody ResourceBuildingSaveRequest request) {
        writeService.saveBuilding(id, request);
        return ServerResponse.ofSuccess("教学楼更新成功");
    }

    @DeleteMapping("/{id}")
    public ServerResponse<?> delete(@PathVariable("id") Long id) {
        writeService.deleteBuilding(id);
        return ServerResponse.ofSuccess("教学楼删除成功");
    }
}
