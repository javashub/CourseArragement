package com.lyk.coursearrange.organization.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 学年保存请求。
 */
@Data
public class OrgSchoolYearSaveRequest {

    private Long id;

    @NotBlank(message = "学年编码不能为空")
    private String yearCode;

    @NotBlank(message = "学年名称不能为空")
    private String yearName;

    @NotNull(message = "开始日期不能为空")
    private LocalDate startDate;

    @NotNull(message = "结束日期不能为空")
    private LocalDate endDate;

    private Integer isCurrent;

    private Integer status;

    private String remark;
}
