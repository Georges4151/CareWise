package com.eldercare.module.system.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 热门问题。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HotQuestionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String question;

    /** 命中/提问次数 */
    private Long hitCount;
}
