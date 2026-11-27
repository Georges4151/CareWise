package com.eldercare.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 知识条目表。
 */
@Data
@TableName("qa_knowledge")
public class QaKnowledge implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 分类ID，关联 knowledge_category.id */
    private Long categoryId;

    /** 标准问题 */
    private String question;

    /** 相似问法，换行分隔 */
    private String similarQuestions;

    /** 标准答案 */
    private String answer;

    /** 关键词，逗号分隔 */
    private String keywords;

    /** 关联政策ID，可为空 */
    private Long refPolicyId;

    /** 来源类型 1人工录入 2政策抽取 3问法挖掘 */
    private Integer sourceType;

    /** 状态 0禁用 1启用 */
    private Integer status;

    /** 审核状态 0待审核 1已通过 2已驳回 */
    private Integer auditStatus;

    /** 命中次数 */
    private Integer hitCount;

    /** 向量入库状态 0未入库 1已入库 2失败 */
    private Integer vecStatus;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
