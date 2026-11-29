package com.lyk.coursearrange.system.config.model;

import com.lyk.coursearrange.system.config.enums.ConfigScopeLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 一次继承解析中的单个作用域目标。
 * 说明：未参与继承的维度保持为 null，查询时用 IS NULL 精确匹配，
 * 保证「只挂了学段」的配置不会被「校区 + 学段」的查询误命中。
 */
@Getter
@RequiredArgsConstructor
public class ConfigScopeTarget {

    private final ConfigScopeLevel level;

    private final Long campusId;

    private final Long collegeId;

    private final Long stageId;

    private final Long termId;
}
