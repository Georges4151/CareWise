package com.eldercare.module.system.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 热点政策。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HotPolicyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;

    private Integer viewCount;
}
