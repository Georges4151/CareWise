package com.eldercare.module.profile.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 体检/就诊记录新增与修改参数。
 */
@Data
public class HealthRecordDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 记录类型 1体检 2就诊 3自测 */
    @NotNull(message = "记录类型不能为空")
    @Min(value = 1, message = "记录类型取值不正确")
    @Max(value = 3, message = "记录类型取值不正确")
    private Integer recordType;

    private LocalDate recordDate;

    @Size(max = 100, message = "机构名称过长")
    private String hospital;

    @Size(max = 500, message = "结果摘要过长")
    private String summary;

    @Size(max = 255, message = "报告地址过长")
    private String reportUrl;
}
