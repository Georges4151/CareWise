package com.eldercare.module.policy.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 我的政策浏览记录。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PolicyHistoryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long policyId;

    private String title;

    private String summary;

    private LocalDate publishDate;

    /** 最近浏览时间 */
    private LocalDateTime readTime;
}
