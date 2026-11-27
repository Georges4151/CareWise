package com.eldercare.module.knowledge.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 知识条目审核请求。
 */
@Data
public class KnowledgeAuditDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否通过，true 通过，false 驳回 */
    private Boolean pass;

    /** 审核意见（驳回原因），仅记录日志 */
    private String reason;
}
