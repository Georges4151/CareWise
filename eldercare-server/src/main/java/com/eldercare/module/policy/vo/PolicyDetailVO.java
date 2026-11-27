package com.eldercare.module.policy.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 政策详情：官方原文 + 口语化解读。
 */
@Data
public class PolicyDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;

    private Long categoryId;

    private String categoryName;

    private String province;

    private String city;

    private String publishOrg;

    private LocalDate publishDate;

    private LocalDate effectiveDate;

    private String summary;

    private String content;

    private String interpret;

    private String sourceUrl;

    private Integer viewCount;
}
