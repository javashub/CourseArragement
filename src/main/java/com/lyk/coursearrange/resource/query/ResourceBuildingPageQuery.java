package com.lyk.coursearrange.resource.query;

import com.lyk.coursearrange.common.model.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教学楼分页查询对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ResourceBuildingPageQuery extends PageQuery {

    /**
     * 编码或名称关键字。
     */
    private String keyword;

    /**
     * 所属校区 ID。
     */
    private Long campusId;

    /**
     * 状态：1 启用、0 停用。
     */
    private Integer status;
}
