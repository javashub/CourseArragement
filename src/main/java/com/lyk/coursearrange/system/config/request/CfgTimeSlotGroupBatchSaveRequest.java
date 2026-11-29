package com.lyk.coursearrange.system.config.request;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 时间片时段分组批量保存请求。
 */
@Data
public class CfgTimeSlotGroupBatchSaveRequest {

    @NotEmpty(message = "时段分组不能为空")
    @Valid
    private List<Item> items;

    @Data
    public static class Item {

        private Long id;

        @NotBlank(message = "分组编码不能为空")
        private String groupCode;

        @NotBlank(message = "分组名称不能为空")
        private String groupName;

        private Integer sortNo;

        private String startTimeText;

        private String endTimeText;
    }
}
