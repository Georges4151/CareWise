package com.eldercare.module.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 用药记录新增与修改参数。
 */
@Data
public class MedicationDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "药品名称不能为空")
    @Size(max = 100, message = "药品名称过长")
    private String drugName;

    @Size(max = 50, message = "用量过长")
    private String dosage;

    @Size(max = 50, message = "频次过长")
    private String frequency;

    private LocalDate startDate;

    private LocalDate endDate;

    @Size(max = 255, message = "备注过长")
    private String remark;
}
