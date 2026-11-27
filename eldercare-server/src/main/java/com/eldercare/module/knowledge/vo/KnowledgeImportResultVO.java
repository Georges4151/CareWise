package com.eldercare.module.knowledge.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 知识库 Excel 导入结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeImportResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 总行数 */
    private int total;

    /** 成功条数 */
    private int success;

    /** 失败条数 */
    private int fail;

    /** 错误行说明，最多前 10 条 */
    private List<String> errors = new ArrayList<>();
}
