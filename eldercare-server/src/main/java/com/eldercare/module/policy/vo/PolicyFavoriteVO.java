package com.eldercare.module.policy.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 我的收藏政策。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PolicyFavoriteVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long policyId;

    private String title;

    private String summary;

    private LocalDate publishDate;

    private String province;

    /** 收藏时间 */
    private LocalDateTime favoriteTime;
}
