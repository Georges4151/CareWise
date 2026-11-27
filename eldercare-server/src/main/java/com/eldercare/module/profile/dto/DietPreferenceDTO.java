package com.eldercare.module.profile.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 饮食偏好保存参数，四类标签整体替换。
 */
@Data
public class DietPreferenceDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 过敏 */
    @Size(max = 50, message = "过敏标签过多")
    private List<String> allergies;

    /** 忌口 */
    @Size(max = 50, message = "忌口标签过多")
    private List<String> taboos;

    /** 口味偏好 */
    @Size(max = 50, message = "口味标签过多")
    private List<String> tastes;

    /** 营养需求 */
    @Size(max = 50, message = "营养标签过多")
    private List<String> nutrients;
}
