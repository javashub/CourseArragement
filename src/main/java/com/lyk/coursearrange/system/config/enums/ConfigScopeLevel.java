package com.lyk.coursearrange.system.config.enums;

/**
 * 配置作用域层级。
 * 顺序即继承顺序：由粗到细，后一层覆盖前一层。
 */
public enum ConfigScopeLevel {

    /** 全局默认层。 */
    GLOBAL,

    /** 校区层。 */
    CAMPUS,

    /** 学院层。 */
    COLLEGE,

    /** 学段层。 */
    STAGE,

    /** 学期层。 */
    TERM
}
