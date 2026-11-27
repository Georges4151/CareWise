package com.eldercare.module.policy.vo;

import com.eldercare.module.policy.entity.PolicyInfo;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 政策摘要，用于列表、收藏列表与后台列表。
 */
@Data
public class PolicySummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;

    private Long categoryId;

    private String province;

    private String city;

    private String publishOrg;

    private LocalDate publishDate;

    private String summary;

    /** 来源类型 1人工录入 2爬虫抓取 */
    private Integer sourceType;

    /** 状态 0草稿 1待审核 2已发布 3已下架 */
    private Integer status;

    private Integer viewCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /**
     * 由政策实体转换摘要视图。
     */
    public static PolicySummaryVO from(PolicyInfo policy) {
        PolicySummaryVO vo = new PolicySummaryVO();
        vo.setId(policy.getId());
        vo.setTitle(policy.getTitle());
        vo.setCategoryId(policy.getCategoryId());
        vo.setProvince(policy.getProvince());
        vo.setCity(policy.getCity());
        vo.setPublishOrg(policy.getPublishOrg());
        vo.setPublishDate(policy.getPublishDate());
        vo.setSummary(policy.getSummary());
        vo.setSourceType(policy.getSourceType());
        vo.setStatus(policy.getStatus());
        vo.setViewCount(policy.getViewCount());
        vo.setCreateTime(policy.getCreateTime());
        vo.setUpdateTime(policy.getUpdateTime());
        return vo;
    }
}
