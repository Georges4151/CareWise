package com.eldercare.module.system.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 问答量趋势数据点。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatsTrendVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 统计日期或周期起始日期 */
    private String date;

    private Long qaCount;

    private Long aiCount;

    private Long humanCount;

    private Long transferCount;

    /** 命中率（百分比） */
    private BigDecimal hitRate;

    /** 平均评分 */
    private BigDecimal avgRating;
}
