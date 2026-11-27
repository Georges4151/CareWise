package com.eldercare.module.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日统计表。
 */
@Data
@TableName("stats_daily")
public class StatsDaily implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 统计日期 */
    private LocalDate statDate;

    /** 问答总量 */
    private Integer qaCount;

    /** AI 回答量 */
    private Integer aiCount;

    /** 人工接待量 */
    private Integer humanCount;

    /** 转人工次数 */
    private Integer transferCount;

    /** 知识命中率 */
    private BigDecimal hitRate;

    /** 平均评分 */
    private BigDecimal avgRating;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
