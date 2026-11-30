package com.lyk.coursearrange.organization.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import java.time.LocalDate;

/**
 * 学期保存请求。
 */
@Data
public class OrgTermSaveRequest {

    private Long id;

    @NotBlank(message = "学期编码不能为空")
    private String termCode;

    @NotBlank(message = "学期名称不能为空")
    private String termName;

    @NotBlank(message = "学期文本标识不能为空")
    private String semesterText;

    @NotNull(message = "所属学年不能为空")
    private Long schoolYearId;

    private Long campusId;

    @NotNull(message = "开始日期不能为空")
    private LocalDate startDate;

    @NotNull(message = "结束日期不能为空")
    private LocalDate endDate;

    @NotNull(message = "总周数不能为空")
    @Positive(message = "总周数必须大于 0")
    private Integer weekCount;

    private Integer isCurrent;

    private Integer status;

    private String remark;
}
