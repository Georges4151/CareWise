package com.eldercare.module.chat.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 热门问题项。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotQuestionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 知识条目ID，来自 Redis 热门榜时可能为空 */
    private Long id;

    private String question;
}
